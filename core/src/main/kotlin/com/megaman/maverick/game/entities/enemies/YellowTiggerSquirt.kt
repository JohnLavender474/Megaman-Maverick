package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.swapped
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameLine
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
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.motion.SineWave
import com.maverick.game.engine.pathfinding.PathResult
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
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.pathfinding.SwimCells
import com.megaman.maverick.game.pathfinding.SwimPathStrategy
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getMotionValue
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.min

class YellowTiggerSquirt(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "YellowTiggerSquirt"
        private const val CULL_TIME = 3f
        private const val FREQUENCY_X = 0.75f
        private const val AMPLITUDE_X = 4.0f
        private const val FREQUENCY_Y = 6f
        private const val AMPLITUDE_Y = 0.5f

        private const val ALARM_RADIUS = 4f
        private const val ALARM_DUR = 0.4f

        private const val CHASE_SPEED = 3.5f
        private const val GIVE_UP_RADIUS = 8f
        private const val SWIM_THROUGH_DUR = 0.8f
        private const val MAX_PATH_STEPS_AHEAD = 12

        private const val WANDER_SPEED = 2f
        private const val WANDER_RADIUS = 3
        private const val WANDER_MIN_DISTANCE = 1f
        private const val WANDER_ARRIVE_DISTANCE = 0.1f
        private const val WANDER_REST_DUR = 0.4f
        private const val WANDER_SWIM_DUR = 3f
        private const val WANDER_PICKS = 12

        private const val CELL_AREA_SIZE = 0.98f
        private const val HAZARD_MARGIN = 0.05f
        private const val MINE_MARGIN = 0.25f
        private const val CELLS_INTERVAL = 0.1f

        /** The time in which it covers the last bit of a course, so that it stops on the target and not past it. */
        private const val ARRIVE_TIME = 0.05f
        private const val LOOK_AHEAD_TIME = 0.03f
        private const val FACING_MIN_SPEED = 0.5f

        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf(
            "swim" pairTo AnimationDef(2, 1, 0.1f, true),
            "alarmed" pairTo AnimationDef(1, 2, 0.1f, true),
            "chase" pairTo AnimationDef(1, 2, 0.1f, true),
            "frozen" pairTo AnimationDef()
        )
    }

    private enum class SquirtState(val animKey: String) {
        PATROL("swim"),
        ALARMED("alarmed"),
        CHASE("chase"),
        WANDER("swim")
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private val sineWaveX = SineWave(Vector2(), 0f, 0f, FREQUENCY_X)
    private val sineWaveY = SineWave(Vector2(), 0f, 0f, FREQUENCY_Y)

    private var state = SquirtState.PATROL

    private val swimCells = SwimCells(hazardMargin = HAZARD_MARGIN, mineMargin = MINE_MARGIN)
    private val cellsTimer = Timer(CELLS_INTERVAL)
    private val cellArea = GameRectangle().setSize(CELL_AREA_SIZE * ConstVals.PPM)
    private val nextCellArea = GameRectangle().setSize(CELL_AREA_SIZE * ConstVals.PPM)

    private val alarmTimer = Timer(ALARM_DUR)
    private val sightLine = GameLine()
    private val swimThroughTimer = Timer(SWIM_THROUGH_DUR)

    private val wanderCenter = Vector2()
    private val wanderTarget = Vector2()
    private var wandering = false
    private val wanderRestTimer = Timer(WANDER_REST_DUR)
    private val wanderSwimTimer = Timer(WANDER_SWIM_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(definePathfindingComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        val left = spawnProps.getOrDefault(ConstKeys.LEFT, true, Boolean::class)
        val swappedSpawn = GameObjectPools.fetch(Vector2::class).set(spawn).swapped()
        sineWaveX.set(swappedSpawn, 0f, AMPLITUDE_X * ConstVals.PPM * if (left) -1f else 1f, FREQUENCY_X)
        sineWaveY.set(spawn, 0f, AMPLITUDE_Y * ConstVals.PPM, FREQUENCY_Y)

        facing = if (left) Facing.LEFT else Facing.RIGHT

        frozen = false

        state = SquirtState.PATROL
        body.physics.velocity.setZero()
        swimCells.clear()
        cellsTimer.setToEnd()
        swimThroughTimer.setToEnd()
        getComponent(PathfindingComponent::class)!!.reset()
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        if (state == SquirtState.CHASE) swimThroughTimer.reset()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            cellArea.setCenter(body.getCenter())
            cellsTimer.update(delta)
            val cellsRefreshed = cellsTimer.isFinished()
            if (cellsRefreshed) {
                swimCells.refresh(services.gameCamera.getRotatedBounds())
                cellsTimer.reset()
            }

            when (state) {
                SquirtState.PATROL -> patrol(delta)

                SquirtState.ALARMED -> {
                    alarmTimer.update(delta)
                    if (alarmTimer.isFinished()) startChase()
                }

                SquirtState.CHASE -> {
                    swimThroughTimer.update(delta)
                    if (!isPlayerWithin(GIVE_UP_RADIUS)) startWander()
                }

                SquirtState.WANDER -> wander(delta, cellsRefreshed)
            }

            if ((state == SquirtState.PATROL || state == SquirtState.WANDER) && seesPlayer()) startAlarm()

            keepInOpenCells()
        }
    }

    private fun isPlayerWithin(tiles: Float) =
        targetPlayer.body.getCenter().dst(body.getCenter()) <= tiles * ConstVals.PPM

    private fun seesPlayer(): Boolean {
        if (!isPlayerWithin(ALARM_RADIUS) || !targetPlayer.body.isSensing(BodySense.IN_WATER)) return false

        sightLine.setLocalPoints(body.getCenter(), targetPlayer.body.getCenter())
        return MegaGameEntities.getOfType(EntityType.BLOCK).none { block ->
            block as IBodyEntity
            block.body.physics.collisionOn && block.body.getBounds().overlaps(sightLine)
        }
    }

    private fun patrol(delta: Float) {
        sineWaveY.update(delta)
        sineWaveX.update(delta)

        val next = GameObjectPools.fetch(Vector2::class)
            .set(sineWaveX.getMotionValue()!!.y, sineWaveY.getMotionValue()!!.y)
        nextCellArea.setCenter(next)
        if (swimCells.entersClosedCells(from = cellArea, to = nextCellArea)) {
            startWander()
            return
        }

        val moveX = next.x - body.getCenter().x
        when {
            moveX < 0f -> facing = Facing.LEFT
            moveX > 0f -> facing = Facing.RIGHT
        }
        body.setCenter(next)
    }

    private fun startAlarm() {
        GameLogger.debug(TAG, "startAlarm()")
        state = SquirtState.ALARMED
        alarmTimer.reset()
        body.physics.velocity.setZero()
        FacingUtils.setFacingOf(this)
        getComponent(PathfindingComponent::class)!!.reset()
    }

    private fun startChase() {
        GameLogger.debug(TAG, "startChase()")
        state = SquirtState.CHASE
        swimThroughTimer.setToEnd()
    }

    private fun startWander() {
        GameLogger.debug(TAG, "startWander()")
        state = SquirtState.WANDER
        body.getCenter(wanderCenter)
        rest()
    }

    private fun rest() {
        wandering = false
        wanderRestTimer.reset()
        body.physics.velocity.setZero()
    }

    private fun wander(delta: Float, cellsRefreshed: Boolean) {
        if (!wandering) {
            wanderRestTimer.update(delta)
            if (wanderRestTimer.isFinished() && cellsRefreshed) {
                wandering = pickWanderTarget()
                wanderSwimTimer.reset()
            }
            return
        }

        wanderSwimTimer.update(delta)
        val arrived = body.getCenter().dst(wanderTarget) <= WANDER_ARRIVE_DISTANCE * ConstVals.PPM
        val blocked = cellsRefreshed && !swimCells.isLineOpen(cellArea, wanderTarget)
        if (arrived || blocked || wanderSwimTimer.isFinished()) rest() else swimTo(wanderTarget, WANDER_SPEED)
    }

    private fun pickWanderTarget(): Boolean {
        val centerCell = wanderCenter.toGridCoordinate()
        for (i in 0 until WANDER_PICKS) {
            val x = centerCell.x + services.random.nextInt(-WANDER_RADIUS, WANDER_RADIUS)
            val y = centerCell.y + services.random.nextInt(-WANDER_RADIUS, WANDER_RADIUS)
            if (!swimCells.isOpen(x, y)) continue

            setToCellCenter(wanderTarget, x, y)
            if (wanderTarget.dst(body.getCenter()) >= WANDER_MIN_DISTANCE * ConstVals.PPM &&
                swimCells.isLineOpen(cellArea, wanderTarget)
            ) return true
        }
        return false
    }

    private fun chaseAlong(path: PathResult) {
        val playerCenter = targetPlayer.body.getCenter()
        if (swimCells.isLineOpen(cellArea, playerCenter)) {
            swimTo(playerCenter, CHASE_SPEED)
            return
        }

        val target = GameObjectPools.fetch(Vector2::class)
        for (i in min(path.size - 1, MAX_PATH_STEPS_AHEAD) downTo 0) {
            setToCellCenter(target, path[i].column, path[i].row)
            if (swimCells.isLineOpen(cellArea, target)) {
                swimTo(target, CHASE_SPEED)
                return
            }
        }

        val ownCell = body.getCenter().toGridCoordinate()
        swimTo(setToCellCenter(target, ownCell.x, ownCell.y), CHASE_SPEED)
    }

    private fun swimTo(target: Vector2, speed: Float) {
        val velocity = body.physics.velocity.set(target).sub(body.getCenter()).scl(1f / ARRIVE_TIME)
        velocity.limit(speed * ConstVals.PPM)
        when {
            velocity.x < -FACING_MIN_SPEED * ConstVals.PPM -> facing = Facing.LEFT
            velocity.x > FACING_MIN_SPEED * ConstVals.PPM -> facing = Facing.RIGHT
        }
    }

    private fun setToCellCenter(out: Vector2, x: Int, y: Int): Vector2 =
        out.set((x + 0.5f) * ConstVals.PPM, (y + 0.5f) * ConstVals.PPM)

    private fun keepInOpenCells() {
        val velocity = body.physics.velocity
        nextCellArea.set(cellArea).translate(velocity.x * LOOK_AHEAD_TIME, 0f)
        if (swimCells.leavesOpenCells(from = cellArea, to = nextCellArea)) {
            velocity.x = 0f
            nextCellArea.set(cellArea)
        }
        nextCellArea.translate(0f, velocity.y * LOOK_AHEAD_TIME)
        if (swimCells.leavesOpenCells(from = cellArea, to = nextCellArea)) velocity.y = 0f
    }

    private fun definePathfindingComponent() = PathfindingComponent(
        strategy = SwimPathStrategy(
            cells = swimCells,
            startCoordinateSupplier = { body.getCenter().toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getCenter().toGridCoordinate() }
        ),
        consumer = { path ->
            if (state == SquirtState.CHASE && !frozen && swimThroughTimer.isFinished()) {
                cellArea.setCenter(body.getCenter())
                chaseAlong(path)
            }
        },
        doUpdate = { !frozen && (state == SquirtState.ALARMED || state == SquirtState.CHASE) },
        intervalTimer = Timer(CELLS_INTERVAL)
    )

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(0.5f * ConstVals.PPM))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.5f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameCircle().setRadius(0.5f * ConstVals.PPM))
        body.addFixture(damageableFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.hidden = damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) "frozen" else state.animKey }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()
}
