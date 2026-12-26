package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.assets.SoundAsset

/** An effect strip of the break-up: one row of square frames. [frameSize] is art px (1 art px = 2 game px). */
enum class WilyShipBreakupEffect(
    val key: String,
    val frames: Int,
    val frameSize: Int,
    val frameDur: Float,
    val loop: Boolean
) {
    BURST_UP("breakup/fx/burst_up", 8, 64, 0.05f, false),
    BURST_DIAG("breakup/fx/burst_diag", 8, 64, 0.05f, false),
    BLOWOUT("breakup/fx/blowout", 8, 96, 0.05f, false),
    FINAL_BLAST("breakup/fx/final_blast", 7, 160, 0.06f, false),
    SPARK("breakup/fx/spark", 4, 32, 0.05f, false),
    FLAME("breakup/fx/flame", 4, 16, 0.07f, true),
    SMOKE("breakup/fx/smoke", 5, 16, 0.05f, false)
}

/**
 * A burst out of the hull: [rotation] is the LibGDX sprite turn (counterclockwise degrees) of [effect], and
 * ([centerX], [centerY]) is the frame center in art px from the anchor, the point in the hull where the fire comes out.
 */
enum class WilyShipBurstDirection(
    val effect: WilyShipBreakupEffect,
    val rotation: Float,
    val centerX: Int,
    val centerY: Int
) {
    N(WilyShipBreakupEffect.BURST_UP, 0f, 0, 26),
    E(WilyShipBreakupEffect.BURST_UP, -90f, 26, 0),
    S(WilyShipBreakupEffect.BURST_UP, 180f, 0, -26),
    W(WilyShipBreakupEffect.BURST_UP, 90f, -26, 0),
    NE(WilyShipBreakupEffect.BURST_DIAG, 0f, 24, 24),
    SE(WilyShipBreakupEffect.BURST_DIAG, -90f, 24, -24),
    SW(WilyShipBreakupEffect.BURST_DIAG, 180f, -24, -24),
    NW(WilyShipBreakupEffect.BURST_DIAG, 90f, -24, 24)
}

/**
 * A part that flies off and tumbles: a ship piece, a wreck chunk or a junk scrap. Its strip has 2 frames of
 * [frameSize] art px (upright, turned 45 degrees). ([offsetX], [offsetY]) is art px from the frame center of the hull,
 * the velocity is tiles/s (y up), [stepTime] is the time of one 45 degree tumble step.
 */
class WilyShipPartDef(
    val key: String,
    val frameSize: Int,
    val offsetX: Int,
    val offsetY: Int,
    val velocityX: Float,
    val velocityY: Float,
    val stepTime: Float,
    val clockwise: Boolean,
    val smokeTrail: Boolean,
    val stage: Int
)

enum class WilyShipBreakupEventType {
    /** A burst in [WilyShipBreakupEvent.direction] at the anchor. */
    BURST,
    SPARK,
    BLOWOUT,
    FINAL_BLAST,

    /** A junk burst of [WilyShipBreakupEvent.count] scraps at the anchor. */
    JUNK_BURST,

    /** The ship shows [WilyShipBreakupEvent.stage] and drops the pieces of that stage. */
    STAGE,

    /** All wreck chunks fly off. */
    CHUNKS,
    LANDING,

    /** The wreck is gone. */
    FINAL_BREAK
}

/** One entry of a break-up timeline; ([x], [y]) is the anchor in art px from the hull frame center. */
class WilyShipBreakupEvent private constructor(
    val time: Float,
    val type: WilyShipBreakupEventType,
    val x: Int,
    val y: Int,
    val direction: WilyShipBurstDirection?,
    val count: Int,
    val stage: Int
) {

    companion object {
        fun burst(time: Float, direction: WilyShipBurstDirection, x: Int, y: Int) = WilyShipBreakupEvent(
            time = time,
            type = WilyShipBreakupEventType.BURST,
            x = x,
            y = y,
            direction = direction,
            count = 0,
            stage = 0
        )

        fun at(time: Float, type: WilyShipBreakupEventType, x: Int = 0, y: Int = 0) = WilyShipBreakupEvent(
            time = time,
            type = type,
            x = x,
            y = y,
            direction = null,
            count = 0,
            stage = 0
        )

        fun junk(time: Float, count: Int, x: Int, y: Int) = WilyShipBreakupEvent(
            time = time,
            type = WilyShipBreakupEventType.JUNK_BURST,
            x = x,
            y = y,
            direction = null,
            count = count,
            stage = 0
        )

        fun stage(time: Float, stage: Int) = WilyShipBreakupEvent(
            time = time,
            type = WilyShipBreakupEventType.STAGE,
            x = 0,
            y = 0,
            direction = null,
            count = 0,
            stage = stage
        )
    }
}

/** A flame that stays on the hull from [stage] on; ([x], [y]) is the flame bottom in art px from the frame center. */
class WilyShipFlameAnchor(val stage: Int, val x: Int, val y: Int)

/**
 * A hitbox of the breaking hull or of the whole ship ([WilyShipHitboxes]), in art px from the hull frame center: x from
 * [minX] to [maxX], y (up) from [minY] to [maxY]. Each box is a damager; a [hasShield] box is a shield too.
 */
class WilyShipBreakupBox(
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int,
    val hasShield: Boolean
)

/**
 * Plays a break-up timeline: [update] fires each event whose time has come, in table order. The listener is a field
 * of the caller, made once, so an update allocates nothing.
 */
class WilyShipBreakupTimeline(private val events: Array<WilyShipBreakupEvent>) {

    companion object {
        private const val TIME_EPSILON = 0.0001f
    }

    var time = 0f
        private set
    private var next = 0

    fun reset() {
        time = 0f
        next = 0
    }

    fun update(delta: Float, fire: (WilyShipBreakupEvent) -> Unit) {
        time += delta
        while (next < events.size && events[next].time <= time + TIME_EPSILON) {
            val event = events[next]
            next++
            fire(event)
        }
    }
}

/** Allows one burst sound per [MIN_GAP] seconds. */
class WilyShipBurstSoundGate {

    companion object {
        const val MIN_GAP = 0.12f
    }

    private var cooldown = 0f

    fun reset() {
        cooldown = 0f
    }

    fun update(delta: Float) {
        cooldown -= delta
    }

    /** The sound of [event], or null when it has none or a burst sound played less than [MIN_GAP] ago. */
    fun soundFor(event: WilyShipBreakupEvent): SoundAsset? = when (event.type) {
        WilyShipBreakupEventType.STAGE, WilyShipBreakupEventType.LANDING, WilyShipBreakupEventType.FINAL_BREAK ->
            SoundAsset.WILY_BOMB_BLAST_SOUND

        WilyShipBreakupEventType.BURST -> if (cooldown > 0f) null else {
            cooldown = MIN_GAP
            SoundAsset.EXPLOSION_2_SOUND
        }

        else -> null
    }
}

/**
 * The break-up of the phase 1 ship and its falling wreck (art and timeline of item `077j`, `breakup-art/handoff.md`).
 * All offsets are art px from the hull frame center, x right and y up; the ship is never flipped here.
 */
object WilyShipBreakup {

    const val GRAVITY = -30f
    const val SHAKE_STEP = 0.05f
    const val STAGE_FRAMES = 2
    const val STAGE_FRAME_DUR = 0.1f
    const val STAGE_FRAME_WIDTH = 256
    const val STAGE_FRAME_HEIGHT = 112
    const val LAST_STAGE = 4
    const val SMOKE_TRAIL_DELAY = 0.08f
    const val SMOKE_TRAIL_FRAME_DUR = 0.06f
    const val JUNK_STEP_TIME = 0.05f
    const val FLY_UP_SMOKE_DELAY = 0.06f
    const val FLY_UP_SMOKE_Y = -20
    const val LANDING_BURN_DUR = 1.25f
    const val CAPSULE_DELAY = 0.35f

    /** A flame frame is drawn with its bottom on the anchor: the frame center is this many art px above it. */
    const val FLAME_CENTER_ABOVE_ANCHOR = 8

    /** A piece leaves smoke when its frame is this size or larger. */
    private const val PIECE_SMOKE_MIN_FRAME = 27

    const val STAGE_REGION = "breakup/stage"
    const val WRECK_REGION = "breakup/wreck"

    /** The animation key of stage n (1 to [LAST_STAGE]) is entry n; entry 0 is unused (stage 0 is the hover pose). */
    val STAGE_KEYS = Array(LAST_STAGE + 1) { "$STAGE_REGION$SEPARATOR$it" }

    private const val SEPARATOR = "_"

    private val BREAKUP_SHAKE = intArrayOf(0, 1, 0, -1)
    private val LANDING_SHAKE = intArrayOf(2, -2, 1, -1)
    private const val LANDING_CALM_START = 0.2f
    private const val LANDING_RESHAKE_START = 0.8f

    val FLY_UP_SMOKE_XS = intArrayOf(-57, 64, -80, 10, 92)

    val PIECES = gdxArrayOf(
        piece("wing_left", 46, 2, -102, -8, -1f, 9f, 0.10f, false),
        piece("spike_right", 20, 2, 69, -4, 4f, 12f, 0.05f, true),
        piece("tail_fin", 22, 3, 0, 43, 2f, 14f, 0.08f, true),
        piece("tailplane_right", 14, 3, 19, 29, 4f, 11f, 0.06f, true),
        piece("thruster_right", 46, 3, 63, -31, 3.5f, 5f, 0.11f, true),
        piece("wing_tip_right", 34, 4, 109, -9, 0.5f, 10f, 0.08f, true),
        piece("pod_plate_left", 30, 4, -56, -5, -3f, 12f, 0.07f, false),
        piece("thruster_small_left", 24, 4, -38, -43, -2.5f, 4f, 0.09f, false),
        piece("spike_left", 20, 4, -58, 12, -3f, 14f, 0.05f, false)
    )

    /** Every second row (the 1st, the 3rd, ...) leaves smoke. */
    val CHUNKS = gdxArrayOf(
        chunk("wing_stub_left", 32, -74, -1, -8.2f, 9.9f, 0.06f, false, true),
        chunk("pod_top_left", 36, -55, 8, -6.5f, 13.1f, 0.08f, false, false),
        chunk("pod_front_left", 40, -71, -17, -8.0f, 11.6f, 0.10f, false, true),
        chunk("pod_side_left", 34, -43, -13, -5.4f, 9.1f, 0.06f, false, false),
        chunk("thruster_left", 42, -65, -32, -7.4f, 8.4f, 0.08f, false, true),
        chunk("tail_stub", 38, 1, 24, 1.6f, 13.4f, 0.10f, true, false),
        chunk("ring_left", 38, -28, 0, -4.0f, 12.0f, 0.06f, false, true),
        chunk("ring_top", 36, -13, 18, -2.7f, 16.6f, 0.08f, false, false),
        chunk("core", 44, -1, -5, -1.6f, 10.3f, 0.10f, false, true),
        chunk("ring_bottom", 40, -9, -30, -2.3f, 8.7f, 0.06f, false, false),
        chunk("belly_left", 38, -32, -31, -4.4f, 5.6f, 0.08f, false, true),
        chunk("belly_right", 34, 19, -32, 3.2f, 7.4f, 0.10f, true, false),
        chunk("ring_right", 44, 28, -6, 4.0f, 13.1f, 0.06f, true, true),
        chunk("pod_top_right", 42, 57, 1, 6.7f, 11.1f, 0.08f, true, false),
        chunk("pod_low_right", 40, 59, -24, 6.9f, 9.6f, 0.10f, true, true),
        chunk("thruster_small_right", 28, 38, -37, 5.0f, 4.7f, 0.06f, true, false),
        chunk("wing_stub_right", 44, 88, -16, 9.5f, 9.7f, 0.08f, true, true)
    )

    /** The junk scraps in the order a burst cycles through them; each strip has 2 frames of the given size. */
    val JUNK_KEYS = gdxArrayOf(
        "breakup/junk/plate_purple",
        "breakup/junk/plate_gray",
        "breakup/junk/plate_bone",
        "breakup/junk/wing_shard",
        "breakup/junk/gear",
        "breakup/junk/pipe",
        "breakup/junk/thrust_ring",
        "breakup/junk/spike",
        "breakup/junk/bolt",
        "breakup/junk/scrap",
        "breakup/junk/ember"
    )
    val JUNK_SIZES = intArrayOf(16, 16, 16, 16, 16, 16, 16, 16, 10, 8, 8)

    /** The 3 s break-up of the phase 1 ship, before it flies up; t is seconds from the defeat. */
    val BREAKUP_EVENTS = gdxArrayOf(
        burst(0.00f, WilyShipBurstDirection.NW, -52, 12),
        burst(0.14f, WilyShipBurstDirection.NE, 60, 14),
        burst(0.28f, WilyShipBurstDirection.N, 0, 33),
        stage(0.40f, 1),
        at(0.40f, WilyShipBreakupEventType.SPARK, 101, 1),
        burst(0.40f, WilyShipBurstDirection.SW, -38, -24),
        burst(0.54f, WilyShipBurstDirection.W, -94, -2),
        burst(0.66f, WilyShipBurstDirection.SE, 70, -14),
        burst(0.78f, WilyShipBurstDirection.W, -86, -4),
        stage(0.90f, 2),
        at(0.90f, WilyShipBreakupEventType.BLOWOUT, -84, -2),
        burst(0.90f, WilyShipBurstDirection.NE, 69, -7),
        junk(0.90f, 6, -84, -2),
        at(1.06f, WilyShipBreakupEventType.SPARK, -84, -4),
        burst(1.14f, WilyShipBurstDirection.E, 69, -7),
        burst(1.28f, WilyShipBurstDirection.S, 64, -22),
        burst(1.40f, WilyShipBurstDirection.N, 0, 34),
        stage(1.55f, 3),
        at(1.55f, WilyShipBreakupEventType.BLOWOUT, 64, -30),
        burst(1.55f, WilyShipBurstDirection.N, 0, 36),
        junk(1.55f, 6, 64, -30),
        at(1.70f, WilyShipBreakupEventType.SPARK, 60, -28),
        burst(1.78f, WilyShipBurstDirection.NE, 18, 30),
        burst(1.90f, WilyShipBurstDirection.E, 98, -2),
        burst(2.02f, WilyShipBurstDirection.NW, -58, -5),
        burst(2.14f, WilyShipBurstDirection.SW, -38, -38),
        stage(2.25f, 4),
        at(2.25f, WilyShipBreakupEventType.BLOWOUT, -56, -5),
        at(2.25f, WilyShipBreakupEventType.BLOWOUT, 98, -4),
        burst(2.25f, WilyShipBurstDirection.S, -38, -40),
        junk(2.25f, 5, -56, -5),
        junk(2.25f, 4, 98, -4),
        burst(2.42f, WilyShipBurstDirection.NE, 69, -7),
        burst(2.54f, WilyShipBurstDirection.SW, -56, -5),
        burst(2.66f, WilyShipBurstDirection.SE, 62, -26),
        burst(2.80f, WilyShipBurstDirection.N, 2, 30)
    )

    /** The landing of the wreck, its burn and its final break; t is seconds from the landing. */
    val LANDING_EVENTS = gdxArrayOf(
        at(0f, WilyShipBreakupEventType.LANDING, 0, 0),
        at(0f, WilyShipBreakupEventType.BLOWOUT, -54, -38),
        at(0f, WilyShipBreakupEventType.BLOWOUT, 54, -38),
        junk(0f, 7, 0, -32),
        burst(0.12f, WilyShipBurstDirection.NW, -57, -4),
        burst(0.26f, WilyShipBurstDirection.NE, 30, 12),
        burst(0.38f, WilyShipBurstDirection.N, -5, -12),
        burst(0.50f, WilyShipBurstDirection.SE, 72, -12),
        burst(0.60f, WilyShipBurstDirection.NW, -24, 14),
        burst(0.70f, WilyShipBurstDirection.E, 98, -8),
        burst(0.78f, WilyShipBurstDirection.SW, -23, -24),
        burst(0.86f, WilyShipBurstDirection.N, 4, 32),
        burst(0.93f, WilyShipBurstDirection.W, -80, -4),
        burst(1.00f, WilyShipBurstDirection.NE, 72, -12),
        burst(1.06f, WilyShipBurstDirection.N, -5, -12),
        burst(1.12f, WilyShipBurstDirection.NW, -57, -4),
        burst(1.17f, WilyShipBurstDirection.NE, 30, 12),
        at(LANDING_BURN_DUR, WilyShipBreakupEventType.FINAL_BLAST, 0, 8),
        at(LANDING_BURN_DUR, WilyShipBreakupEventType.BLOWOUT, -64, 6),
        at(LANDING_BURN_DUR, WilyShipBreakupEventType.BLOWOUT, 68, -2),
        at(LANDING_BURN_DUR, WilyShipBreakupEventType.CHUNKS, 0, 0),
        junk(LANDING_BURN_DUR, 11, 0, 8),
        junk(LANDING_BURN_DUR, 7, -48, 3),
        junk(LANDING_BURN_DUR, 7, 52, -2),
        at(LANDING_BURN_DUR, WilyShipBreakupEventType.FINAL_BREAK, 0, 0)
    )

    /** Flames on the ship, from their stage on, also in the fly-up. */
    val SHIP_FLAMES = gdxArrayOf(
        WilyShipFlameAnchor(2, -79, 0),
        WilyShipFlameAnchor(3, 4, 30),
        WilyShipFlameAnchor(3, 64, -20),
        WilyShipFlameAnchor(4, -57, 2),
        WilyShipFlameAnchor(4, 92, 4)
    )

    val WRECK_FLAMES = gdxArrayOf(
        WilyShipFlameAnchor(0, -57, 1),
        WilyShipFlameAnchor(0, -4, -10),
        WilyShipFlameAnchor(0, -25, 12),
        WilyShipFlameAnchor(0, 71, -14),
        WilyShipFlameAnchor(0, 30, 9),
        WilyShipFlameAnchor(0, 2, 33),
        WilyShipFlameAnchor(0, 90, -8)
    )

    /** The right pod has lost its thruster from this stage on, so its thruster flame is hidden. */
    const val RIGHT_THRUSTER_LOST_STAGE = 3

    private val BODY = WilyShipBreakupBox(-64, 64, -44, 20, hasShield = false)
    private val THRUSTER_LEFT = WilyShipBreakupBox(-80, -48, -40, 8, hasShield = true)
    private val THRUSTER_RIGHT = WilyShipBreakupBox(48, 80, -40, 8, hasShield = true)
    private val THRUSTER_RIGHT_TORN = WilyShipBreakupBox(48, 80, -31, 8, hasShield = true)
    private val WING_LEFT = WilyShipBreakupBox(-120, -72, -20, 4, hasShield = true)
    private val WING_RIGHT = WilyShipBreakupBox(72, 120, -20, 4, hasShield = true)
    private val WING_RIGHT_NO_TIP = WilyShipBreakupBox(72, 103, -20, 4, hasShield = true)

    /**
     * The hitboxes of stage n (0 to [LAST_STAGE]) are entry n: the hover boxes, each cut to the opaque art of the
     * stage frame (a box under a quarter covered is dropped).
     */
    val STAGE_BOXES = gdxArrayOf(
        gdxArrayOf(BODY, THRUSTER_LEFT, THRUSTER_RIGHT, WING_LEFT, WING_RIGHT),
        gdxArrayOf(BODY, THRUSTER_LEFT, THRUSTER_RIGHT, WING_LEFT, WING_RIGHT),
        gdxArrayOf(BODY, THRUSTER_LEFT, THRUSTER_RIGHT, WING_RIGHT),
        gdxArrayOf(BODY, THRUSTER_LEFT, THRUSTER_RIGHT_TORN, WING_RIGHT),
        gdxArrayOf(BODY, THRUSTER_LEFT, THRUSTER_RIGHT_TORN, WING_RIGHT_NO_TIP)
    )

    /** The hitboxes of the wreck, in art px from the wreck frame center: no left wing, only the right wing's stub. */
    val WRECK_BOXES = gdxArrayOf(
        WilyShipBreakupBox(-64, 64, -36, 28, hasShield = false),
        WilyShipBreakupBox(-80, -48, -32, 16, hasShield = true),
        WilyShipBreakupBox(48, 80, -32, 14, hasShield = true),
        WilyShipBreakupBox(80, 104, -26, -6, hasShield = true)
    )

    /** The most boxes of any stage or the wreck. */
    const val MAX_BOXES = 5

    private fun piece(
        key: String,
        size: Int,
        stage: Int,
        offsetX: Int,
        offsetY: Int,
        velocityX: Float,
        velocityY: Float,
        stepTime: Float,
        clockwise: Boolean
    ) = WilyShipPartDef(
        key = "breakup/pieces/$key",
        frameSize = size,
        offsetX = offsetX,
        offsetY = offsetY,
        velocityX = velocityX,
        velocityY = velocityY,
        stepTime = stepTime,
        clockwise = clockwise,
        smokeTrail = size >= PIECE_SMOKE_MIN_FRAME,
        stage = stage
    )

    private fun chunk(
        key: String,
        size: Int,
        offsetX: Int,
        offsetY: Int,
        velocityX: Float,
        velocityY: Float,
        stepTime: Float,
        clockwise: Boolean,
        smokeTrail: Boolean
    ) = WilyShipPartDef(
        key = "breakup/chunks/$key",
        frameSize = size,
        offsetX = offsetX,
        offsetY = offsetY,
        velocityX = velocityX,
        velocityY = velocityY,
        stepTime = stepTime,
        clockwise = clockwise,
        smokeTrail = smokeTrail,
        stage = 0
    )

    private fun burst(time: Float, direction: WilyShipBurstDirection, x: Int, y: Int) =
        WilyShipBreakupEvent.burst(
            time = time,
            direction = direction,
            x = x,
            y = y
        )

    private fun at(time: Float, type: WilyShipBreakupEventType, x: Int, y: Int) =
        WilyShipBreakupEvent.at(
            time = time,
            type = type,
            x = x,
            y = y
        )

    private fun junk(time: Float, count: Int, x: Int, y: Int) = WilyShipBreakupEvent.junk(
        time = time,
        count = count,
        x = x,
        y = y
    )

    private fun stage(time: Float, stage: Int) = WilyShipBreakupEvent.stage(
        time = time,
        stage = stage
    )

    /** The sprite shake of the break-up in art px (y), at [time] into it. */
    fun breakupShakeY(time: Float) = BREAKUP_SHAKE[(time / SHAKE_STEP).toInt() % BREAKUP_SHAKE.size]

    /** The sprite shake of the landed wreck in art px (y), at [time] after the landing. */
    fun landingShakeY(time: Float) = when {
        time < LANDING_CALM_START -> LANDING_SHAKE[(time / SHAKE_STEP).toInt().coerceAtMost(LANDING_SHAKE.size - 1)]
        time < LANDING_RESHAKE_START -> 0
        else -> breakupShakeY(time - LANDING_RESHAKE_START)
    }

    /** The angle in degrees (0 = right, 90 = up) of scrap [index] of a junk burst of [count]. */
    fun junkAngle(index: Int, count: Int) = 25f + 130f * (index + 0.5f) / count

    /** The speed in tiles/s of scrap [index] of a junk burst. */
    fun junkSpeed(index: Int) = 9f + (index * 5 % 9)

    /** The tumble step (0 to 7, clockwise) at [time] after the spawn; a counterclockwise part counts down. */
    fun tumbleStep(time: Float, stepTime: Float, clockwise: Boolean): Int {
        val steps = (time / stepTime).toInt() % 8
        return if (clockwise) steps else (8 - steps) % 8
    }

    /** The strip frame of tumble [step]: 0 upright, 1 turned 45 degrees. */
    fun tumbleFrame(step: Int) = step % 2

    /** The LibGDX sprite turn of tumble [step], in 90 degree steps. */
    fun tumbleRotation(step: Int) = -90f * (step / 2)

    /** The flame frame at [time] for flame [index]: each flame starts one frame later than the one before it. */
    fun flameFrame(time: Float, index: Int) =
        ((time / WilyShipBreakupEffect.FLAME.frameDur).toInt() + index) % WilyShipBreakupEffect.FLAME.frames

    /** The frame of a looping 2-frame hull strip (the stages and the wreck) at [time]. */
    fun hullFrame(time: Float) = (time / STAGE_FRAME_DUR).toInt() % STAGE_FRAMES
}
