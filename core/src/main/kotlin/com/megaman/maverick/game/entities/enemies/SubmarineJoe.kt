package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.pathfinding.BlockCells
import com.megaman.maverick.game.pathfinding.FlyerPathStrategy
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.ShatterableIce
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.SubmarineJoePilot
import com.megaman.maverick.game.entities.decorations.SubmarineJoeWreck
import com.megaman.maverick.game.entities.explosions.SeaMineBlast
import com.megaman.maverick.game.entities.projectiles.SubmarineMissile
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.StateLoopHandler
import com.megaman.maverick.game.entities.utils.moveTowards
import com.megaman.maverick.game.pathfinding.MegaPathfinderResultConsumer
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class SubmarineJoe(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IDrawableShapesEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "SubmarineJoe"

        private const val MIN_MOVE_DUR = 1f
        private const val IDLE_DUR = 0.25f
        private const val SHOOT_DUR = 0.7f
        private const val SHOOT_TIME = 0.5f
        private const val CHANGE_FACING_DELAY = 0.5f

        private const val MOVE_SPEED = 3f
        private const val MOVE_LERP_SCALAR = 10f

        private const val MISSILE_SPEED = 10f

        private const val AIM_LINE_LENGTH = 10f

        private const val PATHFINDING_UPDATE_INTERVAL = 0.1f

        private const val COLLISION_SIZE = 1.4f

        private const val CRACK_DUR = 0.3f

        private val animDefs = orderedMapOf(
            "move" pairTo AnimationDef(2, 1, 0.1f, true),
            "idle" pairTo AnimationDef(2, 1, 0.1f, true),
            "shoot" pairTo AnimationDef(1, 7, 0.1f, false),
            "frozen" pairTo AnimationDef(),
            "crack" pairTo AnimationDef(1, 3, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = SubmarineJoeState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class SubmarineJoeState { MOVE, IDLE, SHOOT }

    override lateinit var facing: Facing

    private val changeFacingDelay = Timer(CHANGE_FACING_DELAY)

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { stateLoopHandler.reset() }
    )

    private var cracked = false
    private val crackTimer = Timer(CRACK_DUR)

    private val aimLine = GameLine()
    private val missileSpawnBounds = GameRectangle().setSize(2f * ConstVals.PPM, 0.5f * ConstVals.PPM)

    private val stateLoopHandler = object : StateLoopHandler<SubmarineJoeState>(
        SubmarineJoeState.entries.toGdxArray(),
        gdxArrayOf(
            SubmarineJoeState.MOVE pairTo Timer(MIN_MOVE_DUR),
            SubmarineJoeState.IDLE pairTo Timer(IDLE_DUR),
            SubmarineJoeState.SHOOT pairTo Timer(SHOOT_DUR)
                .addRunnable(TimeMarkedRunnable(SHOOT_TIME) { shoot() })
        )
    ) {

        override fun update(delta: Float) {
            super.update(delta)

            val currentState = getCurrentState()

            if (changeFacingDelay.isFinished() && currentState != SubmarineJoeState.SHOOT)
                FacingUtils.setFacingOf(this@SubmarineJoe)

            if (currentState != SubmarineJoeState.MOVE ||
                body.getBounds().overlaps(targetPlayer.body.getBounds())
            ) body.physics.velocity.setZero()
        }

        override fun shouldGoToNextState(state: SubmarineJoeState, timer: Timer?): Boolean {
            if (state == SubmarineJoeState.MOVE) {
                if (!aimLine.overlaps(targetPlayer.body.getBounds())) return false

                val overlapsBlock = MegaGameEntities
                    .getOfType(EntityType.BLOCK)
                    .any {
                        it !is ShatterableIce && (it as IBodyEntity).body.getBounds().overlaps(missileSpawnBounds)
                    }
                if (overlapsBlock) return false
            }

            return super.shouldGoToNextState(state, timer)
        }

        override fun onChangeState(current: SubmarineJoeState, previous: SubmarineJoeState) {
            GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")
            super.onChangeState(current, previous)
        }
    }

    private val currentState: SubmarineJoeState
        get() = stateLoopHandler.getCurrentState()

    private val canMove: Boolean
        get() = !services.gameCamera.rotating && !frozen && !cracked

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        canDamagePredicates.add { !cracked }
        addComponent(definePathfindingComponent())
        addComponent(defineAnimationsComponent())
        addDebugShapeSupplier { aimLine }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(center)

        stateLoopHandler.reset()

        FacingUtils.setFacingOf(this)
        changeFacingDelay.reset()
        updateAimLine()

        frozen = false

        cracked = false
        crackTimer.reset()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = !frozen && !cracked && super.canBeDamagedBy(damager)

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): killer=$killer")
        if (killer is SeaMineBlast) {
            cracked = true
            body.physics.velocity.setZero()
            if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ICE_SHARD_2_SOUND, false)
            return
        }

        super.onHealthDepleted()
        explode()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        super.collectDeathEffects(out)
        if (!cracked) return
        out.remove(EnemyDeathEffect.DISINTEGRATE)
        // removed before the pilot left, for example by a room change: no defeat, so no drop
        if (!crackTimer.isFinished()) out.remove(EnemyDeathEffect.DROP_ITEM)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (cracked) {
                crackTimer.update(delta)
                if (crackTimer.isFinished()) abandonSub()
                return@add
            }

            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            changeFacingDelay.update(delta)

            updateAimLine()
            missileSpawnBounds.setCenter(getShootPosition())

            stateLoopHandler.update(delta)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    private fun swimStraightToPlayer() {
        moveTowards(targetPlayer.body.getCenter(), MOVE_SPEED * ConstVals.PPM)

        val velocity = body.physics.velocity
        val bounds = GameObjectPools.fetch(GameRectangle::class)
            .setSize(COLLISION_SIZE * ConstVals.PPM)
            .setCenter(body.getCenter())
        if (goesIntoBlock(bounds, velocity.x * PATHFINDING_UPDATE_INTERVAL, 0f)) velocity.x = 0f
        bounds.translate(velocity.x * PATHFINDING_UPDATE_INTERVAL, 0f)
        if (goesIntoBlock(bounds, 0f, velocity.y * PATHFINDING_UPDATE_INTERVAL)) velocity.y = 0f
    }

    /**
     * True when the move takes [bounds] into a solid block that it does not overlap yet. A path uses single cells, so it
     * can bring Joe into the edge of a block, and he must still be able to move out of it.
     */
    private fun goesIntoBlock(bounds: GameRectangle, moveX: Float, moveY: Float): Boolean {
        val nextBounds = GameObjectPools.fetch(GameRectangle::class).set(bounds).translate(moveX, moveY)
        return MegaGameEntities.getOfType(EntityType.BLOCK).any {
            val block = (it as IBodyEntity).body
            val blockBounds = block.getBounds()
            block.physics.collisionOn && blockBounds.overlaps(nextBounds) && !blockBounds.overlaps(bounds)
        }
    }

    private fun definePathfindingComponent(): PathfindingComponent {
        val params = PathfinderParams(
            startCoordinateSupplier = { body.getCenter().toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getPositionPoint(Position.BOTTOM_CENTER).toGridCoordinate() },
            allowDiagonal = { true },
            filter = { x, y, cells ->
                cells == null || !BlockCells.containsBlockOverlappingCell(cells, x, y)
            },
            properties = props(ConstKeys.HEURISTIC pairTo DynamicBodyHeuristic())
        )
        val pathfindingComponent = PathfindingComponent(
            FlyerPathStrategy(services.levelState, services.pathServices, params),
            {
                if (canMove) MegaPathfinderResultConsumer.consume(
                    result = it,
                    body = body,
                    start = body.getCenter(),
                    speed = { MOVE_SPEED * ConstVals.PPM },
                    stopOnTargetReached = false,
                    onTargetNull = { swimStraightToPlayer() },
                    trajectoryConsumer = { trajectory ->
                        body.physics.velocity.lerp(trajectory, MOVE_LERP_SCALAR * Gdx.graphics.deltaTime)
                    },
                    stopOnTargetNull = false
                )
            },
            {
                canMove &&
                    currentState == SubmarineJoeState.MOVE &&
                    !body.getBounds().overlaps(targetPlayer.body.getBounds())
            },
            intervalTimer = Timer(PATHFINDING_UPDATE_INTERVAL)
        )
        return pathfindingComponent
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(3f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setCenter(body.getCenter())
            sprite.setFlip(isFacing(Facing.RIGHT), false)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        cracked -> "crack"
                        frozen -> "frozen"
                        else -> STATE_KEYS[currentState.ordinal]
                    }
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()

    private fun abandonSub() {
        val facingRight = isFacing(Facing.RIGHT)

        val wreck = MegaEntityFactory.fetch(SubmarineJoeWreck::class)!!
        wreck.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.FLIP pairTo facingRight))

        val pilot = MegaEntityFactory.fetch(SubmarineJoePilot::class)!!
        pilot.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.FLIP pairTo facingRight))

        super.onHealthDepleted()
    }

    private fun shoot() {
        val position = getShootPosition()

        val impulse = GameObjectPools.fetch(Vector2::class)
            .set(MISSILE_SPEED * ConstVals.PPM * facing.value, 0f)

        val missile = MegaEntityFactory.fetch(SubmarineMissile::class)!!
        missile.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.POSITION pairTo position,
            )
        )

        requestToPlaySound(SoundAsset.BURST_SOUND, false)
    }

    private fun getShootPosition() = body.getPositionPoint(Position.BOTTOM_CENTER)
        .add(0.5f * ConstVals.PPM * facing.value, 0.25f * ConstVals.PPM)

    private fun updateAimLine() {
        val point1 = getShootPosition()
        val point2 = getShootPosition().add(AIM_LINE_LENGTH * ConstVals.PPM * facing.value, 0f)
        aimLine.setLocalPoints(point1, point2)
    }
}
