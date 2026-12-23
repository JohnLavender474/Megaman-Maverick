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
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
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
import com.maverick.game.engine.motion.SineWave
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.pathfinding.SwimCells
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getMotionValue
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs

class YellowTiggerSquirt(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "YellowTiggerSquirt"
        private const val CULL_TIME = 3f
        private const val FREQUENCY_X = 0.75f
        private const val AMPLITUDE_X = 4.0f
        private const val FREQUENCY_Y = 6f
        private const val AMPLITUDE_Y = 0.5f

        private const val ALARM_RANGE_X = 5f
        private const val ALARM_RANGE_Y = 1.5f
        private const val ALARM_DUR = 0.6f
        private const val ALARM_DUR_HARD = 0.5f
        private const val ALARM_PAUSE_DUR = 1f
        private const val ALARM_PAUSE_DUR_HARD = 0.5f

        private const val SHIFT_MAX = 1f
        private const val SHIFT_SPEED = 2.5f

        private const val CHARGE_SPEED = 6f
        private const val CHARGE_SPEED_HARD = 6.5f
        private const val CHARGE_MAX_DISTANCE = 8f

        private const val REST_DUR = 0.6f
        private const val REST_DUR_HARD = 0.4f

        private const val RETURN_SPEED = 2.5f
        private const val RETURN_ARRIVE_DISTANCE = 0.03f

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
        CHARGE("chase"),
        REST("swim"),
        RETURN("swim")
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
    private var patrolDirection = 1f

    private var state = SquirtState.PATROL

    private val swimCells = SwimCells(hazardMargin = HAZARD_MARGIN, mineMargin = MINE_MARGIN)
    private val cellsTimer = Timer(CELLS_INTERVAL)
    private val cellArea = GameRectangle().setSize(CELL_AREA_SIZE * ConstVals.PPM)
    private val nextCellArea = GameRectangle().setSize(CELL_AREA_SIZE * ConstVals.PPM)

    private val alarmTimer = Timer(ALARM_DUR)
    private val alarmPauseTimer = Timer(ALARM_PAUSE_DUR)
    private val restTimer = Timer(REST_DUR)

    private val laneStart = Vector2()
    private var chargeStartX = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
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
        patrolDirection = 1f

        facing = if (left) Facing.LEFT else Facing.RIGHT

        frozen = false

        state = SquirtState.PATROL
        body.physics.velocity.setZero()
        swimCells.clear()
        cellsTimer.setToEnd()
        alarmPauseTimer.setToEnd()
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
                if (state == SquirtState.ALARMED || state == SquirtState.CHARGE) startRest()
                return@add
            }

            cellArea.setCenter(body.getCenter())
            cellsTimer.update(delta)
            if (cellsTimer.isFinished()) {
                swimCells.refresh(services.gameCamera.getRotatedBounds())
                cellsTimer.reset()
            }

            when (state) {
                SquirtState.PATROL -> {
                    patrol(delta)
                    alarmPauseTimer.update(delta)
                    if (alarmPauseTimer.isFinished() && findLaneToPlayer()) startAlarm()
                }

                SquirtState.ALARMED -> {
                    swimTo(laneStart, SHIFT_SPEED)
                    alarmTimer.update(delta)
                    if (alarmTimer.isFinished()) startCharge()
                }

                SquirtState.CHARGE -> charge()

                SquirtState.REST -> {
                    restTimer.update(delta)
                    if (restTimer.isFinished()) state = SquirtState.RETURN
                }

                SquirtState.RETURN -> returnToPatrol()
            }
        }
    }

    private fun patrol(delta: Float) {
        if (patrolBy(patrolDirection * delta)) return
        patrolDirection = -patrolDirection
        patrolBy(patrolDirection * delta)
    }

    private fun patrolBy(delta: Float): Boolean {
        sineWaveX.update(delta)
        sineWaveY.update(delta)

        val next = patrolPoint()
        nextCellArea.setCenter(next)
        if (swimCells.entersClosedCells(from = cellArea, to = nextCellArea)) {
            sineWaveX.update(-delta)
            sineWaveY.update(-delta)
            return false
        }

        val moveX = next.x - body.getCenter().x
        when {
            moveX < 0f -> facing = Facing.LEFT
            moveX > 0f -> facing = Facing.RIGHT
        }
        body.setCenter(next)
        cellArea.setCenter(next)
        return true
    }

    private fun patrolPoint(): Vector2 = GameObjectPools.fetch(Vector2::class)
        .set(sineWaveX.getMotionValue()!!.y, sineWaveY.getMotionValue()!!.y)

    private fun isInView(): Boolean {
        val view = services.gameCamera.getRotatedBounds()
        return view.contains(cellArea.getX(), cellArea.getY()) && view.contains(cellArea.getMaxX(), cellArea.getMaxY())
    }

    /** Also sets [laneStart], the point that the alarm shifts to. */
    private fun findLaneToPlayer(): Boolean {
        val center = body.getCenter()
        val playerCenter = targetPlayer.body.getCenter()
        val offsetY = playerCenter.y - center.y
        if (abs(playerCenter.x - center.x) > ALARM_RANGE_X * ConstVals.PPM ||
            abs(offsetY) > ALARM_RANGE_Y * ConstVals.PPM ||
            !targetPlayer.body.isSensing(BodySense.IN_WATER) ||
            !isInView()
        ) return false

        val maxShift = SHIFT_MAX * ConstVals.PPM
        laneStart.set(center.x, center.y + offsetY.coerceIn(-maxShift, maxShift))
        if (!swimCells.isLineOpen(cellArea, laneStart)) return false

        nextCellArea.setCenter(laneStart)
        val laneEnd = GameObjectPools.fetch(Vector2::class).set(playerCenter.x, laneStart.y)
        return swimCells.isLineOpen(nextCellArea, laneEnd)
    }

    private fun startAlarm() {
        GameLogger.debug(TAG, "startAlarm()")
        state = SquirtState.ALARMED
        alarmTimer.resetDuration(if (services.gameState.hardMode) ALARM_DUR_HARD else ALARM_DUR)
        FacingUtils.setFacingOf(this)
    }

    private fun startCharge() {
        GameLogger.debug(TAG, "startCharge()")
        state = SquirtState.CHARGE
        chargeStartX = body.getCenter().x
    }

    private fun charge() {
        val speed = if (services.gameState.hardMode) CHARGE_SPEED_HARD else CHARGE_SPEED
        body.physics.velocity.set(speed * ConstVals.PPM * facing.value, 0f)
        keepInOpenCells()

        val blocked = body.physics.velocity.x == 0f
        val distance = abs(body.getCenter().x - chargeStartX)
        if (blocked || distance >= CHARGE_MAX_DISTANCE * ConstVals.PPM) startRest()
    }

    private fun startRest() {
        GameLogger.debug(TAG, "startRest()")
        state = SquirtState.REST
        restTimer.resetDuration(if (services.gameState.hardMode) REST_DUR_HARD else REST_DUR)
        body.physics.velocity.setZero()
    }

    private fun returnToPatrol() {
        val center = body.getCenter()
        val target = patrolPoint()
        val arriveDistance = RETURN_ARRIVE_DISTANCE * ConstVals.PPM
        if (center.dst(target) <= arriveDistance) {
            startPatrol()
            return
        }

        if (abs(target.x - center.x) > arriveDistance) target.y = center.y
        swimTo(target, RETURN_SPEED)
    }

    private fun startPatrol() {
        GameLogger.debug(TAG, "startPatrol()")
        state = SquirtState.PATROL
        alarmPauseTimer.resetDuration(
            if (services.gameState.hardMode) ALARM_PAUSE_DUR_HARD else ALARM_PAUSE_DUR
        )
        body.physics.velocity.setZero()
    }

    private fun swimTo(target: Vector2, speed: Float) {
        val velocity = body.physics.velocity.set(target).sub(body.getCenter()).scl(1f / ARRIVE_TIME)
        velocity.limit(speed * ConstVals.PPM)
        when {
            velocity.x < -FACING_MIN_SPEED * ConstVals.PPM -> facing = Facing.LEFT
            velocity.x > FACING_MIN_SPEED * ConstVals.PPM -> facing = Facing.RIGHT
        }
        keepInOpenCells()
    }

    private fun keepInOpenCells() {
        val velocity = body.physics.velocity
        nextCellArea.set(cellArea).translate(velocity.x * LOOK_AHEAD_TIME, 0f)
        if (isClosedTo(nextCellArea)) {
            velocity.x = 0f
            nextCellArea.set(cellArea)
        }
        nextCellArea.translate(0f, velocity.y * LOOK_AHEAD_TIME)
        if (isClosedTo(nextCellArea)) velocity.y = 0f
    }

    /** The way back can lead out of the view, where the cells are not known: the squirt came along it. */
    private fun isClosedTo(next: GameRectangle) = when (state) {
        SquirtState.RETURN -> swimCells.entersClosedCells(from = cellArea, to = next)
        else -> swimCells.leavesOpenCells(from = cellArea, to = next)
    }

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
