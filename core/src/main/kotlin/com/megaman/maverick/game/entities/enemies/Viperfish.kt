package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

class Viperfish(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "Viperfish"

        private const val BODY_WIDTH = 1.4f
        private const val BODY_HEIGHT = 0.8f

        private const val SPRITE_WIDTH = 3f
        private const val SPRITE_HEIGHT = 2f
        private const val SPRITE_HEIGHT_SLOPED = 3f

        private const val BOB_HEIGHT = 0.12f
        private const val BOB_CYCLES_PER_SECOND = 0.5f

        private const val RANGE = 5f
        private const val RANGE_X_CHARGED = 7f
        private const val NO_STRIKE_BELOW_X = 1.5f
        private const val VIEW_HALF_WIDTH = 1f
        private const val VIEW_HALF_HEIGHT = 0.5f

        /** The tangent of 22.5 degrees: a player who is steeper than this is nearer to a course of 45 degrees. */
        private const val SLOPED_COURSE_MIN_SLOPE = 0.41421f

        private const val ALARM_DUR = 0.6f
        private const val ALARM_DUR_HARD = 0.5f
        private const val COURSE_LOCK_DUR = 0.3f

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

        private val animDefs = orderedMapOf(
            "swim" pairTo AnimationDef(1, 4, 0.15f, true),
            "alarm" pairTo AnimationDef(1, 2, 0.08f, true),
            "dash" pairTo AnimationDef(1, 2, 0.08f, true),
            "dash_up" pairTo AnimationDef(1, 2, 0.08f, true),
            "dash_down" pairTo AnimationDef(1, 2, 0.08f, true),
            "rest" pairTo AnimationDef(1, 2, 0.25f, true),
            "frozen" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class ViperfishState { HOVER, ALARM, DASH, REST, RETURN }

    /** The drawn fish in art pixels, from the middle of its frame: x is toward the snout, y is up. */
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
        DASH_UP(key = "dash_up", hitX = 8f, hitY = 5f, hitWidth = 18f, hitHeight = 16f, eyeX = 3f, eyeY = 6.5f),
        DASH_DOWN(key = "dash_down", hitX = 5f, hitY = -9f, hitWidth = 16f, hitHeight = 18f, eyeX = 6.5f, eyeY = -3f),
        REST(key = "rest", hitX = -1f, hitY = -0.5f, hitWidth = 30f, hitHeight = 15f, eyeX = 4.5f, eyeY = 2f),
        FROZEN(key = "frozen", hitX = -1f, hitY = -0.5f, hitWidth = 30f, hitHeight = 15f, eyeX = 3.5f, eyeY = 3.5f)
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this, onFrozen = { startRest() })

    private var state = ViperfishState.HOVER

    private val hoverPoint = Vector2()
    private var bobTime = 0f

    private val alarmTimer = Timer(ALARM_DUR)
    private val restTimer = Timer(REST_DUR)

    private val course = Vector2()
    private val nextCourse = Vector2()
    private val dashStart = Vector2()

    /** Where each dash since the spawn began. Each piece between two of them was open water, so the way back is too. */
    private val wayBack = OwnedArray { Vector2() }

    private val swimCells = SwimCells(hazardMargin = HAZARD_MARGIN, mineMargin = MINE_MARGIN)
    private val cellsTimer = Timer(CELLS_INTERVAL)
    private val cellArea = GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
    private val nextCellArea = GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
    private val hitArea = GameRectangle()
    private val hitOffset = Vector2()

    private val lightSourceKeys = ObjectSet<Int>()

    private val pose: Pose
        get() = when {
            frozen -> Pose.FROZEN
            state == ViperfishState.ALARM -> Pose.ALARM
            state == ViperfishState.REST -> Pose.REST
            state == ViperfishState.DASH -> when {
                course.y > 0f -> Pose.DASH_UP
                course.y < 0f -> Pose.DASH_DOWN
                else -> Pose.DASH
            }

            else -> Pose.SWIM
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
        super.onSpawn(spawnProps)

        body.setCenter(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter())
        facing = if (spawnProps.getOrDefault(ConstKeys.LEFT, true, Boolean::class)) Facing.LEFT else Facing.RIGHT
        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)

        frozen = false
        course.setZero()
        wayBack.clear()
        swimCells.clear()
        cellsTimer.setToEnd()
        startHover()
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
            if (frozen) body.physics.velocity.setZero() else updateState(delta)
            updateHitArea()
            shineEyes()
        }
    }

    private fun updateState(delta: Float) {
        when (state) {
            ViperfishState.HOVER -> {
                hover(delta)
                when {
                    canStrike() -> startAlarm()
                    !wayBack.isEmpty && !isPlayerInRange() -> state = ViperfishState.RETURN
                }
            }

            ViperfishState.ALARM -> {
                alarmTimer.update(delta)
                if (alarmTimer.duration - alarmTimer.time > COURSE_LOCK_DUR) aimAtPlayer()
                if (alarmTimer.isFinished()) startDash()
            }

            ViperfishState.DASH -> dash()

            ViperfishState.REST -> {
                restTimer.update(delta)
                if (restTimer.isFinished()) startHover()
            }

            ViperfishState.RETURN -> if (canStrike()) startAlarm() else swimBack()
        }
    }

    private fun startHover() {
        state = ViperfishState.HOVER
        body.getCenter(hoverPoint)
        bobTime = 0f
        body.physics.velocity.setZero()
    }

    private fun hover(delta: Float) {
        bobTime += delta
        val bob = BOB_HEIGHT * ConstVals.PPM * MathUtils.sin(MathUtils.PI2 * BOB_CYCLES_PER_SECOND * bobTime)
        body.setCenter(hoverPoint.x, hoverPoint.y + bob)
        cellArea.setCenter(body.getCenter())
    }

    private fun isPlayerInRange(): Boolean {
        val playerCenter = targetPlayer.body.getCenter()
        val center = body.getCenter()
        val rangeX = if (isPlayerCharging()) RANGE_X_CHARGED else RANGE
        return abs(playerCenter.x - center.x) <= rangeX * ConstVals.PPM &&
            abs(playerCenter.y - center.y) <= RANGE * ConstVals.PPM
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
        if (!isPlayerInRange() || !targetPlayer.body.isSensing(BodySense.IN_WATER) || !isFullyInView()) return false
        refreshCells()
        return aimAtPlayer()
    }

    private fun refreshCells() {
        if (!cellsTimer.isFinished()) return
        swimCells.refresh(services.gameCamera.getRotatedBounds())
        cellsTimer.reset()
    }

    /** Keeps the last [course] when the player is where the fish does not strike, or when the new lane is closed. */
    private fun aimAtPlayer(): Boolean {
        val offset = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter()).sub(body.getCenter())
        if (offset.y < 0f && abs(offset.x) <= NO_STRIKE_BELOW_X * ConstVals.PPM) return false

        val side = if (offset.x == 0f) facing.value.toFloat() else sign(offset.x)
        val sloped = abs(offset.y) > abs(offset.x) * SLOPED_COURSE_MIN_SLOPE
        nextCourse.set(side, if (sloped) sign(offset.y) else 0f).nor()

        val laneLength = min(DASH_MAX_DISTANCE * ConstVals.PPM, offset.dot(nextCourse))
        val laneEnd = GameObjectPools.fetch(Vector2::class).set(nextCourse).scl(laneLength).add(body.getCenter())
        if (!swimCells.isLineOpen(cellArea, laneEnd)) return false

        course.set(nextCourse)
        facing = if (course.x < 0f) Facing.LEFT else Facing.RIGHT
        return true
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

    private fun swimBack() {
        refreshCells()
        val target = wayBack[wayBack.size - 1]
        if (body.getCenter().dst(target) <= ARRIVE_DISTANCE * ConstVals.PPM) {
            wayBack.removeLast()
            if (wayBack.isEmpty) startHover()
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
        hitArea.setSize(pose.hitWidth * ART_PIXEL, pose.hitHeight * ART_PIXEL)
        hitOffset.set(pose.hitX * facing.value, pose.hitY).scl(ART_PIXEL)
    }

    private fun shineEyes() {
        val pose = pose
        val eyes = GameObjectPools.fetch(Vector2::class)
            .set(pose.eyeX * facing.value, pose.eyeY)
            .scl(ART_PIXEL)
            .add(body.getCenter())
        val alarmed = !frozen && (state == ViperfishState.ALARM || state == ViperfishState.DASH)
        services.lights.add(
            keys = lightSourceKeys,
            center = eyes,
            radius = ((if (alarmed) LIGHT_RADIUS_ALARM else LIGHT_RADIUS) * ConstVals.PPM).toInt(),
            radiance = if (alarmed) EYES_RADIANCE_ALARM else EYES_RADIANCE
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
            val sloped = pose == Pose.DASH_UP || pose == Pose.DASH_DOWN
            val height = if (sloped) SPRITE_HEIGHT_SLOPED else SPRITE_HEIGHT
            sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, height * ConstVals.PPM)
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
                .setKeySupplier { pose.key }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
                .build()
        )
        .build()
}
