package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GamePolygon
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.pathfinding.SwimCells
import com.megaman.maverick.game.players.PlayerLight
import com.megaman.maverick.game.players.lightOrNull
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class Viperfish(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "Viperfish"

        private const val BODY_WIDTH = 1.4f
        private const val BODY_HEIGHT = 0.8f

        private const val SPRITE_WIDTH = 3f
        private const val SPRITE_HEIGHT = 2f
        private const val SPRITE_HEIGHT_SLOPED = 3f

        private const val PATROL = "patrol"
        private const val PATROL_DEFAULT_WIDTH = 6f
        private const val PATROL_DEFAULT_HEIGHT = 2.5f

        /** Half the size of the drawn fish, which stays inside its area. */
        private const val PATROL_HALF_WIDTH = 1.2f
        private const val PATROL_HALF_HEIGHT = 0.6f

        private const val PATROL_SPEED = 1.8f
        private const val PATROL_SPEED_TURN = 0.5f
        private const val PATROL_MIN_PATH_RATE = 0.5f
        private const val PATROL_START_SAMPLES = 32

        private const val RANGE = 5.5f
        private const val RANGE_CHARGED = 7f
        private const val VIEW_HALF_WIDTH = 1f
        private const val VIEW_HALF_HEIGHT = 0.5f

        private const val ALARM_DUR = 0.75f
        private const val ALARM_DUR_HARD = 0.55f
        private const val COURSE_LOCK_DUR = 0.4f
        private const val COURSE_LOCK_DUR_HARD = 0.3f

        /** The lane to the player ends this far before the player, so that a wall behind them does not close it. */
        private const val LANE_END_GAP = 0.75f

        private const val TILT_SPEED = 360f
        private const val SLOPED_FRAME_TILT = 45f
        private const val SLOPED_FRAME_MIN_TILT = 22.5f
        private const val SLOPED_FRAME_MAX_TILT = 67.5f

        private const val DASH_SPEED = 7f
        private const val DASH_SPEED_HARD = 8f
        private const val DASH_MAX_DISTANCE = 6f

        private const val REST_DUR = 1f
        private const val REST_DUR_HARD = 0.7f

        private const val RETURN_SPEED = 2.5f
        private const val ARRIVE_DISTANCE = 0.05f

        /** The time in which it covers the last bit of a way, so that it stops on the target and not past it. */
        private const val ARRIVE_TIME = 0.05f
        private const val LOOK_AHEAD_TIME = 0.03f

        /** How far the drawn snout is ahead of the body in a dash, so that the snout does not go into a wall. */
        private const val SNOUT_AHEAD = 0.6f

        private const val HAZARD_MARGIN = 0.05f
        private const val MINE_MARGIN = 0.25f
        private const val CELLS_INTERVAL = 0.1f

        private const val ART_PIXEL = ConstVals.PPM / 16f

        private const val LIGHT_RADIUS = 1.5f
        private const val LIGHT_RADIUS_ALARM = 2f
        private const val EYES_RADIANCE = 1.25f
        private const val EYES_RADIANCE_ALARM = 2f

        private const val DASH_UP = "dash_up"
        private const val DASH_DOWN = "dash_down"

        private val animDefs = orderedMapOf(
            "swim" pairTo AnimationDef(1, 4, 0.15f, true),
            "alarm" pairTo AnimationDef(1, 2, 0.08f, true),
            "dash" pairTo AnimationDef(1, 2, 0.08f, true),
            DASH_UP pairTo AnimationDef(1, 2, 0.08f, true),
            DASH_DOWN pairTo AnimationDef(1, 2, 0.08f, true),
            "rest" pairTo AnimationDef(1, 2, 0.25f, true),
            "frozen" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class ViperfishState { PATROL, ALARM, DASH, REST, RETURN }

    /** The level fish in art pixels, from the middle of its frame: x is toward the snout, y is up. */
    private enum class Pose(
        val key: String,
        val hitX: Float,
        val hitY: Float,
        val hitWidth: Float,
        val hitHeight: Float,
        val eyeX: Float,
        val eyeY: Float
    ) {
        SWIM(key = "swim", hitX = -1f, hitY = -0.5f, hitWidth = 30f, hitHeight = 15f, eyeX = 3.5f, eyeY = 3.5f),
        ALARM(key = "alarm", hitX = 3f, hitY = 0f, hitWidth = 28f, hitHeight = 20f, eyeX = 4f, eyeY = 3f),
        DASH(key = "dash", hitX = 0f, hitY = -2f, hitWidth = 38f, hitHeight = 18f, eyeX = 4.5f, eyeY = 2.5f),
        REST(key = "rest", hitX = -1f, hitY = -0.5f, hitWidth = 30f, hitHeight = 15f, eyeX = 4.5f, eyeY = 2f),
        FROZEN(key = "frozen", hitX = -1f, hitY = -0.5f, hitWidth = 30f, hitHeight = 15f, eyeX = 3.5f, eyeY = 3.5f)
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this, onFrozen = { restLevel() })

    private var state = ViperfishState.PATROL

    private val isAttacking: Boolean
        get() = !frozen && (state == ViperfishState.ALARM || state == ViperfishState.DASH)

    private var hasPatrolArea = false
    private val patrolArea = GameRectangle()
    private val patrolCenter = Vector2()
    private val patrolExtent = Vector2()
    private var patrolAngle = 0f
    private var patrolDirection = 1f
    private val patrolCullBoundsSupplier: () -> GameRectangle = {
        body.getBounds()
            .merge(patrolArea.getX(), patrolArea.getY())
            .merge(patrolArea.getMaxX(), patrolArea.getMaxY())
    }

    private val alarmTimer = Timer(ALARM_DUR)
    private val restTimer = Timer(REST_DUR)

    private val course = Vector2()
    private val nextCourse = Vector2()
    private val dashStart = Vector2()

    /** Degrees that the snout points up (or down, below 0), the same for both facings, so it is never upside down. */
    private var tilt = 0f

    /** The patrol point that it left, then where each later dash began. The water between two of them was open. */
    private val wayBack = OwnedArray { Vector2() }

    private val swimCells = SwimCells(hazardMargin = HAZARD_MARGIN, mineMargin = MINE_MARGIN)
    private val cellsTimer = Timer(CELLS_INTERVAL)
    private val cellArea = GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
    private val nextCellArea = GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
    private val hitVertices = FloatArray(8)
    private val hitArea = GamePolygon().also { it.setLocalVertices(hitVertices) }
    private val hitOffset = Vector2()

    private val lightSourceKeys = ObjectSet<Int>()

    private val pose: Pose
        get() = when {
            frozen -> Pose.FROZEN
            state == ViperfishState.ALARM -> Pose.ALARM
            state == ViperfishState.REST -> Pose.REST
            state == ViperfishState.DASH -> Pose.DASH
            else -> Pose.SWIM
        }

    /** The dash has drawn frames at 45 degrees; the other angles turn the nearest drawn frame. */
    private val drawnFrameTilt: Float
        get() = when {
            pose != Pose.DASH || abs(tilt) < SLOPED_FRAME_MIN_TILT || abs(tilt) > SLOPED_FRAME_MAX_TILT -> 0f
            tilt > 0f -> SLOPED_FRAME_TILT
            else -> -SLOPED_FRAME_TILT
        }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_3.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        spawnProps.put("${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}", patrolCullBoundsSupplier)
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)
        setPatrolArea(patrolObject = spawnProps.get(PATROL, RectangleMapObject::class), spawn = spawn)
        facing = if (spawnProps.getOrDefault(ConstKeys.LEFT, true, Boolean::class)) Facing.LEFT else Facing.RIGHT
        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)

        frozen = false
        course.setZero()
        wayBack.clear()
        swimCells.clear()
        cellsTimer.setToEnd()
        tilt = 0f
        startOnPatrol()
        updateHitArea()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
        lightSourceKeys.clear()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)
            cellsTimer.update(delta)
            cellArea.setCenter(body.getCenter())
            if (frozen) body.physics.velocity.setZero()
            else {
                updateState(delta)
                updateTilt(delta)
            }
            updateHitArea()
            shineEyes()
        }
    }

    private fun updateState(delta: Float) {
        when (state) {
            ViperfishState.PATROL -> if (canStrike()) startAlarm() else patrol(delta)

            ViperfishState.ALARM -> {
                alarmTimer.update(delta)
                val lockDuration = if (services.gameState.hardMode) COURSE_LOCK_DUR_HARD else COURSE_LOCK_DUR
                if (alarmTimer.duration - alarmTimer.time > lockDuration) aimAtPlayer()
                if (alarmTimer.isFinished()) startDash()
            }

            ViperfishState.DASH -> dash()

            ViperfishState.REST -> {
                restTimer.update(delta)
                if (restTimer.isFinished()) state = ViperfishState.RETURN
            }

            ViperfishState.RETURN ->
                if (patrolArea.contains(body.getCenter()) && canStrike()) startAlarm() else swimBack()
        }
    }

    private fun setPatrolArea(patrolObject: RectangleMapObject?, spawn: Vector2) {
        hasPatrolArea = patrolObject != null
        if (patrolObject != null) patrolArea.set(patrolObject.rectangle)
        else patrolArea
            .setSize(PATROL_DEFAULT_WIDTH * ConstVals.PPM, PATROL_DEFAULT_HEIGHT * ConstVals.PPM)
            .setCenter(spawn)
        patrolArea.getCenter(patrolCenter)
        patrolExtent.set(
            max(0f, patrolArea.getWidth() / 2f - PATROL_HALF_WIDTH * ConstVals.PPM),
            max(0f, patrolArea.getHeight() / 2f - PATROL_HALF_HEIGHT * ConstVals.PPM)
        )
    }

    /** Swims from the spawn to the nearest point of the patrol path. */
    private fun startOnPatrol() {
        patrolAngle = 0f
        patrolDirection = 1f
        var nearestDistance = Float.MAX_VALUE
        for (i in 0 until PATROL_START_SAMPLES) {
            val angle = MathUtils.PI2 * i / PATROL_START_SAMPLES
            val distance = patrolPointAt(angle).dst2(body.getCenter())
            if (distance >= nearestDistance) continue
            nearestDistance = distance
            patrolAngle = angle
        }
        wayBack.add().set(patrolPointAt(patrolAngle))
        state = ViperfishState.RETURN
        body.physics.velocity.setZero()
    }

    private fun startPatrol() {
        state = ViperfishState.PATROL
        body.physics.velocity.setZero()
    }

    /** The path is a lying figure eight that fills the area. */
    private fun patrolPointAt(angle: Float): Vector2 = GameObjectPools.fetch(Vector2::class).set(
        patrolCenter.x + patrolExtent.x * MathUtils.sin(angle),
        patrolCenter.y + patrolExtent.y * MathUtils.sin(2f * angle)
    )

    private fun patrol(delta: Float) {
        if (!hasPatrolArea && !overlapsGameCamera()) return
        refreshCells()

        val pathRate = GameObjectPools.fetch(Vector2::class).set(
            patrolExtent.x * MathUtils.cos(patrolAngle),
            2f * patrolExtent.y * MathUtils.cos(2f * patrolAngle)
        )
        val speed = MathUtils.lerp(PATROL_SPEED_TURN, PATROL_SPEED, abs(MathUtils.cos(patrolAngle)))
        val angleSpeed = speed / max(PATROL_MIN_PATH_RATE, pathRate.len() / ConstVals.PPM)
        val nextAngle = patrolAngle + patrolDirection * angleSpeed * delta
        val next = patrolPointAt(nextAngle)
        nextCellArea.setCenter(next)
        if (isPatrolClosedTo(nextCellArea)) {
            patrolDirection = -patrolDirection
            return
        }

        val moveX = next.x - body.getCenter().x
        when {
            moveX < 0f -> facing = Facing.LEFT
            moveX > 0f -> facing = Facing.RIGHT
        }
        patrolAngle = (nextAngle + MathUtils.PI2) % MathUtils.PI2
        body.setCenter(next)
        cellArea.setCenter(next)
    }

    /** A map area is open water, so the fish can leave the view there; a default area can hold unseen blocks. */
    private fun isPatrolClosedTo(next: GameRectangle) =
        if (hasPatrolArea) swimCells.entersClosedCells(from = cellArea, to = next)
        else swimCells.leavesOpenCells(from = cellArea, to = next)

    private fun isPlayerInRange(): Boolean {
        val range = if (isPlayerCharging()) RANGE_CHARGED else RANGE
        return targetPlayer.body.getCenter().dst(body.getCenter()) <= range * ConstVals.PPM
    }

    private fun isPlayerCharging() = when (targetPlayer.lightOrNull) {
        PlayerLight.HALF_CHARGE, PlayerLight.FULL_CHARGE -> true
        else -> false
    }

    private fun isFullyInView(): Boolean {
        val view = services.gameCamera.getRotatedBounds()
        val center = body.getCenter()
        val halfWidth = VIEW_HALF_WIDTH * ConstVals.PPM
        val halfHeight = VIEW_HALF_HEIGHT * ConstVals.PPM
        return center.x - halfWidth >= view.getX() && center.x + halfWidth <= view.getMaxX() &&
            center.y - halfHeight >= view.getY() && center.y + halfHeight <= view.getMaxY()
    }

    /** Also sets [course]. */
    private fun canStrike(): Boolean {
        if (!isPlayerInRange() ||
            !targetPlayer.body.isSensing(BodySense.IN_WATER) ||
            !isFullyInView() ||
            isOtherViperfishAttacking()
        ) return false
        refreshCells()
        return aimAtPlayer()
    }

    private fun isOtherViperfishAttacking(): Boolean {
        for (fish in MegaGameEntities.getOfTag(TAG)) if (fish !== this && (fish as Viperfish).isAttacking) return true
        return false
    }

    private fun refreshCells() {
        if (!cellsTimer.isFinished()) return
        swimCells.refresh(services.gameCamera.getRotatedBounds())
        cellsTimer.reset()
    }

    /** Keeps the last [course] when the lane to the player is closed. */
    private fun aimAtPlayer(): Boolean {
        val offset = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter()).sub(body.getCenter())
        if (offset.isZero) return false

        val laneLength = min(DASH_MAX_DISTANCE * ConstVals.PPM, max(0f, offset.len() - LANE_END_GAP * ConstVals.PPM))
        nextCourse.set(offset).nor()
        val laneEnd = GameObjectPools.fetch(Vector2::class).set(nextCourse).scl(laneLength).add(body.getCenter())
        if (!swimCells.isLineOpen(cellArea, laneEnd)) return false

        course.set(nextCourse)
        when {
            course.x < 0f -> facing = Facing.LEFT
            course.x > 0f -> facing = Facing.RIGHT
        }
        return true
    }

    private fun updateTilt(delta: Float) {
        val targetTilt = if (isAttacking) MathUtils.atan2(course.y, abs(course.x)) * MathUtils.radiansToDegrees else 0f
        val maxTurn = TILT_SPEED * delta
        tilt += MathUtils.clamp(targetTilt - tilt, -maxTurn, maxTurn)
    }

    private fun startAlarm() {
        GameLogger.debug(TAG, "startAlarm()")
        state = ViperfishState.ALARM
        alarmTimer.resetDuration(if (services.gameState.hardMode) ALARM_DUR_HARD else ALARM_DUR)
        body.physics.velocity.setZero()
    }

    private fun startDash() {
        GameLogger.debug(TAG, "startDash(): course=$course")
        state = ViperfishState.DASH
        body.getCenter(dashStart)
        wayBack.add().set(dashStart)
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
    }

    private fun dash() {
        refreshCells()
        val speed = if (services.gameState.hardMode) DASH_SPEED_HARD else DASH_SPEED
        body.physics.velocity.set(course).scl(speed * ConstVals.PPM)
        val lookAhead = speed * LOOK_AHEAD_TIME + SNOUT_AHEAD
        nextCellArea.set(cellArea).translate(course.x * lookAhead * ConstVals.PPM, course.y * lookAhead * ConstVals.PPM)
        if (swimCells.leavesOpenCells(from = cellArea, to = nextCellArea) ||
            body.getCenter().dst(dashStart) >= DASH_MAX_DISTANCE * ConstVals.PPM
        ) startRest()
    }

    private fun startRest() {
        GameLogger.debug(TAG, "startRest()")
        state = ViperfishState.REST
        restTimer.resetDuration(if (services.gameState.hardMode) REST_DUR_HARD else REST_DUR)
        body.physics.velocity.setZero()
    }

    private fun restLevel() {
        startRest()
        tilt = 0f
    }

    private fun swimBack() {
        if (wayBack.isEmpty) {
            startPatrol()
            return
        }

        refreshCells()
        if (wayBack.size > 1 && swimCells.isLineOpen(cellArea, wayBack[wayBack.size - 2])) wayBack.removeLast()
        val target = wayBack[wayBack.size - 1]
        if (body.getCenter().dst(target) <= ARRIVE_DISTANCE * ConstVals.PPM) {
            wayBack.removeLast()
            return
        }

        val velocity = body.physics.velocity.set(target).sub(body.getCenter()).scl(1f / ARRIVE_TIME)
        velocity.limit(RETURN_SPEED * ConstVals.PPM)
        if (abs(velocity.x) > ConstVals.PPM) facing = if (velocity.x < 0f) Facing.LEFT else Facing.RIGHT

        nextCellArea.set(cellArea).translate(velocity.x * LOOK_AHEAD_TIME, velocity.y * LOOK_AHEAD_TIME)
        if (swimCells.entersClosedCells(from = cellArea, to = nextCellArea)) velocity.setZero()
    }

    private fun updateHitArea() {
        val pose = pose
        val halfWidth = pose.hitWidth * ART_PIXEL / 2f
        val halfHeight = pose.hitHeight * ART_PIXEL / 2f
        val cos = abs(MathUtils.cosDeg(tilt))
        val sin = abs(MathUtils.sinDeg(tilt))
        val boundsHalfWidth = halfWidth * cos + halfHeight * sin
        val boundsHalfHeight = halfWidth * sin + halfHeight * cos

        val corner = GameObjectPools.fetch(Vector2::class)
        for (i in 0 until 4) {
            val x = if (i == 0 || i == 3) -halfWidth else halfWidth
            val y = if (i < 2) -halfHeight else halfHeight
            corner.set(x, y).rotateDeg(tilt * facing.value)
            hitVertices[2 * i] = boundsHalfWidth + corner.x
            hitVertices[2 * i + 1] = boundsHalfHeight + corner.y
        }
        hitArea.setLocalVertices(hitVertices)
        setToPosePoint(out = hitOffset, x = pose.hitX, y = pose.hitY)
    }

    private fun setToPosePoint(out: Vector2, x: Float, y: Float): Vector2 {
        out.set(x, y).scl(ART_PIXEL).rotateDeg(tilt)
        out.x *= facing.value
        return out
    }

    private fun shineEyes() {
        val pose = pose
        val eyes = setToPosePoint(out = GameObjectPools.fetch(Vector2::class), x = pose.eyeX, y = pose.eyeY)
            .add(body.getCenter())
        services.lights.add(
            keys = lightSourceKeys,
            center = eyes,
            radius = ((if (isAttacking) LIGHT_RADIUS_ALARM else LIGHT_RADIUS) * ConstVals.PPM).toInt(),
            radiance = if (isAttacking) EYES_RADIANCE_ALARM else EYES_RADIANCE
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }
        debugShapes.add { patrolArea }

        gdxArrayOf(FixtureType.BODY, FixtureType.DAMAGEABLE, FixtureType.DAMAGER).forEach { type ->
            val fixture = Fixture(
                body = body,
                type = type,
                rawShape = hitArea,
                offsetFromBodyAttachment = hitOffset
            )
            body.addFixture(fixture)
            debugShapes.add { fixture }
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            val frameTilt = drawnFrameTilt
            val height = if (frameTilt == 0f) SPRITE_HEIGHT else SPRITE_HEIGHT_SLOPED
            sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, height * ConstVals.PPM)
            sprite.setOriginCenter()
            sprite.rotation = (tilt - frameTilt) * facing.value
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
                .setKeySupplier {
                    val frameTilt = drawnFrameTilt
                    when {
                        frameTilt > 0f -> DASH_UP
                        frameTilt < 0f -> DASH_DOWN
                        else -> pose.key
                    }
                }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
                .build()
        )
        .build()
}
