package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.IntArray
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.WilyCapsuleArmBreakup
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.sqrt

class WilyCapsuleTentacle(services: MegaServices) : MegaGameEntity(services), IDrawableShapesEntity, Updatable,
    IActivatable {

    companion object {
        const val TAG = "WilyCapsuleTentacle"

        /** How long a stab that reaches the floor keeps the claw stuck there. */
        const val STICK_DURATION = 1f

        /**
         * The links of the body, all of one length along it: one less than its points (the anchor joint, 3 joints,
         * the claw; owner, 2026-12-20).
         */
        const val SEGMENT_COUNT = 4
        private const val LINE_THICKNESS = 0.1f * ConstVals.PPM

        private const val DEFAULT_IDLE_OFFSET = 2f

        // Logging
        private const val LOG_INTERVAL = 2f

        // Lunge movement
        private const val LUNGE_SPEED = 11f
        private const val LUNGE_SPEED_HARD = 13f
        private const val LUNGE_PAUSE_DURATION = 0.15f
        private const val RETURN_SPEED = 18f

        /**
         * A SIMPLE stab springs from rest to its speed at [STAB_ACCELERATION] (tiles per second squared), and eases to
         * [BITE_SPEED] over its last [BITE_EASE_DISTANCE] (tiles).
         */
        private const val STAB_ACCELERATION = 150f
        private const val BITE_SPEED = 3f
        private const val BITE_EASE_DISTANCE = 1.5f

        /** The body blends straight between these shares of the stab's way. */
        private const val STRETCH_START = 0.35f
        private const val STRETCH_END = 0.85f

        /** A stab shorter than this (tiles, from the anchor) recoils with no sweep. */
        private const val MIN_LASH_LINE = 2.5f

        /** A recoil's sweep peaks at no more than this many times the lash speed. */
        private const val LASH_PEAK_SCALE = 2f

        // Floor stab: the tip stops this far above the floor, so the blade bites into it
        const val FLOOR_TIP_HEIGHT = 0.75f
        private const val FLOOR_STAB_MIN_DROP = 1f

        /**
         * The idle head follows its pose and drift, from the anchor, as a critically damped spring of [IDLE_FOLLOW_RATE]
         * (radians per second), at most [POSE_SPEED] (tiles per second), and turning no tighter than
         * [WilyCapsuleTentacleReachPath.TURN_RADIUS] once it moves faster than about 1.2 tiles per second (its turn
         * pull is capped at [IDLE_SLOW_TURN_PULL] tiles per second squared below that): a pose change, a keep-out box
         * that lets go and the drift give a smooth path, never a jump.
         */
        private const val IDLE_FOLLOW_RATE = 8f
        private const val POSE_SPEED = 10f
        private const val IDLE_SLOW_TURN_PULL = 1f

        /**
         * The idle target keeps this far (tiles) outside each keep-out box, and [KEEP_OUT_BELOW] below it, so the
         * smoothed head, which lags its target, stays out of it: a head under a box that the hull lifts moves out to
         * the side before it reaches the box. The target leaves a box on the head's side, so the head never cuts
         * across it.
         */
        private const val KEEP_OUT_PAD = 0.5f
        private const val KEEP_OUT_BELOW = 1.5f

        /**
         * A return backs the head along the body until the body is this much (tiles) longer than the rest distance,
         * then steers it home.
         */
        private const val HOME_LEAD = 1f

        /**
         * A held move from a still head toward a target this far off the head's facing (the cosine of the angle)
         * turns where the head stands, so a lifted foot never dips while it turns.
         */
        private const val REST_TURN_COS = 0.17f

        /**
         * A plant ends with a straight approach to its surface of up to this length (tiles): a walking foot
         * lifts back along it to the walk's hang height (`WilyCapsuleWalkGait.HANG_HEIGHT - PLANT_HEIGHT`).
         */
        private const val PLANT_APPROACH = 2.5f

        /** The side of a keep-out box that a point leaves through ([keepOut]). */
        private const val NO_EXIT = 0
        private const val EXIT_TOP = 1
        private const val EXIT_LEFT = 2
        private const val EXIT_RIGHT = 3
        private const val EXIT_BOTTOM = 4

        // Multi-step: pull 2nd lunge slightly toward anchor so it's not directly at Mega Man
        private const val MULTI_STEP_PULL_TOWARD_ANCHOR = 0.2f

        // Lunge-past-and-swipe
        private const val LUNGE_PAST_OVERSHOOT = 3f
        private const val SWIPE_DISTANCE = 6f
        private const val SWIPE_HORIZONTAL_EXTEND = 3f
        private const val COIL_BACK_DISTANCE = 3f
        private const val COIL_BACK_SPEED = 12f
    }

    enum class LungeType { SIMPLE, MULTI_STEP, LUNGE_PAST_AND_SWIPE }

    override var on = true

    // When true, the scissor tip chomps even though the tentacle stays idle (used during the boss CHARGE).
    var chomping = false

    /** When false, the idle tip keeps still at its pose: no drift ([WilyCapsuleClawDrift]; a limp claw). */
    var driftOn = true

    /**
     * Boxes (game px) that the idle tip, drift included, never enters. The owner fills it right after spawn(), which can
     * run onSpawn() later, so only onDestroy() clears it. A tip that would go in slides along the box to a side or the
     * top, and does not stay under it ([keepOut]). Only the idle tip: a lunge and a held move go through.
     */
    val idleKeepOut = Array<GameRectangle>()

    /** When false, the idle tip may enter the boxes of [idleKeepOut]: the owner moves the anchor through them. */
    var keepsOut = true
    private val keepOutExits = IntArray()
    private val headKeepOutExits = IntArray()
    private val lastIdleHead = Vector2()

    /**
     * The x span (game px, its x and its max x) that a lash ([lunge]) stays in. The owner sets it right after spawn(),
     * as [idleKeepOut]; onSpawn() does not touch it.
     */
    val lashBounds = GameRectangle()

    /** The grounds (game px) that a lash which curls down stops over. The owner fills it as [idleKeepOut]. */
    val lashGrounds = Array<GameRectangle>()

    // --- Child tentacle ---

    private var tentacle: WavyTentacleOfJoints? = null
    private var tentacleSpawned = false

    // --- Scissor tip entity ---

    private var scissor: WilyCapsuleTentacleScissor? = null

    // --- Drawable shapes ---

    private val lines = Array<GameLine>()

    // --- The body: joint points from the anchor to the tip ---

    private val chain = WilyCapsuleTentacleChain(SEGMENT_COUNT + 1)

    // --- Joint entities ---

    private val jointPositions = OwnedArray { Vector2() }
    private val jointEntities = Array<WilyCapsuleTentacleJoint>()

    // --- Anchor and idle offset ---

    private val anchor = Vector2()
    private val idleOffsetGoal = Vector2()

    // --- Time, drift and the idle head's follow ---

    private var time = 0f
    private val drift = WilyCapsuleClawDrift()
    private val idleFollowOffset = Vector2()
    private val idleFollowVelocity = Vector2()

    // Computed each frame
    private val currentIdleTarget = Vector2()
    private val currentTipTarget = Vector2()

    // --- Lunge state ---

    private var pauseTimer = 0f

    private val lungeTarget = Vector2()

    // --- Held moves and the return ---

    private val reachPath = WilyCapsuleTentacleReachPath()
    private var reachProgress = 0f
    private var holdBackLeft = 0f
    private val homeVelocity = Vector2()
    private val heading = Vector2()

    private var coilingBack = false
    private val coilBackTarget = Vector2()

    private var pinned = false

    private var stabsFloor = false

    private var lashSpeed = 0f
    private var lashPending = false
    private var stabSpeed = 0f
    private var stabLength = 0f
    private val tipVelocity = Vector2()
    private val lastTip = Vector2()

    /** The claw draws back from a stab on [recoilPath]; a held move returns on its own ([updateReturn]). */
    private var recoiling = false
    private val recoilPath = WilyCapsuleTentacleRecoilPath()
    private val recoilBody = Vector2()

    /**
     * The recoil sweeps sideways at the height of its stab and curls up, or down toward the floor when Mega Man is
     * below the stab ([WilyCapsuleTentacleRecoilPath]); false once it only goes home.
     */
    var lashing = false
        private set

    var stuckInFloor = false
        private set

    /** A held move ([reachAndHold], [plant]) runs or holds; it ends only at [releaseHold]. */
    var holding = false
        private set
    private var plantsOnArrival = false
    private var holdSpeed = 0f
    private var lungeSpeed = 0f

    /** The tip of a held move has reached its target and holds still there. */
    val holdReached: Boolean
        get() = holding && tentacle?.getState() == TentacleState.PAUSING

    /** A [plant] or a [shootAndPlant] has reached its surface: the claw stands there until [releaseHold]. */
    var planted = false
        private set

    /** The unit direction in which a planted claw points into its surface: down for a foot. */
    val plantDirection = Vector2(0f, -1f)

    /** The claw is in the floor: stuck after a stab, or planted as a foot. */
    val inFloorContact: Boolean
        get() = stuckInFloor || planted

    /** The time since the claw reached its surface, stuck or planted. */
    var floorContactTime = 0f
        private set

    /** The floor top under the claw, stuck or planted as a foot on the floor. */
    var floorContactY = 0f
        private set

    // Cycles SIMPLE → MULTI_STEP → LUNGE_PAST_AND_SWIPE → SIMPLE → …
    // setIndex(-1) before first use so that the first next() returns SIMPLE.
    private var currentLungeType = LungeType.SIMPLE

    // Phase 0 = first step, phase 1 = second step (for MULTI_STEP and LUNGE_PAST_AND_SWIPE)
    private var lungePhase = 0
    private var lungeCount = 0

    // Logging timer
    private var logTimer = 0f

    // --- Lifecycle ---

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(DrawableShapesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        on = spawnProps.getOrDefault(ConstKeys.ON, true, Boolean::class)
        chomping = false
        driftOn = true
        keepsOut = true

        time = 0f
        logTimer = 0f

        pauseTimer = 0f

        pinned = false

        stabsFloor = false
        stuckInFloor = false
        lashSpeed = 0f
        lashPending = false
        lashing = false
        recoiling = false
        stabSpeed = 0f
        stabLength = 0f
        tipVelocity.setZero()
        holding = false
        plantsOnArrival = false
        holdSpeed = 0f
        lungeSpeed = 0f
        planted = false
        plantDirection.set(0f, -1f)
        floorContactTime = 0f
        floorContactY = 0f

        coilingBack = false
        reachProgress = 0f
        holdBackLeft = 0f
        homeVelocity.setZero()

        lungePhase = 0
        lungeCount = 0
        currentLungeType = LungeType.SIMPLE

        val anchorPos = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        anchor.set(anchorPos)

        val offset = spawnProps.get(ConstKeys.OFFSET, Vector2::class)
        if (offset != null) idleOffsetGoal.set(offset) else idleOffsetGoal.set(0f, -DEFAULT_IDLE_OFFSET * ConstVals.PPM)

        currentIdleTarget.set(anchor).add(idleOffsetGoal)
        currentTipTarget.set(currentIdleTarget)
        lastTip.set(currentTipTarget)
        lastIdleHead.set(currentIdleTarget)
        idleFollowOffset.set(idleOffsetGoal)
        idleFollowVelocity.setZero()

        drift.roll(services.random)

        tentacle = MegaEntityFactory.fetch(WavyTentacleOfJoints::class)!!
        tentacle!!.spawn(
            props(
                ConstKeys.BOUNDS pairTo spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!,
                ConstKeys.COUNT pairTo SEGMENT_COUNT
            )
        )
        tentacle!!.setAnchor(anchor)
        tentacle!!.setTarget(currentTipTarget)
        chain.reset(anchor, currentTipTarget)

        tentacleSpawned = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        tentacle?.destroy()
        tentacle = null

        idleKeepOut.clear()
        keepOutExits.clear()
        headKeepOutExits.clear()
        lashGrounds.clear()

        lines.clear()

        jointPositions.clear()

        for (joint in jointEntities) joint.destroy()
        jointEntities.clear()

        scissor?.destroy()
        scissor = null
    }

    // --- Public API ---

    fun setAnchor(v: Vector2): Vector2 = anchor.set(v)

    fun getAnchor(out: Vector2) = tentacle?.getAnchor(out)

    fun getTarget(out: Vector2) = tentacle?.getTarget(out)

    fun isIdle(): Boolean = tentacle?.getState() == TentacleState.IDLE

    fun getTentacleState(): TentacleState? = tentacle?.getState()

    fun getPenultimateJointPosition(out: Vector2): Vector2? {
        if (jointPositions.size < 2) return null
        return out.set(jointPositions[jointPositions.size - 2])
    }

    /** The idle offset from the anchor (game px) that the idle head eases to (see [IDLE_FOLLOW_RATE]); a tell sets it. */
    fun setIdlePose(offset: Vector2) {
        idleOffsetGoal.set(offset)
    }

    /**
     * @param floorY the floor under the target. A SIMPLE stab that points down then goes on to the floor at the
     * target's x and sticks there for [STICK_DURATION]; other lunge types ignore it.
     * @param speed the speed of the lunge toward its target, in tiles per second.
     * @param lashSpeed above 0, the recoil of the stab sweeps sideways at about this speed (tiles per second), inside
     * [lashBounds]; 0 for a recoil straight home.
     */
    fun lunge(
        target: Vector2 = targetPlayer.body.getCenter(),
        lungeType: LungeType = when {
            services.gameState.hardMode -> services.random.pick(LungeType.entries)
            else -> services.random.pickOf(LungeType.SIMPLE, LungeType.MULTI_STEP)
        },
        floorY: Float? = null,
        speed: Float = if (services.gameState.hardMode) LUNGE_SPEED_HARD else LUNGE_SPEED,
        lashSpeed: Float = 0f
    ) {
        if (tentacle == null || tentacle!!.getState() != TentacleState.IDLE) return

        lungeSpeed = speed
        this.lashSpeed = lashSpeed
        lashPending = lashSpeed > 0f
        lashing = false
        stabSpeed = 0f
        lungePhase = 0
        coilingBack = false
        currentLungeType = lungeType
        stabsFloor = lungeType == LungeType.SIMPLE && stabReachesFloor(floorY)
        GameLogger.debug(TAG, "lunge(): type=$currentLungeType, target=$target, stabsFloor=$stabsFloor")

        when (currentLungeType) {
            LungeType.SIMPLE -> {
                if (stabsFloor) floorContactY = floorY!!
                simpleStabTarget(
                    target = target,
                    floorY = floorY,
                    out = lungeTarget
                )
            }

            LungeType.MULTI_STEP -> lungeTarget.set(target)
            LungeType.LUNGE_PAST_AND_SWIPE -> {
                // Overshoot past the target in the anchor→target direction
                val dx = target.x - anchor.x
                val dy = target.y - anchor.y
                val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                if (dist > 0.0001f) {
                    val dirX = dx / dist
                    val dirY = dy / dist
                    lungeTarget.set(
                        target.x + dirX * LUNGE_PAST_OVERSHOOT * ConstVals.PPM,
                        target.y + dirY * LUNGE_PAST_OVERSHOOT * ConstVals.PPM
                    )
                } else lungeTarget.set(target)
                // Swipe direction is decided when the first pause ends
            }
        }

        stabLength = lungeTarget.dst(currentTipTarget)
        tentacle!!.setState(TentacleState.LUNGING)
    }

    /**
     * A lunge whose recoil loads its sweep a moment longer.
     *
     * @param floorY as in [lunge]; a pin that sticks in the floor holds for [STICK_DURATION], with no longer load.
     * @param speed as in [lunge].
     * @param lashSpeed as in [lunge].
     */
    fun pin(
        target: Vector2 = targetPlayer.body.getCenter(),
        floorY: Float? = null,
        speed: Float = if (services.gameState.hardMode) LUNGE_SPEED_HARD else LUNGE_SPEED,
        lashSpeed: Float = 0f
    ) {
        if (tentacle == null || tentacle!!.getState() != TentacleState.IDLE) {
            GameLogger.error(TAG, "pin(): failed to pin")
            return
        }

        pinned = true

        lunge(
            target = target,
            lungeType = LungeType.SIMPLE,
            floorY = floorY,
            speed = speed,
            lashSpeed = lashSpeed
        )
    }

    /** A SIMPLE stab at a floor this far below the anchor goes on to the floor. */
    private fun stabReachesFloor(floorY: Float?) =
        floorY != null && floorY < anchor.y - FLOOR_STAB_MIN_DROP * ConstVals.PPM

    /** Where a SIMPLE stab at [target] stops: over the floor at [floorY] when it reaches the floor, else the target. */
    private fun simpleStabTarget(target: Vector2, floorY: Float?, out: Vector2): Vector2 =
        if (stabReachesFloor(floorY)) out.set(target.x, floorY!! + FLOOR_TIP_HEIGHT * ConstVals.PPM) else out.set(target)

    /**
     * Moves the tip to [target] at [speed] (tiles per second) and holds it there until [releaseHold]. A call while a
     * held move runs or holds moves it on to the new target, so a caller can track a point each frame.
     *
     * @param turnsInPlace for a target that jumps while the tip moves: a tip that turns back in an arc would dip low.
     */
    fun reachAndHold(target: Vector2, speed: Float, turnsInPlace: Boolean = false) {
        if (!startHold(target = target, speed = speed, plants = false, turnsInPlace = turnsInPlace)) return
        planted = false
    }

    /**
     * Brings the tip down to [target] at [speed] (tiles per second); there the claw stands as a foot on the floor at
     * [floorY] ([planted]) until [releaseHold].
     */
    fun plant(target: Vector2, floorY: Float, speed: Float) {
        plantDirection.set(0f, -1f)
        if (!startHold(target = target, speed = speed, plants = true)) return
        planted = false
        floorContactY = floorY
    }

    /** As [plant], on the wall that lies along the unit [direction] from [target]. */
    fun plantOnWall(target: Vector2, direction: Vector2, speed: Float) {
        plantDirection.set(direction)
        if (!startHold(target = target, speed = speed, plants = true)) return
        planted = false
    }

    /**
     * Shoots an idle claw straight to [target] at [speed] (tiles per second); there it stands on the surface that lies
     * along the unit [direction] from it ([planted]) until [releaseHold].
     */
    fun shootAndPlant(target: Vector2, direction: Vector2, speed: Float) {
        if (tentacle?.getState() != TentacleState.IDLE) {
            GameLogger.error(TAG, "shootAndPlant(): the claw is busy: state=${tentacle?.getState()}")
            return
        }
        holding = true
        plantsOnArrival = true
        planted = false
        plantDirection.set(direction)
        holdSpeed = speed
        lungeTarget.set(target)
        coilingBack = false
        stabsFloor = false
        holdBackLeft = 0f
        reachProgress = 0f
        reachPath.planStraight(
            fromX = currentTipTarget.x,
            fromY = currentTipTarget.y,
            toX = target.x,
            toY = target.y
        )
        tentacle!!.setState(TentacleState.LUNGING)
    }

    /** [planHeldMove] reads [plantDirection]: a plant sets it before this call. */
    private fun startHold(target: Vector2, speed: Float, plants: Boolean, turnsInPlace: Boolean = false): Boolean {
        val state = tentacle?.getState() ?: return false
        if (!holding && state != TentacleState.IDLE) {
            GameLogger.error(TAG, "startHold(): the claw is busy: state=$state")
            return false
        }
        val moving = holding && state == TentacleState.LUNGING
        plantsOnArrival = plants
        if (moving && lungeTarget.epsilonEquals(target, 0.01f)) {
            holdSpeed = speed
            return true
        }
        val restarts = state == TentacleState.IDLE ||
            (state == TentacleState.PAUSING && !currentTipTarget.epsilonEquals(target, 0.01f))
        holding = true
        holdSpeed = speed
        lungeTarget.set(target)
        coilingBack = false
        stabsFloor = false
        if (moving && turnsInPlace) {
            reachProgress = 0f
            holdBackLeft = 0f
            reachPath.planStraight(
                fromX = currentTipTarget.x,
                fromY = currentTipTarget.y,
                toX = target.x,
                toY = target.y
            )
        } else if (moving) planHeldMove(fromRest = false) else if (restarts) planHeldMove(fromRest = true)
        if (restarts) tentacle!!.setState(TentacleState.LUNGING)
        return true
    }

    /**
     * Plans the head's way to [lungeTarget]: back along the body when the target lies on it, else a path that leaves
     * the way the head faces and turns no tighter than [WilyCapsuleTentacleReachPath.TURN_RADIUS] (a plant ends with a
     * straight approach along [plantDirection]). From a still head, a target far off its facing gets a straight line
     * instead.
     */
    private fun planHeldMove(fromRest: Boolean) {
        if (fromRest) {
            val back = chain.backingDistanceTo(target = lungeTarget, anchorGap = ConstVals.PPM.toFloat())
            if (back > 0f) {
                reachProgress = 0f
                holdBackLeft = back
                return
            }
            chain.headHeading(heading)
        } else if (holdBackLeft > 0f) chain.headHeading(heading).scl(-1f)
        else reachPath.tangentAt(distance = reachProgress, out = heading)
        reachProgress = 0f
        holdBackLeft = 0f
        val dx = lungeTarget.x - currentTipTarget.x
        val dy = lungeTarget.y - currentTipTarget.y
        val distance = sqrt(dx * dx + dy * dy)
        val facing = if (distance < 0.001f) 1f else (heading.x * dx + heading.y * dy) / distance
        val approach = minOf(
            PLANT_APPROACH * ConstVals.PPM,
            distance - 2f * WilyCapsuleTentacleReachPath.TURN_RADIUS * ConstVals.PPM
        )
        when {
            plantsOnArrival && approach >= 0.5f * ConstVals.PPM -> reachPath.planApproach(
                fromX = currentTipTarget.x,
                fromY = currentTipTarget.y,
                headingX = heading.x,
                headingY = heading.y,
                toX = lungeTarget.x,
                toY = lungeTarget.y,
                approachX = plantDirection.x,
                approachY = plantDirection.y,
                approach = approach
            )

            plantsOnArrival || (fromRest && facing < REST_TURN_COS) -> reachPath.planStraight(
                fromX = currentTipTarget.x,
                fromY = currentTipTarget.y,
                toX = lungeTarget.x,
                toY = lungeTarget.y
            )

            else -> reachPath.planFree(
                fromX = currentTipTarget.x,
                fromY = currentTipTarget.y,
                headingX = heading.x,
                headingY = heading.y,
                toX = lungeTarget.x,
                toY = lungeTarget.y
            )
        }
    }

    /** Ends a held move: a planted foot or a hanging claw returns to its idle point. */
    fun releaseHold() {
        if (!holding) return
        holding = false
        plantsOnArrival = false
        planted = false
        startReturn()
    }

    /**
     * Pulls a claw stuck in the floor out at once and calls off its lash, running or to come; it returns to its idle
     * point.
     */
    fun retract() {
        if (!stuckInFloor && !lashing && !lashPending) return
        stuckInFloor = false
        pinned = false
        lashPending = false
        startRecoil(velocity = tipVelocity)
    }

    /** The return backs the head along its body first ([updateReturn]). */
    private fun startReturn() {
        homeVelocity.setZero()
        tentacle!!.setState(TentacleState.RETURNING)
    }

    /**
     * The tip flows from its bite, or from where it is, back home, from [velocity] (game px per second): with a sweep
     * when the lunge asked for one and the stab is long enough.
     */
    private fun startRecoil(velocity: Vector2) {
        recoilBody.set(currentTipTarget).sub(anchor)
        val lineLength = recoilBody.len()
        if (lineLength < 0.001f) recoilBody.set(0f, -1f) else recoilBody.scl(1f / lineLength)
        lashing = lashPending && lineLength >= MIN_LASH_LINE * ConstVals.PPM
        if (lashing) recoilPath.beginSweep(
            from = currentTipTarget,
            velocity = velocity,
            body = recoilBody,
            home = currentIdleTarget,
            megaman = targetPlayer.body.getCenter(),
            sweepDirection = lashDirectionFrom(currentTipTarget.x),
            lingers = pinned,
            bounds = lashBounds,
            grounds = lashGrounds,
            peakSpeed = LASH_PEAK_SCALE * lashSpeed
        ) else recoilPath.beginPlain(
            from = currentTipTarget,
            velocity = velocity,
            body = recoilBody,
            home = currentIdleTarget,
            peakSpeed = RETURN_SPEED
        )
        lashPending = false
        pinned = false
        recoiling = true
        tentacle!!.setState(if (lashing) TentacleState.LUNGING else TentacleState.RETURNING)
    }

    /** The lash sweeps toward Mega Man, or toward the anchor's side when he is in line with the stab at [stabX]. */
    private fun lashDirectionFrom(stabX: Float): Float {
        val megamanX = targetPlayer.body.getCenter().x
        return when {
            megamanX > stabX + ConstVals.PPM / 2f -> 1f
            megamanX < stabX - ConstVals.PPM / 2f -> -1f
            else -> if (anchor.x > stabX) 1f else -1f
        }
    }

    /**
     * Hands the joints and the claw to [breakup] as they are drawn now; the caller then destroys this arm. An arm whose
     * joints have not spawned yet has nothing to hand over. The arm hangs from the hull and goes on with it; one whose
     * claw is in a surface or holds its place in the room bends between the hull and the claw, which stays.
     */
    fun handPartsTo(breakup: WilyCapsuleArmBreakup) {
        val clawIndex = chain.pointCount - 1
        val clawStays = inFloorContact || holdReached
        for (i in 0 until jointEntities.size) breakup.addPart(
            sprite = jointEntities[i].sprites[WilyCapsuleTentacleJoint.TAG],
            center = jointPositions[i],
            claw = false,
            step = i,
            hullShare = if (clawStays) 1f - i.toFloat() / clawIndex else 1f
        )
        val claw = scissor ?: return
        breakup.addPart(
            sprite = claw.sprites[WilyCapsuleTentacleScissor.TAG],
            center = jointPositions[clawIndex],
            claw = true,
            step = clawIndex,
            hullShare = if (clawStays) 0f else 1f
        )
    }

    // --- Per-frame update ---

    override fun update(delta: Float) {
        if (!on) return

        if (!tentacleSpawned && tentacle!!.existenceState.liveNow) {
            tentacleSpawned = true

            for (joint in jointEntities) joint.destroy()
            jointEntities.clear()

            repeat(SEGMENT_COUNT) {
                lines.add(GameLine().also { line ->
                    line.drawingColor = Color.GREEN
                    line.drawingShapeType = ShapeRenderer.ShapeType.Filled
                    line.drawingRenderType = GameLine.GameLineRenderingType.RECT_LINE
                    line.drawingThickness = LINE_THICKNESS
                })
            }

            val lastJointIndex = chain.pointCount - 1
            repeat(chain.pointCount) { i ->
                val pos = chain.point(i, jointPositions.add())

                if (i == lastJointIndex) {
                    // Spawn scissor at the tip instead of a regular joint
                    val scissorEntity = MegaEntityFactory.fetch(WilyCapsuleTentacleScissor::class)!!
                    scissorEntity.owner = this
                    scissorEntity.spawn(props(ConstKeys.CENTER pairTo pos))
                    scissor = scissorEntity
                } else {
                    val jointEntity = MegaEntityFactory.fetch(WilyCapsuleTentacleJoint::class)!!
                    jointEntity.owner = this
                    jointEntity.chainIndex = i
                    jointEntity.spawn(props(ConstKeys.CENTER pairTo pos))
                    jointEntities.add(jointEntity)
                }
            }

            clearDebugShapeSuppliers()
            for (line in lines) addDebugShapeSupplier { line }

            for (i in 0 until SEGMENT_COUNT) lines[i].let {
                it.setFirstLocalPoint(jointPositions[i])
                it.setSecondLocalPoint(jointPositions[i + 1])
            }

            return
        }

        if (!tentacleSpawned) return

        if (jointEntities.any { !it.existenceState.liveNow })
            throw IllegalStateException("Joint entities should be spawned by this point")

        time += delta
        updateIdleHead(delta)
        tentacle!!.setAnchor(anchor)

        when (tentacle!!.getState()) {
            TentacleState.IDLE -> {
                currentTipTarget.set(currentIdleTarget)
                tentacle!!.setTarget(currentTipTarget)
            }

            TentacleState.LUNGING -> when {
                recoiling -> updateRecoil(delta)
                holding -> updateHeldMove(delta)
                else -> updateStab(delta)
            }

            TentacleState.PAUSING -> updatePause(delta)
            TentacleState.RETURNING -> if (recoiling) updateRecoil(delta) else updateReturn(delta)
        }
        if (delta > 0f) tipVelocity.set(currentTipTarget).sub(lastTip).scl(1f / delta)
        lastTip.set(currentTipTarget)

        logTimer += delta
        if (logTimer >= LOG_INTERVAL) {
            logTimer = 0f
            val sb = StringBuilder("update(): jointEntities.size=${jointEntities.size}")
            for (i in 0 until jointEntities.size) {
                val center = jointEntities[i].body.getCenter()
                sb.append(", joint[$i]=(${center.x}, ${center.y})")
            }
            GameLogger.debug(TAG, sb.toString())
        }

        updateChain(delta)
    }

    /**
     * The idle head's place this frame, [currentIdleTarget]: the pose plus the drift from the anchor, kept out of the
     * keep-out boxes (with [KEEP_OUT_PAD]), followed from the anchor by a smooth spring (see [IDLE_FOLLOW_RATE]); a
     * head that the spring still carries into a box is pushed out of it. It runs in every state, so a claw that comes
     * back to idle meets a smooth target.
     */
    private fun updateIdleHead(delta: Float) {
        val raw = GameObjectPools.fetch(Vector2::class).set(anchor).add(idleOffsetGoal)
        if (driftOn) raw.add(drift.offset(time = time, out = GameObjectPools.fetch(Vector2::class)))
        if (keepsOut) keepOut(
            point = raw,
            from = lastIdleHead,
            pad = KEEP_OUT_PAD * ConstVals.PPM,
            padBelow = KEEP_OUT_BELOW * ConstVals.PPM,
            isGoal = true,
            exits = keepOutExits
        )
        val goalX = raw.x - anchor.x
        val goalY = raw.y - anchor.y
        val rate = IDLE_FOLLOW_RATE
        val pullX = rate * rate * (goalX - idleFollowOffset.x) - 2f * rate * idleFollowVelocity.x
        val pullY = rate * rate * (goalY - idleFollowOffset.y) - 2f * rate * idleFollowVelocity.y
        val speed = idleFollowVelocity.len()
        if (speed > 0.001f) {
            val dirX = idleFollowVelocity.x / speed
            val dirY = idleFollowVelocity.y / speed
            val along = minOf(speed + (pullX * dirX + pullY * dirY) * delta, POSE_SPEED * ConstVals.PPM)
            var sideX = (pullX - (pullX * dirX + pullY * dirY) * dirX) * delta
            var sideY = (pullY - (pullX * dirX + pullY * dirY) * dirY) * delta
            val side = sqrt(sideX * sideX + sideY * sideY)
            val maxSide = maxOf(
                along * along / (WilyCapsuleTentacleReachPath.TURN_RADIUS * ConstVals.PPM),
                IDLE_SLOW_TURN_PULL * ConstVals.PPM
            ) * delta
            if (side > maxSide) {
                sideX *= maxSide / side
                sideY *= maxSide / side
            }
            idleFollowVelocity.set(dirX * along + sideX, dirY * along + sideY)
        } else idleFollowVelocity.add(pullX * delta, pullY * delta)
        idleFollowVelocity.limit(POSE_SPEED * ConstVals.PPM)
        idleFollowOffset.mulAdd(idleFollowVelocity, delta)
        currentIdleTarget.set(anchor).add(idleFollowOffset)
        val beforeX = currentIdleTarget.x
        val beforeY = currentIdleTarget.y
        if (keepsOut) keepOut(
            point = currentIdleTarget,
            from = lastIdleHead,
            pad = 0f,
            padBelow = 0f,
            isGoal = false,
            exits = headKeepOutExits
        )
        if (currentIdleTarget.x != beforeX) idleFollowVelocity.x = 0f
        if (currentIdleTarget.y != beforeY) idleFollowVelocity.y = 0f
        idleFollowOffset.set(currentIdleTarget).sub(anchor)
        lastIdleHead.set(currentIdleTarget)
    }

    /**
     * A stab (or a coil): the tip moves straight to its target. A SIMPLE stab eases in and out ([easedStabSpeed]), and
     * one that bites in the air flows into its recoil in the same frame.
     */
    private fun updateStab(delta: Float) {
        val simple = currentLungeType == LungeType.SIMPLE
        val target = if (coilingBack) coilBackTarget else lungeTarget
        val dx = target.x - currentTipTarget.x
        val dy = target.y - currentTipTarget.y
        val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
        if (simple) stabSpeed = easedStabSpeed(distance = dist / ConstVals.PPM, delta = delta)
        val speed = if (simple) stabSpeed else lungingTipSpeed()
        val step = speed * delta * ConstVals.PPM
        if (dist > step) {
            currentTipTarget.x += dx / dist * step
            currentTipTarget.y += dy / dist * step
        } else {
            currentTipTarget.set(target)
            if (coilingBack) coilingBack = false
            else if (simple && !stabsFloor) {
                val velocity = GameObjectPools.fetch(Vector2::class)
                if (dist > 0.001f) velocity.set(dx, dy).scl(speed * ConstVals.PPM / dist) else velocity.setZero()
                startRecoil(velocity)
                updateRecoil(if (step > 0f) delta * (1f - dist / step) else 0f)
            } else arrive()
        }
        if (simple && stabLength > 0f) {
            val done = 1f - currentTipTarget.dst(target) / stabLength
            chain.straightGoal = ((done - STRETCH_START) / (STRETCH_END - STRETCH_START)).coerceIn(0f, 1f)
        }
        tentacle!!.setTarget(currentTipTarget)
    }

    /** The speed (tiles per second) of a SIMPLE stab with [distance] (tiles) to go. */
    private fun easedStabSpeed(distance: Float, delta: Float): Float {
        val braking = (lungeSpeed * lungeSpeed - BITE_SPEED * BITE_SPEED) / BITE_EASE_DISTANCE
        return minOf(
            stabSpeed + STAB_ACCELERATION * delta,
            lungeSpeed,
            sqrt(BITE_SPEED * BITE_SPEED + braking * distance)
        )
    }

    /** A held move: the head backs along its body, then follows its planned path ([planHeldMove]) at the hold speed. */
    private fun updateHeldMove(delta: Float) {
        var step = holdSpeed * delta * ConstVals.PPM
        if (holdBackLeft > 0f) {
            val back = minOf(step, holdBackLeft)
            chain.pointAlongBody(distance = back, out = currentTipTarget)
            holdBackLeft -= back
            step -= back
            if (holdBackLeft <= 0f) reachPath.planStraight(
                fromX = currentTipTarget.x,
                fromY = currentTipTarget.y,
                toX = lungeTarget.x,
                toY = lungeTarget.y
            )
            if (holdBackLeft > 0f || step <= 0f) {
                tentacle!!.setTarget(currentTipTarget)
                if (holdBackLeft <= 0f && reachPath.length <= 0.01f) arrive()
                return
            }
        }
        reachProgress += step
        reachPath.pointAt(distance = reachProgress, out = currentTipTarget)
        if (reachProgress >= reachPath.length) {
            currentTipTarget.set(lungeTarget)
            arrive()
        }
        tentacle!!.setTarget(currentTipTarget)
    }

    /** The tip reached its target: a stab sticks or pauses, a plant stands, a held move holds. */
    private fun arrive() {
        pauseTimer = 0f
        if (stabsFloor) {
            stabsFloor = false
            stuckInFloor = true
            floorContactTime = 0f
        }
        if (plantsOnArrival) {
            plantsOnArrival = false
            planted = true
            floorContactTime = 0f
        }
        tentacle!!.setState(TentacleState.PAUSING)
    }

    private fun updatePause(delta: Float) {
        if (holding) {
            if (planted) floorContactTime += delta
            return
        }
        if (stuckInFloor) {
            floorContactTime += delta
            if (floorContactTime >= STICK_DURATION) {
                stuckInFloor = false
                pinned = false
                startRecoil(velocity = GameObjectPools.fetch(Vector2::class).setZero())
            }
            return
        }
        pauseTimer += delta
        if (pauseTimer < LUNGE_PAUSE_DURATION) return
        pauseTimer = 0f
        when (currentLungeType) {
            LungeType.SIMPLE -> error("A SIMPLE stab recoils from its bite or its stick, with no pause")

            LungeType.MULTI_STEP -> {
                if (lungePhase == 0) {
                    // Fire the second lunge, pulled slightly toward the anchor
                    // so it's not aimed perfectly at Mega Man
                    lungePhase = 1
                    val megaCenter = targetPlayer.body.getCenter()
                    lungeTarget.set(
                        megaCenter.x + (anchor.x - megaCenter.x) * MULTI_STEP_PULL_TOWARD_ANCHOR,
                        megaCenter.y + (anchor.y - megaCenter.y) * MULTI_STEP_PULL_TOWARD_ANCHOR
                    )
                    tentacle!!.setState(TentacleState.LUNGING)
                } else startReturn()
            }

            LungeType.LUNGE_PAST_AND_SWIPE -> {
                if (lungePhase == 0) {
                    // Coil back before swiping
                    val swipeUp = targetPlayer.body.getY() > currentTipTarget.y
                    val swipeDir = if (swipeUp) 1f else -1f

                    // Extend further horizontally away from the anchor during swipe
                    val horizDir = if (currentTipTarget.x > anchor.x) 1f else -1f
                    val horizExtend = horizDir * SWIPE_HORIZONTAL_EXTEND * ConstVals.PPM

                    // Swipe target
                    lungeTarget.set(
                        currentTipTarget.x + horizExtend,
                        currentTipTarget.y + swipeDir * SWIPE_DISTANCE * ConstVals.PPM
                    )

                    // Coil back target (opposite direction vertically, same horizontal extend)
                    coilBackTarget.set(
                        currentTipTarget.x + horizExtend * 0.5f,
                        currentTipTarget.y - swipeDir * COIL_BACK_DISTANCE * ConstVals.PPM
                    )
                    coilingBack = true

                    lungePhase = 1
                    tentacle!!.setState(TentacleState.LUNGING)
                } else startReturn()
            }
        }
    }

    /**
     * The return of a held move, or of a stab that is not SIMPLE: the head backs along its body at [RETURN_SPEED] until the body is [HOME_LEAD] longer than the rest
     * distance. After a short stab at a platform rider it backs on until it is out of the keep-out box, at most to the
     * anchor, where it waits while a pulled hull holds the anchor in the box. Then the claw is idle, and the idle head's
     * follow ([IDLE_FOLLOW_RATE]) takes the head home from where it is, at the speed and in the direction it backed, so
     * it turns home no tighter than [WilyCapsuleTentacleReachPath.TURN_RADIUS].
     */
    private fun updateReturn(delta: Float) {
        val spare = chain.bodyLength - currentIdleTarget.dst(anchor) - HOME_LEAD * ConstVals.PPM
        val room = if (inKeepOutBox(currentTipTarget)) chain.bodyLength else spare
        if (room > 0f) {
            val back = minOf(RETURN_SPEED * delta * ConstVals.PPM, room)
            val fromX = currentTipTarget.x
            val fromY = currentTipTarget.y
            chain.pointAlongBody(distance = back, out = currentTipTarget)
            homeVelocity.set(currentTipTarget.x - fromX, currentTipTarget.y - fromY).scl(1f / delta)
            tentacle!!.setTarget(currentTipTarget)
            return
        }
        idleFollowOffset.set(currentTipTarget).sub(anchor)
        idleFollowVelocity.set(homeVelocity)
        lastIdleHead.set(currentTipTarget)
        keepOutExits.clear()
        headKeepOutExits.clear()
        tentacle!!.setState(TentacleState.IDLE)
    }

    /** The speed (tiles per second) of the tip in a lunge or a coil. */
    private fun lungingTipSpeed() = if (coilingBack) COIL_BACK_SPEED else lungeSpeed

    /** Moves the tip along its recoil; at its end the tip is on the idle head, and the claw is idle. */
    private fun updateRecoil(delta: Float) {
        recoilPath.update(
            delta = delta,
            home = currentIdleTarget,
            out = currentTipTarget
        )
        tentacle!!.setTarget(currentTipTarget)
        if (lashing && !recoilPath.sweeping) {
            lashing = false
            tentacle!!.setState(TentacleState.RETURNING)
        }
        if (!recoilPath.done) return
        lashing = false
        recoiling = false
        tentacle!!.setState(TentacleState.IDLE)
    }

    /**
     * Moves the body after the head (the snake, [WilyCapsuleTentacleChain]): a stab stretches it
     * straight; a recoil bends it with a wide wave and a sway behind the head; a held move or a return lets it follow
     * the head's trail with the slither; an idle claw hangs, and the body of a stuck one is slack. The joints, the scissor and the debug lines follow the chain's points, evenly spaced along the body.
     */
    private fun updateChain(delta: Float) {
        val mode = when (tentacle!!.getState()) {
            TentacleState.IDLE -> WilyCapsuleTentacleChain.BodyMode.CARRIED
            TentacleState.LUNGING -> when {
                holding -> WilyCapsuleTentacleChain.BodyMode.TRAVEL
                recoiling -> WilyCapsuleTentacleChain.BodyMode.RECOIL
                currentLungeType == LungeType.SIMPLE -> WilyCapsuleTentacleChain.BodyMode.STRIKE
                else -> WilyCapsuleTentacleChain.BodyMode.STRAIGHT
            }

            TentacleState.PAUSING -> if (holding || stuckInFloor) WilyCapsuleTentacleChain.BodyMode.HELD
            else WilyCapsuleTentacleChain.BodyMode.STRAIGHT

            TentacleState.RETURNING -> if (recoiling) WilyCapsuleTentacleChain.BodyMode.RECOIL
            else WilyCapsuleTentacleChain.BodyMode.RETURN
        }
        chain.update(delta = delta, anchor = anchor, head = currentTipTarget, mode = mode)

        val lastIndex = chain.pointCount - 1
        for (i in 0 until chain.pointCount) {
            val position = chain.point(i, jointPositions[i])
            if (i == lastIndex) scissor?.body?.setCenter(position)
            else jointEntities[i].body.setCenter(position)
        }
        for (i in 0 until SEGMENT_COUNT) lines[i].let {
            it.setFirstLocalPoint(jointPositions[i])
            it.setSecondLocalPoint(jointPositions[i + 1])
        }
    }

    /**
     * The direction of the body at point [index] (from the anchor, 0, to the claw), from its neighbors, toward the
     * claw; a joint's sprite turns with it.
     */
    fun bodyDirection(index: Int, out: Vector2): Vector2 {
        if (jointPositions.size < 2) return out.set(0f, -1f)
        val last = jointPositions.size - 1
        val before = jointPositions[maxOf(0, index - 1)]
        val after = jointPositions[minOf(last, index + 1)]
        return out.set(after).sub(before)
    }

    private fun inKeepOutBox(point: Vector2): Boolean {
        if (!keepsOut) return false
        for (i in 0 until idleKeepOut.size) {
            val box = idleKeepOut[i]
            if (point.x > box.getX() && point.x < box.getMaxX() && point.y > box.getY() && point.y < box.getMaxY())
                return true
        }
        return false
    }

    /**
     * Pushes [point] out of each keep-out box, grown by [pad] (game px) and by [padBelow] more at its bottom, through
     * the side it came in by from [from], and keeps that side in [exits] while the point stays in, so the point slides
     * along the box and never moves to another side in one frame. [from] is the head's last place in both calls.
     *
     * The head itself (not [isGoal]) that rises into a box from below slides along the bottom. The goal never leaves
     * through the bottom: while the head is under the box, a goal in or above the box goes to the side nearer the
     * anchor, or the head would stay under the box. A point that starts inside leaves through the top while the anchor is
     * above the box, else through the side nearer the anchor (the goal) or nearer the point (the head).
     */
    private fun keepOut(
        point: Vector2,
        from: Vector2,
        pad: Float,
        padBelow: Float,
        isGoal: Boolean,
        exits: IntArray
    ) {
        while (exits.size < idleKeepOut.size) exits.add(NO_EXIT)
        for (i in 0 until idleKeepOut.size) {
            val box = idleKeepOut[i]
            val minX = box.getX() - pad
            val maxX = box.getMaxX() + pad
            val minY = box.getY() - pad - padBelow
            val maxY = box.getMaxY() + pad
            val below = from.y <= box.getY()
            val blocksGoal = isGoal && below && from.x > box.getX() && from.x < box.getMaxX()
            if (point.x <= minX || point.x >= maxX || point.y <= minY || (point.y >= maxY && !blocksGoal)) {
                exits[i] = NO_EXIT
                continue
            }
            if (exits[i] == NO_EXIT || (exits[i] == EXIT_TOP && below)) exits[i] = when {
                from.y >= maxY -> EXIT_TOP
                from.x <= minX -> EXIT_LEFT
                from.x >= maxX -> EXIT_RIGHT
                below && !isGoal -> EXIT_BOTTOM
                anchor.y >= maxY && !below -> EXIT_TOP
                (if (isGoal) anchor.x else point.x) < (minX + maxX) / 2f -> EXIT_LEFT
                else -> EXIT_RIGHT
            }
            when (exits[i]) {
                EXIT_TOP -> point.y = maxY
                EXIT_LEFT -> point.x = minX
                EXIT_BOTTOM -> point.y = minY
                else -> point.x = maxX
            }
        }
    }

    override fun getType() = EntityType.SPECIAL
}
