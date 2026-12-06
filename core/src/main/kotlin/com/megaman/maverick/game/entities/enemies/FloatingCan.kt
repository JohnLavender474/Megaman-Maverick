package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.pathfinding.BlockCells
import com.megaman.maverick.game.pathfinding.FlyerPathStrategy
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IBossListener
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.FloatingCanKnockedOff
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.pathfinding.MegaPathfinderResultConsumer
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.body.getCenter

// implements `IBossListener` to ensure is destroyed after each Reactor Monkey is defeated
class FloatingCan(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IBossListener,
    IAnimatedEntity, IEventListener {

    companion object {
        const val TAG = "FloatingCan"

        private const val SPAWN_DELAY = 1f
        private const val SPAWN_DELAY_HARD = 0.75f
        private const val SPAWN_BLINK = 0.1f

        private const val FLY_SPEED = 1.5f
        private const val FLY_SPEED_HARD = 2.25f

        private const val MAX_SPAWNED = 6

        private const val STANDARD_PATHFINDING_INTERVAL = 0.25f
        private const val LOW_PERF_PATHFINDING_INTERVAL = 0.5f

        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf<String, AnimationDef>(
            "spin" pairTo AnimationDef(2, 2, 0.15f, true),
            "frozen" pairTo AnimationDef()
        )
    }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    override val eventKeyMask = objectSetOf<Any>(EventType.CHANGE_PERFORMANCE_MODE)

    private val freezeHandler = FreezableEntityHandler(this)

    private val spawningBlinkTimer = Timer(SPAWN_BLINK)
    private var spawnDelayBlink = false
    private val spawnDelayTimer = Timer()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(definePathfindingComponent())
    }

    override fun canSpawn(spawnProps: Properties) =
        super.canSpawn(spawnProps) && MegaGameEntities.getOfTag(TAG).size < MAX_SPAWNED

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        val spawn = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                (spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class))!!.getCenter()

            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(spawn)

        spawnDelayTimer.resetDuration(
            if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) SPAWN_DELAY_HARD else SPAWN_DELAY
        )

        spawningBlinkTimer.reset()
        spawnDelayBlink = false

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
        services.events.removeListener(this)
    }

    override fun canDamage(damageable: IDamageableEntity) = spawnDelayTimer.isFinished() && super.canDamage(damageable)

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            spawnDelayTimer.update(delta)
            if (!spawnDelayTimer.isFinished()) {
                spawningBlinkTimer.update(delta)
                if (spawningBlinkTimer.isFinished()) {
                    spawnDelayBlink = !spawnDelayBlink
                    spawningBlinkTimer.reset()
                }
            }
        }
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.CHANGE_PERFORMANCE_MODE) {
            val mode = event.getProperty(ConstKeys.MODE, Performance::class)!!
            val pc = getComponent(PathfindingComponent::class)!!
            val dur = when {
                mode.ordinal < Performance.MEDIUM.ordinal -> STANDARD_PATHFINDING_INTERVAL
                else -> LOW_PERF_PATHFINDING_INTERVAL
            }
            pc.intervalTimer.resetDuration(dur)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        val component = BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGEABLE, FixtureType.DAMAGER)
        )
        body.fixtures.get(FixtureType.BODY).first().setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (projectile is ReactorMonkeyBall) knockOff(projectile)
        }
        return component
    }

    private fun knockOff(ball: ReactorMonkeyBall) {
        if (!existenceState.liveAfterUpdate) return

        val canCenter = body.getCenter()
        val ballCenter = ball.body.getCenter()
        val left = when {
            ballCenter.x != canCenter.x -> ballCenter.x > canCenter.x
            else -> ball.body.physics.velocity.x < 0f
        }

        MegaEntityFactory.fetch(FloatingCanKnockedOff::class)!!.spawn(
            props(ConstKeys.POSITION pairTo canCenter, ConstKeys.FLIP pairTo left)
        )
        if (overlapsGameCamera()) services.audio.playSound(SoundAsset.FLOATING_CAN_KNOCK_OFF_SOUND, false)

        destroy()
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.hidden = if (!spawnDelayTimer.isFinished()) spawnDelayBlink else damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySuppler: (String?) -> String = {
            if (frozen) "frozen" else "spin"
        }
        val animations = ObjectMap<String, IAnimation>()
        animDefs.forEach { entry ->
            val key = entry.key
            val (rows, columns, durations, loop) = entry.value
            animations.put(key, Animation(regions[key], rows, columns, durations, loop))
        }
        val animator = Animator(keySuppler, animations)
        return AnimationsComponent(this, animator)
    }

    private fun definePathfindingComponent(): PathfindingComponent {
        val params = PathfinderParams(
            startCoordinateSupplier = { body.getCenter(Vector2()).toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getCenter(Vector2()).toGridCoordinate() },
            allowDiagonal = { true },
            filter = { x, y, cells ->
                cells == null || !BlockCells.containsBlockOverlappingCell(cells, x, y)
            },
            properties = props(ConstKeys.HEURISTIC pairTo DynamicBodyHeuristic())
        )

        val pathfindingComponent = PathfindingComponent(FlyerPathStrategy(services.levelState, services.pathServices, params), {
            when {
                !frozen && spawnDelayTimer.isFinished() -> MegaPathfinderResultConsumer.consume(
                    result = it,
                    body = body,
                    start = body.getCenter(),
                    speed = speed@{
                        val speed = if (services.gameState.hardMode) FLY_SPEED_HARD else FLY_SPEED
                        return@speed speed * ConstVals.PPM
                    },
                    stopOnTargetReached = false,
                    stopOnTargetNull = false,
                    onTargetNull = { directlyChaseMegaman() },
                )

                else -> body.physics.velocity.setZero()
            }
        }, { !frozen && spawnDelayTimer.isFinished() })

        return pathfindingComponent
    }

    private fun directlyChaseMegaman() {
        val speed = if (services.gameState.hardMode) FLY_SPEED_HARD else FLY_SPEED
        body.physics.velocity.set(
            targetPlayer.body
                .getCenter()
                .sub(body.getCenter())
                .nor()
                .scl(speed * ConstVals.PPM)
        )
    }
}
