package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullableOnUncontained
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.enemies.Jellyfish
import com.megaman.maverick.game.entities.explosions.JellyfishShock
import com.megaman.maverick.game.entities.explosions.SeaMineBlast
import com.megaman.maverick.game.entities.projectiles.SubmarineMissile
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.pathfinding.BlockCells
import com.megaman.maverick.game.pathfinding.FlyerPathStrategy
import com.megaman.maverick.game.pathfinding.MegaPathfinderResultConsumer
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.world.body.*
import kotlin.math.min

class SeaMine(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity, IDrawableShapesEntity, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "SeaMine"

        private const val BODY_SIZE = 0.9f
        private const val SPRITE_SIZE = 2f

        private const val WAKE_RADIUS = 4f
        private const val FLASH_RADIUS = 2.5f
        private const val FAST_FUSE_RADIUS = 1.25f

        private const val WAKE_DUR = 0.4f
        private const val FLASH_DUR = 1.5f
        private const val FLASH_DUR_HARD = 2f
        private const val PUFF_DUR = 0.3f
        private const val FAST_FUSE_SCALAR = 3f

        private const val SPEED = 1.75f
        private const val SPEED_HARD = 2.75f

        /** How fast the mine takes its own speed back, per second. A push of `f` tiles/s2 ends at `f / STEERING` tiles/s. */
        private const val STEERING = 4f

        private const val CULL_TIME = 1f

        private const val PATHFINDING_UPDATE_INTERVAL = 0.1f
        private const val PATHFINDING_ITERATIONS = 300

        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(1, 2, 0.5f, true),
            "wake" pairTo AnimationDef(1, 2, 0.2f, false),
            "chase" pairTo AnimationDef(1, 2, 0.2f, true),
            "flash" pairTo AnimationDef(1, 2, 0.1f, true),
            "puff" pairTo AnimationDef(1, 2, 0.15f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class SeaMineState(val animKey: String) {
        SLEEP("sleep"),
        WAKE("wake"),
        CHASE("chase"),
        FLASH("flash"),
        PUFF("puff")
    }

    val awake: Boolean
        get() = state != SeaMineState.SLEEP

    private var state = SeaMineState.SLEEP
    private var detonate = false
    private var touchedJellyfish: Jellyfish? = null

    private val course = Vector2()
    private val wakeArea = GameCircle().setRadius(WAKE_RADIUS * ConstVals.PPM)

    private val wakeTimer = Timer(WAKE_DUR)
    private val flashTimer = Timer(FLASH_DUR)
    private val puffTimer = Timer(PUFF_DUR)

    private val chasing: Boolean
        get() = state == SeaMineState.CHASE || state == SeaMineState.FLASH

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(definePathfindingComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addDebugShapeSupplier { wakeArea }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        body.setCenter(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter())
        body.physics.velocity.setZero()
        course.setZero()
        wakeArea.setCenter(body.getCenter())

        state = SeaMineState.SLEEP
        detonate = false
        touchedJellyfish = null

        wakeTimer.reset()
        flashTimer.resetDuration(if (services.gameState.hardMode) FLASH_DUR_HARD else FLASH_DUR)
        puffTimer.reset()
    }

    override fun canDamage(damageable: IDamageableEntity) = false

    private fun wake() {
        if (state == SeaMineState.SLEEP) state = SeaMineState.WAKE
    }

    private fun blast() {
        val jellyfish = touchedJellyfish
        GameLogger.debug(TAG, "blast(): jellyfish=$jellyfish")
        if (jellyfish != null) shockWith(jellyfish) else {
            val blast = MegaEntityFactory.fetch(SeaMineBlast::class)!!
            blast.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))
        }
        destroy()
    }

    private fun shockWith(jellyfish: Jellyfish) {
        val shock = MegaEntityFactory.fetch(JellyfishShock::class)!!
        shock.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.BIG pairTo true))
        if (jellyfish.existenceState.liveAfterUpdate) jellyfish.depleteHealth(shock)
    }

    private fun hitByDamageable(damageable: IDamageableEntity) {
        if (damageable is Jellyfish) touchedJellyfish = damageable
        if (damageable.asPlayer != null ||
            (damageable as MegaGameEntity).getType() == EntityType.ENEMY ||
            damageable.getType() == EntityType.BOSS
        ) detonate = true
    }

    private fun isPlayerWithin(tiles: Float) =
        targetPlayer.body.getCenter().dst(body.getCenter()) <= tiles * ConstVals.PPM

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (detonate) blast() else {
            wakeArea.setCenter(body.getCenter())
            updateState(delta)
        }
    })

    private fun updateState(delta: Float) {
        when (state) {
            SeaMineState.SLEEP -> if (targetPlayer.body.getBounds().overlaps(wakeArea)) wake()

            SeaMineState.WAKE -> {
                wakeTimer.update(delta)
                if (wakeTimer.isFinished()) state = SeaMineState.CHASE
            }

            SeaMineState.CHASE -> if (isPlayerWithin(FLASH_RADIUS)) state = SeaMineState.FLASH

            SeaMineState.FLASH -> {
                flashTimer.update(if (isPlayerWithin(FAST_FUSE_RADIUS)) FAST_FUSE_SCALAR * delta else delta)
                if (flashTimer.isFinished()) state = SeaMineState.PUFF
            }

            SeaMineState.PUFF -> {
                puffTimer.update(delta)
                if (puffTimer.isFinished()) {
                    blast()
                    return
                }
            }
        }

        if (!chasing) course.setZero()
        body.physics.velocity.lerp(course, min(1f, STEERING * delta))
    }

    private fun courseToPlayer() {
        course.set(targetPlayer.body.getCenter()).sub(body.getCenter()).nor().scl(speed())
    }

    private fun speed() = (if (services.gameState.hardMode) SPEED_HARD else SPEED) * ConstVals.PPM

    private fun definePathfindingComponent(): PathfindingComponent {
        val params = PathfinderParams(
            startCoordinateSupplier = { body.getCenter().toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getCenter().toGridCoordinate() },
            allowDiagonal = { true },
            filter = { x, y, cells -> cells == null || !BlockCells.containsBlockOverlappingCell(cells, x, y) },
            properties = props(
                ConstKeys.HEURISTIC pairTo DynamicBodyHeuristic(),
                ConstKeys.ITERATIONS pairTo PATHFINDING_ITERATIONS,
                ConstKeys.ALLOW_OUT_OF_BOUNDS pairTo false
            )
        )
        return PathfindingComponent(
            strategy = FlyerPathStrategy(services.levelState, services.pathServices, params),
            consumer = { result ->
                if (chasing) MegaPathfinderResultConsumer.consume(
                    result = result,
                    body = body,
                    start = body.getCenter(),
                    speed = { speed() },
                    onTargetReached = { courseToPlayer() },
                    stopOnTargetReached = false,
                    onTargetNull = { courseToPlayer() },
                    stopOnTargetNull = false,
                    trajectoryConsumer = { trajectory -> course.set(trajectory) }
                )
            },
            doUpdate = { chasing },
            intervalTimer = Timer(PATHFINDING_UPDATE_INTERVAL)
        )
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.gravityOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(0.5f * ConstVals.PPM))
        bodyFixture.setReceiver(Receivers.HIT_BY_BODY) { other, _ -> if (other is SeaMine) detonate = true }
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.55f * ConstVals.PPM))
        damagerFixture.setReceiver(Receivers.HIT_BY_DAMAGEABLE) { damageable, _ -> hitByDamageable(damageable) }
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(0.55f * ConstVals.PPM))
        shieldFixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (projectile is SubmarineMissile) detonate = true else wake()
        }
        body.addFixture(shieldFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this),
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo CullableOnUncontained(
                { services.gameCamera.getRotatedBounds() },
                { body.getBounds().overlaps(it) },
                CULL_TIME
            )
        )
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponent(
        this,
        AnimatorBuilder()
            .setKeySupplier { state.animKey }
            .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
            .build()
    )

    override fun getType() = EntityType.HAZARD
}
