package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs
import kotlin.math.sqrt

class WilyCapsuleTentacle(services: MegaServices) : MegaGameEntity(services), IDrawableShapesEntity, Updatable,
    IActivatable {

    companion object {
        const val TAG = "WilyCapsuleTentacle"

        /** How long a stab that reaches the floor keeps the claw stuck there. */
        const val STICK_DURATION = 1f

        /** The links of the body: one less than the points of [CHAIN_FRACTIONS]. */
        private const val SEGMENT_COUNT = 3
        private const val LINE_THICKNESS = 0.1f * ConstVals.PPM

        private const val DEFAULT_IDLE_OFFSET = 2f

        // Idle tip drift: sine base + random wander layered on top
        private const val TIP_DRIFT_RADIUS = 0.5f * ConstVals.PPM
        private const val TIP_DRIFT_SPEED_X = 0.65f
        private const val TIP_DRIFT_SPEED_Y = 0.43f

        // Random wander
        private const val WANDER_RADIUS = 1f * ConstVals.PPM
        private const val WANDER_RETARGET_MIN = 1f
        private const val WANDER_RETARGET_MAX = 3f
        private const val WANDER_LERP_SPEED = 3f

        /** Where the joints rest on the line from the anchor to the tip; the last link is the longest. */
        private val CHAIN_FRACTIONS = floatArrayOf(0f, 0.3f, 0.6f, 1f)

        /**
         * The tip path line: dashes of the white color region, tinted a dark grey of the game's NES art (80, 80, 80),
         * under Mega Man and the shots.
         */
        const val TIP_PATH_KEY_PREFIX = "${TAG}_tip_path_"
        private val TIP_PATH_COLOR = Color(80f / 255f, 80f / 255f, 80f / 255f, 1f)
        private var tipPathRegion: TextureRegion? = null

        // Logging
        private const val LOG_INTERVAL = 2f

        // Lunge movement
        private const val LUNGE_SPEED = 11f
        private const val LUNGE_SPEED_HARD = 13f
        private const val LUNGE_PAUSE_DURATION = 0.15f
        private const val RETURN_SPEED = 18f

        // Pin hold
        private const val PIN_DURATION = 0.35f

        /**
         * The lash after a stab: the tip pulls back this far (tiles) at the windup speed, the same in both modes, then
         * sweeps this far toward Mega Man at the stab's height. In the lash each link of the body keeps at least
         * [LASH_MIN_LINK] (tiles) long, so the gap between two parts is wider than Mega Man is tall, and the body
         * droops ([LASH_DROOP]): it stays high and drops steeply to the tip, so a jump over the low tip passes under
         * the joints.
         */
        private const val LASH_WINDUP_DISTANCE = 1f
        private const val LASH_WINDUP_SPEED = 2.5f
        private const val LASH_DISTANCE = 6f
        private const val LASH_MIN_LINK = 3.5f
        private const val LASH_DROOP = 4f

        /** The rise after a lash goes straight up unless Mega Man is this close (tiles) to the tip in x. */
        private const val LASH_RISE_CLEAR_X = 2f

        // Floor stab: the tip stops this far above the floor, so the blade bites into it
        private const val FLOOR_TIP_HEIGHT = 0.75f
        private const val FLOOR_STAB_MIN_DROP = 1f

        // Idle pose change
        private const val POSE_SPEED = 10f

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

    /** What the owner planned for the tip: a stab ([planStab]) or a path of points ([planTipPath]). */
    private enum class TipPlan { NONE, STAB, PATH }

    private enum class LashPhase { WINDUP, SWEEP, RISE }

    override var on = true

    // When true, the scissor tip chomps even though the tentacle stays idle (used during the boss CHARGE).
    var chomping = false

    /** When false, the idle tip keeps still at its pose: no sine drift and no wander (a limp claw). */
    var driftOn = true

    /**
     * Boxes (game px) that the idle tip, drift included, never enters. The owner fills it right after spawn(), which can
     * run onSpawn() later, so only onDestroy() clears it. A tip that
     * would go in leaves through the top while the anchor is above the box, else through the side nearer the anchor,
     * so the claw never hangs down through a box. Only the idle tip: a lunge and a held move go through.
     */
    val idleKeepOut = Array<GameRectangle>()

    /**
     * The x span (game px, its x and its max x) that a lash ([lunge]) stays in. The owner sets it right after spawn(),
     * as [idleKeepOut]; onSpawn() does not touch it.
     */
    val lashBounds = GameRectangle()

    // --- Child tentacle ---

    private var tentacle: WavyTentacleOfJoints? = null
    private var tentacleSpawned = false

    // --- Scissor tip entity ---

    private var scissor: WilyCapsuleTentacleScissor? = null

    // --- Drawable shapes ---

    private val lines = Array<GameLine>()

    // --- The body: joint points from the anchor to the tip ---

    private val chain = WilyCapsuleTentacleChain(CHAIN_FRACTIONS)
    private val writhe = WilyCapsuleTentacleWrithe()

    // --- Tip path line and the owner's plan for the tip ---

    private val tipPathLine = WilyCapsuleTentacleTipPathLine()
    private var tipPlan = TipPlan.NONE
    private val plannedStabTarget = Vector2()
    private var plannedStabFloorY = 0f
    private var plannedStabHitsFloor = false
    private var plannedStabLashes = false
    private val plannedPath = OwnedArray { Vector2() }
    private val stabScratch = Vector2()

    // --- Joint entities ---

    private val jointPositions = OwnedArray { Vector2() }
    private val jointEntities = Array<WilyCapsuleTentacleJoint>()

    // --- Anchor and idle offset ---

    private val anchor = Vector2()
    private val idleOffset = Vector2()
    private val idleOffsetGoal = Vector2()

    // --- Time and drift ---

    private var time = 0f
    private var tipDriftPhaseX = 0f
    private var tipDriftPhaseY = 0f

    private val wanderOffset = Vector2()
    private val wanderGoal = Vector2()
    private var wanderTimer = 0f
    private var wanderRetargetTime = 0f

    // Computed each frame
    private val currentIdleTarget = Vector2()
    private val currentTipTarget = Vector2()

    // --- Lunge state ---

    private var pauseTimer = 0f

    private val lungeTarget = Vector2()

    private var coilingBack = false
    private val coilBackTarget = Vector2()

    private var pinned = false
    private var pinTimer = 0f

    private var stabsFloor = false

    private var lashSpeed = 0f
    private var lashPending = false
    private var lashPhase = LashPhase.WINDUP
    private var lashDirection = 1f
    private var lashEndX = 0f

    /**
     * The claw lashes: it pulls back, sweeps sideways at the height of its stab, and rises straight up to its anchor's
     * height before it returns, so the return never cuts back through the floor it swept.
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

    /** A [plant] has reached the floor: the claw stands there as a foot until [releaseHold]. */
    var planted = false
        private set

    /** The claw is in the floor: stuck after a stab, or planted as a foot. */
    val inFloorContact: Boolean
        get() = stuckInFloor || planted

    /** The time since the claw reached the floor, stuck or planted. */
    var floorContactTime = 0f
        private set

    /** The floor top under the claw, stuck or planted. */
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
        if (tipPathRegion == null)
            tipPathRegion = services.assets.getTextureAtlas(TextureAsset.COLORS.source).findRegion(ConstKeys.WHITE)
        super.init()
        addComponent(DrawableShapesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(defineSpritesComponent())
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until WilyCapsuleTentacleTipPathLine.DASH_CAPACITY) builder
            .sprite(
                "$TIP_PATH_KEY_PREFIX$i",
                GameSprite(tipPathRegion!!, DrawingPriority(DrawingSection.PLAYGROUND, 0)).also {
                    it.color = TIP_PATH_COLOR
                }
            )
            .preProcess { _, sprite -> placeTipPathDash(sprite, i) }
        return builder.build()
    }

    /** A dash of the tip path line: decorative, no fixtures; hidden past the line's dashes and while not on. */
    private fun placeTipPathDash(sprite: GameSprite, index: Int) {
        sprite.hidden = !on || index >= tipPathLine.dashCount
        if (sprite.hidden) return
        val center = tipPathLine.dashCenter(index, GameObjectPools.fetch(Vector2::class))
        val length = WilyCapsuleTentacleTipPathLine.DASH_LENGTH
        val thickness = WilyCapsuleTentacleTipPathLine.DASH_THICKNESS
        if (tipPathLine.dashAlongX(index)) sprite.setSize(length, thickness) else sprite.setSize(thickness, length)
        sprite.setCenter(center.x, center.y)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        on = spawnProps.getOrDefault(ConstKeys.ON, true, Boolean::class)
        chomping = false
        driftOn = true
        writhe.reset()
        tipPlan = TipPlan.NONE
        tipPathLine.clear()

        time = 0f
        logTimer = 0f

        pauseTimer = 0f

        pinned = false
        pinTimer = 0f

        stabsFloor = false
        stuckInFloor = false
        lashSpeed = 0f
        lashPending = false
        lashing = false
        lashPhase = LashPhase.WINDUP
        holding = false
        plantsOnArrival = false
        holdSpeed = 0f
        lungeSpeed = 0f
        planted = false
        floorContactTime = 0f
        floorContactY = 0f

        coilingBack = false

        lungePhase = 0
        lungeCount = 0
        currentLungeType = LungeType.SIMPLE

        val anchorPos = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        anchor.set(anchorPos)

        val offset = spawnProps.get(ConstKeys.OFFSET, Vector2::class)
        if (offset != null) idleOffset.set(offset) else idleOffset.set(0f, -DEFAULT_IDLE_OFFSET * ConstVals.PPM)
        idleOffsetGoal.set(idleOffset)

        currentIdleTarget.set(anchor).add(idleOffset)
        currentTipTarget.set(currentIdleTarget)

        tipDriftPhaseX = services.random.nextFloat(0f, MathUtils.PI2)
        tipDriftPhaseY = services.random.nextFloat(0f, MathUtils.PI2)

        wanderOffset.setZero()
        rollWanderGoal()
        wanderTimer = 0f
        wanderRetargetTime = services.random.nextFloat(WANDER_RETARGET_MIN, WANDER_RETARGET_MAX)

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

    /**
     * The tell that the claw is about to act: the writhe ramps up to full and the chain shivers. The boss calls it at
     * the start of an attack's tell for each claw that the attack moves.
     */
    fun warnWrithe() = writhe.warn()

    /** The side step (game px) of the chain part at [partIndex] (0 at the anchor) for the tell's shiver. */
    fun shiverOffsetX(partIndex: Int) = writhe.shiverOffsetX(partIndex)

    /**
     * Plans the stab that [lunge] (a SIMPLE one) with the same arguments makes, with its lash when [lashSpeed] is above
     * 0. The tip path line shows it while the claw is warned and still hangs (a tell). The owner calls it each frame
     * of the tell, so the line follows an aim that has not locked; the plan holds until the claw's next move starts.
     */
    fun planStab(target: Vector2, floorY: Float?, lashSpeed: Float) {
        tipPlan = TipPlan.STAB
        plannedStabTarget.set(target)
        plannedStabHitsFloor = floorY != null
        plannedStabFloorY = floorY ?: 0f
        plannedStabLashes = lashSpeed > 0f
    }

    /**
     * Plans the tip's path through [waypoints] (game px), in order, for a tell or a held move that the owner drives (a
     * walk step). The line shows it while the claw is warned and hangs, or while it holds; the plan holds until the
     * claw's next move starts ([reachAndHold] and [plant] clear it), so the owner plans again after such a call.
     */
    fun planTipPath(waypoints: OwnedArray<Vector2>) {
        tipPlan = TipPlan.PATH
        plannedPath.clear()
        for (i in 0 until waypoints.size) plannedPath.add().set(waypoints[i])
    }

    /** The idle offset from the anchor (game px) that the claw moves to at [POSE_SPEED]; a tell sets it. */
    fun setIdlePose(offset: Vector2) {
        idleOffsetGoal.set(offset)
    }

    /**
     * @param floorY the floor under the target. A SIMPLE stab that points down then goes on to the floor at the
     * target's x and sticks there for [STICK_DURATION]; other lunge types ignore it.
     * @param speed the speed of the lunge toward its target, in tiles per second.
     * @param lashSpeed above 0, the claw lashes at this speed (tiles per second) when the stab ends (after its pause,
     * its pin or its stick), inside [lashBounds]; 0 for a plain return.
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

        tipPlan = TipPlan.NONE
        lungeSpeed = speed
        this.lashSpeed = lashSpeed
        lashPending = lashSpeed > 0f
        lashing = false
        lashPhase = LashPhase.WINDUP
        chain.crack(if (target.x > anchor.x) 1f else -1f)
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

        tentacle!!.setState(TentacleState.LUNGING)
    }

    /**
     * @param floorY as in [lunge]; a pin that sticks in the floor holds for [STICK_DURATION], not the pin time.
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
        pinTimer = 0f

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
     */
    fun reachAndHold(target: Vector2, speed: Float) {
        if (!startHold(target, speed)) return
        plantsOnArrival = false
        planted = false
    }

    /**
     * Brings the tip down to [target] at [speed] (tiles per second); there the claw stands as a foot on the floor at
     * [floorY] ([planted]) until [releaseHold].
     */
    fun plant(target: Vector2, floorY: Float, speed: Float) {
        if (!startHold(target, speed)) return
        plantsOnArrival = true
        planted = false
        floorContactY = floorY
    }

    private fun startHold(target: Vector2, speed: Float): Boolean {
        val state = tentacle?.getState() ?: return false
        if (!holding && state != TentacleState.IDLE) {
            GameLogger.error(TAG, "startHold(): the claw is busy: state=$state")
            return false
        }
        tipPlan = TipPlan.NONE
        holding = true
        holdSpeed = speed
        lungeTarget.set(target)
        coilingBack = false
        stabsFloor = false
        if (state == TentacleState.IDLE ||
            (state == TentacleState.PAUSING && !currentTipTarget.epsilonEquals(target, 0.01f))
        ) tentacle!!.setState(TentacleState.LUNGING)
        return true
    }

    /** Ends a held move: a planted foot or a hanging claw returns to its idle point. */
    fun releaseHold() {
        if (!holding) return
        tipPlan = TipPlan.NONE
        holding = false
        plantsOnArrival = false
        planted = false
        tentacle!!.setState(TentacleState.RETURNING)
    }

    /**
     * Pulls a claw stuck in the floor out at once and calls off its lash, running or to come; it returns to its idle
     * point.
     */
    fun retract() {
        if (!stuckInFloor && !lashing && !lashPending) return
        tipPlan = TipPlan.NONE
        stuckInFloor = false
        pinned = false
        lashPending = false
        lashing = false
        lashPhase = LashPhase.WINDUP
        tentacle!!.setState(TentacleState.RETURNING)
    }

    /** Ends a stab: the claw lashes when its lunge asked for it, else it returns. */
    private fun endStab() {
        if (!lashPending) {
            tentacle!!.setState(TentacleState.RETURNING)
            return
        }
        lashPending = false
        lashing = true
        lashPhase = LashPhase.WINDUP
        lashDirection = lashDirectionFrom(currentTipTarget.x)
        lashEndX = lashSweepEndX(
            stabX = currentTipTarget.x,
            direction = lashDirection
        )
        lungeTarget.set(
            lashWindupX(
                stabX = currentTipTarget.x,
                direction = lashDirection
            ),
            currentTipTarget.y
        )
        tentacle!!.setState(TentacleState.LUNGING)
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

    private fun lashWindupX(stabX: Float, direction: Float) =
        (stabX - direction * LASH_WINDUP_DISTANCE * ConstVals.PPM).coerceIn(lashBounds.getX(), lashBounds.getMaxX())

    private fun lashSweepEndX(stabX: Float, direction: Float) =
        (stabX + direction * LASH_DISTANCE * ConstVals.PPM).coerceIn(lashBounds.getX(), lashBounds.getMaxX())

    /**
     * Where the rise after a lash's sweep ends in x, from the sweep's end at ([tipX], [tipY]): straight up, or, when
     * Mega Man is near the tip (cornered at the end of the sweep), at 45 degrees away from him, so the rise never
     * comes up under him.
     */
    private fun lashRiseX(tipX: Float, tipY: Float): Float {
        val megamanX = targetPlayer.body.getCenter().x
        val dx = megamanX - tipX
        if (abs(dx) >= LASH_RISE_CLEAR_X * ConstVals.PPM) return tipX
        val away = when {
            dx > 0f -> -1f
            dx < 0f -> 1f
            else -> if (anchor.x > tipX) 1f else -1f
        }
        return (tipX + away * (anchor.y - tipY)).coerceIn(lashBounds.getX(), lashBounds.getMaxX())
    }

    fun explodeAndDestroy() {
        for (joint in jointEntities) {
            val explosion = MegaEntityFactory.fetch(Explosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.POSITION pairTo joint.body.getCenter(),
                    ConstKeys.DAMAGER pairTo false,
                )
            )
        }
        scissor?.let {
            val explosion = MegaEntityFactory.fetch(Explosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.POSITION pairTo it.body.getCenter(),
                    ConstKeys.DAMAGER pairTo false,
                )
            )
        }
        destroy()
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
                    scissorEntity.spawn(
                        props(
                            ConstKeys.CENTER pairTo pos,
                            ConstKeys.INDEX pairTo i
                        )
                    )
                    scissor = scissorEntity
                } else {
                    val jointEntity = MegaEntityFactory.fetch(WilyCapsuleTentacleJoint::class)!!
                    jointEntity.owner = this
                    jointEntity.spawn(
                        props(
                            ConstKeys.CENTER pairTo pos,
                            ConstKeys.INDEX pairTo i
                        )
                    )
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

        // Update random wander
        wanderTimer += delta
        if (wanderTimer >= wanderRetargetTime) {
            wanderTimer = 0f
            wanderRetargetTime = services.random.nextFloat(WANDER_RETARGET_MIN, WANDER_RETARGET_MAX)
            rollWanderGoal()
        }
        wanderOffset.x = MathUtils.lerp(wanderOffset.x, wanderGoal.x, WANDER_LERP_SPEED * delta)
        wanderOffset.y = MathUtils.lerp(wanderOffset.y, wanderGoal.y, WANDER_LERP_SPEED * delta)

        val poseDx = idleOffsetGoal.x - idleOffset.x
        val poseDy = idleOffsetGoal.y - idleOffset.y
        val poseDistance = sqrt(poseDx * poseDx + poseDy * poseDy)
        val poseStep = POSE_SPEED * ConstVals.PPM * delta
        if (poseDistance <= poseStep) idleOffset.set(idleOffsetGoal)
        else idleOffset.add(poseDx / poseDistance * poseStep, poseDy / poseDistance * poseStep)

        // Compute idle target = anchor + idleOffset + sine drift + random wander
        currentIdleTarget.set(anchor).add(idleOffset)
        if (driftOn) {
            currentIdleTarget.x += MathUtils.sin(time * TIP_DRIFT_SPEED_X + tipDriftPhaseX) * TIP_DRIFT_RADIUS
            currentIdleTarget.y += MathUtils.sin(time * TIP_DRIFT_SPEED_Y + tipDriftPhaseY) * TIP_DRIFT_RADIUS
            currentIdleTarget.add(wanderOffset)
        }
        keepIdleTargetOut()

        tentacle!!.setAnchor(anchor)

        // Run the lunge state machine
        when (tentacle!!.getState()) {
            TentacleState.IDLE -> {
                currentTipTarget.set(currentIdleTarget)
                tentacle!!.setTarget(currentTipTarget)
            }

            TentacleState.LUNGING -> {
                val target = if (coilingBack) coilBackTarget else lungeTarget

                val dx = target.x - currentTipTarget.x
                val dy = target.y - currentTipTarget.y
                val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()

                val step = lungingTipSpeed() * delta * ConstVals.PPM

                if (dist <= step) {
                    currentTipTarget.set(target)
                    if (coilingBack) {
                        coilingBack = false
                        // Stay in LUNGING — next frame will chase lungeTarget
                    } else if (lashing && lashPhase == LashPhase.WINDUP) {
                        lashPhase = LashPhase.SWEEP
                        lungeTarget.set(lashEndX, currentTipTarget.y)
                        chain.crack(-lashDirection)
                    } else if (lashing && lashPhase == LashPhase.SWEEP && currentTipTarget.y < anchor.y) {
                        lashPhase = LashPhase.RISE
                        lungeTarget.set(
                            lashRiseX(
                                tipX = currentTipTarget.x,
                                tipY = currentTipTarget.y
                            ),
                            anchor.y
                        )
                    } else if (lashing) {
                        lashing = false
                        lashPhase = LashPhase.WINDUP
                        tentacle!!.setState(TentacleState.RETURNING)
                    } else {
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
                } else {
                    currentTipTarget.x += dx / dist * step
                    currentTipTarget.y += dy / dist * step
                }
                tentacle!!.setTarget(currentTipTarget)
            }

            TentacleState.PAUSING -> {
                if (holding) {
                    if (planted) floorContactTime += delta
                } else if (stuckInFloor) {
                    floorContactTime += delta
                    if (floorContactTime >= STICK_DURATION) {
                        stuckInFloor = false
                        pinned = false
                        endStab()
                    }
                } else if (pinned) {
                    pinTimer += delta
                    if (pinTimer >= PIN_DURATION) {
                        pinned = false
                        endStab()
                    }
                } else {
                    pauseTimer += delta
                    if (pauseTimer >= LUNGE_PAUSE_DURATION) {
                        pauseTimer = 0f
                        when (currentLungeType) {
                            LungeType.SIMPLE -> endStab()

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
                                } else tentacle!!.setState(TentacleState.RETURNING)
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
                                } else tentacle!!.setState(TentacleState.RETURNING)
                            }
                        }
                    }
                }
            }

            TentacleState.RETURNING -> {
                val dx = currentIdleTarget.x - currentTipTarget.x
                val dy = currentIdleTarget.y - currentTipTarget.y
                val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                val step = RETURN_SPEED * delta * ConstVals.PPM

                if (dist <= step) {
                    currentTipTarget.set(currentIdleTarget)
                    tentacle!!.setState(TentacleState.IDLE)
                } else {
                    currentTipTarget.x += dx / dist * step
                    currentTipTarget.y += dy / dist * step
                }
                tentacle!!.setTarget(currentTipTarget)
            }
        }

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

    /** The speed (tiles per second) of the tip in a lunge, a lash, a coil or a held move. */
    private fun lungingTipSpeed() = when {
        holding -> holdSpeed
        lashing -> when (lashPhase) {
            LashPhase.WINDUP -> LASH_WINDUP_SPEED
            LashPhase.SWEEP -> lashSpeed
            LashPhase.RISE -> RETURN_SPEED
        }

        coilingBack -> COIL_BACK_SPEED
        else -> lungeSpeed
    }

    /** Moves the body after the tip: the joints, the scissor and the debug lines follow the chain's points. */
    private fun updateChain(delta: Float) {
        val state = tentacle!!.getState()
        writhe.update(
            delta = delta,
            acting = state != TentacleState.IDLE,
            limp = !driftOn
        )
        chain.update(
            delta = delta,
            anchor = anchor,
            tip = currentTipTarget,
            writhe = writhe.level,
            minLinkLength = chainLinkFloor(),
            bowSide = chainBowSide(),
            droop = chainDroop()
        )
        updateTipPath(
            state = state,
            delta = delta
        )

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
     * The tip path line: from the tip through the rest of its current move and what follows it. A stab shows its target
     * and its lash, a lash its phases left, a held move the owner's plan or its target. A hanging claw shows the
     * owner's plan only while it is warned (a tell); a return, a planted foot and a hanging claw show none.
     */
    private fun updateTipPath(state: TentacleState, delta: Float) {
        tipPathLine.clear()
        tipPathLine.addPoint(currentTipTarget.x, currentTipTarget.y)
        when {
            holding && tipPlan == TipPlan.PATH -> addPlannedPath()
            holding -> if (state == TentacleState.LUNGING) tipPathLine.addPoint(lungeTarget.x, lungeTarget.y)
            state == TentacleState.LUNGING || state == TentacleState.PAUSING -> addOwnMovePath(state)
            state == TentacleState.IDLE && writhe.warned -> when (tipPlan) {
                TipPlan.STAB -> {
                    val stab = simpleStabTarget(
                        target = plannedStabTarget,
                        floorY = if (plannedStabHitsFloor) plannedStabFloorY else null,
                        out = stabScratch
                    )
                    tipPathLine.addPoint(stab.x, stab.y)
                    if (plannedStabLashes) addLashPath(
                        stabX = stab.x,
                        stabY = stab.y
                    )
                }

                TipPlan.PATH -> addPlannedPath()
                TipPlan.NONE -> Unit
            }

            else -> Unit
        }
        tipPathLine.update(delta)
    }

    private fun addPlannedPath() {
        for (i in 0 until plannedPath.size) tipPathLine.addPoint(plannedPath[i].x, plannedPath[i].y)
    }

    /** The rest of a stab or a lash that the claw runs on its own. */
    private fun addOwnMovePath(state: TentacleState) {
        if (lashing) {
            when (lashPhase) {
                LashPhase.WINDUP -> {
                    tipPathLine.addPoint(lungeTarget.x, lungeTarget.y)
                    tipPathLine.addPoint(lashEndX, lungeTarget.y)
                    addLashRise(
                        sweepEndX = lashEndX,
                        stabY = lungeTarget.y
                    )
                }

                LashPhase.SWEEP -> {
                    tipPathLine.addPoint(lungeTarget.x, lungeTarget.y)
                    addLashRise(
                        sweepEndX = lungeTarget.x,
                        stabY = lungeTarget.y
                    )
                }

                LashPhase.RISE -> tipPathLine.addPoint(lungeTarget.x, lungeTarget.y)
            }
            return
        }
        if (state == TentacleState.LUNGING) {
            if (coilingBack) tipPathLine.addPoint(coilBackTarget.x, coilBackTarget.y)
            tipPathLine.addPoint(lungeTarget.x, lungeTarget.y)
            if (lashPending) addLashPath(
                stabX = lungeTarget.x,
                stabY = lungeTarget.y
            )
        } else if (lashPending) addLashPath(
            stabX = currentTipTarget.x,
            stabY = currentTipTarget.y
        )
    }

    /** The lash that follows a stab ending at ([stabX], [stabY]), aimed by Mega Man's place now. */
    private fun addLashPath(stabX: Float, stabY: Float) {
        val direction = lashDirectionFrom(stabX)
        tipPathLine.addPoint(
            lashWindupX(
                stabX = stabX,
                direction = direction
            ),
            stabY
        )
        val sweepEndX = lashSweepEndX(
            stabX = stabX,
            direction = direction
        )
        tipPathLine.addPoint(sweepEndX, stabY)
        addLashRise(
            sweepEndX = sweepEndX,
            stabY = stabY
        )
    }

    private fun addLashRise(sweepEndX: Float, stabY: Float) {
        if (stabY >= anchor.y) return
        tipPathLine.addPoint(
            lashRiseX(
                tipX = sweepEndX,
                tipY = stabY
            ),
            anchor.y
        )
    }

    private fun chainLinkFloor() = if (lashing) LASH_MIN_LINK * ConstVals.PPM else 0f

    private fun chainBowSide() = if (currentTipTarget.y < anchor.y) -lashDirection else lashDirection

    private fun chainDroop() = if (lashing) LASH_DROOP else 1f

    private fun keepIdleTargetOut() {
        for (i in 0 until idleKeepOut.size) {
            val box = idleKeepOut[i]
            if (!box.contains(currentIdleTarget)) continue
            if (anchor.y >= box.getMaxY()) currentIdleTarget.y = box.getMaxY()
            else currentIdleTarget.x = if (anchor.x < box.getX() + box.getWidth() / 2f) box.getX() else box.getMaxX()
        }
    }

    private fun rollWanderGoal() {
        val angle = services.random.nextFloat(0f, MathUtils.PI2)
        val radius = services.random.nextFloat(0f, WANDER_RADIUS)
        wanderGoal.set(MathUtils.cos(angle) * radius, MathUtils.sin(angle) * radius)
    }

    override fun getType() = EntityType.SPECIAL
}
