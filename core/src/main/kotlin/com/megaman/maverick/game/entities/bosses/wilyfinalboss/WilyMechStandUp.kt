package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import kotlin.math.sqrt

/**
 * The timeline of the phase 2 to 3 transition, in seconds from its start: the capsule drifts to the dock, the mech
 * rises in 3 heaves (lying silhouette to standing in shadow), the capsule docks and its broken barrels blink in whole,
 * the veins grow out and plug in, the light levels step up to lit with a white screen flash, the fists smash the room
 * flat (the two arena platforms, the bumps of the floor and the wall steps) and return to rest, and the jaw plate
 * closes. Nothing in it hurts: the boss
 * and the fists keep every fixture off until [END]. The fists stay dormant in the lit mech, also for the smash, and
 * power on while the plate closes ([FIST_POWER_ON_TIME]).
 */
object WilyMechStandUp {

    const val DRIFT_DUR = 2f

    const val RISE_START = 0.5f
    const val HEAVES = 3
    const val HEAVE_DUR = 1f
    const val RISE_END = RISE_START + HEAVES * HEAVE_DUR

    /** The neck meets the capsule as the rise ends. */
    const val DOCK_TIME = RISE_END

    /**
     * The barrels of the capsule blink in as the neck meets the capsule (owner, 2026-12-23: "The barrels should always
     * become fixed at the beginning of a phase"): the capsule sits at the dock, still, from [DRIFT_DUR], and no heave
     * shakes the camera any more. The blink is the one of the fight ([WilyCapsuleBarrel.BLINK_IN_DURATION]). At its
     * end, [BARRELS_MENDED_TIME], every barrel is whole with full health, also one that was only damaged, and the
     * complete sound plays once. It ends at [LINK_END], before the light steps up and the smash draw the eye, and
     * [END] is 3.3 s later.
     */
    const val BARRELS_BLINK_TIME = DOCK_TIME
    const val BARRELS_MENDED_TIME = BARRELS_BLINK_TIME + WilyCapsuleBarrel.BLINK_IN_DURATION

    const val LINK_START = DOCK_TIME
    const val LINK_DUR = 1f
    const val LINK_END = LINK_START + LINK_DUR

    /** The frames of the link spark at a vein's port end, once, as the vein plugs in. */
    const val LINK_SPARK_REGION = "phase_3/mech/vein/link_spark"
    const val LINK_SPARK_CELL_SIZE = 16
    const val LINK_SPARK_FRAMES = 3
    const val LINK_SPARK_FRAME_DUR = 0.06f

    const val LEVEL_2_TIME = LINK_END
    const val LEVEL_3_TIME = LEVEL_2_TIME + 0.4f

    /** Light level 4 (lit), the spikes over the ceiling tiles, and the white screen flash. */
    const val LIT_TIME = LEVEL_3_TIME + 0.4f
    const val FLASH_HOLD = 0.06f
    const val FLASH_FADE = 0.2f

    /**
     * The smash, both fists in step: a fist rises over its platform, falls through it on down into the floor, where the
     * bump beside it breaks, hops over to the wall and comes down there, where the wall step breaks, and returns.
     */
    const val SMASH_START = LIT_TIME + 0.3f
    const val SMASH_RISE_DUR = 0.35f
    const val SMASH_FALL_DUR = 0.29f
    const val SMASH_STUCK_DUR = 0.15f
    const val SMASH_HOP_DUR = 0.22f
    const val SMASH_WALL_FALL_DUR = 0.2f
    const val SMASH_RETURN_DUR = 0.35f

    const val SMASH_FALL_START = SMASH_START + SMASH_RISE_DUR
    const val FLOOR_HIT_TIME = SMASH_FALL_START + SMASH_FALL_DUR
    const val FLOOR_LIFT_TIME = FLOOR_HIT_TIME + SMASH_STUCK_DUR
    const val SMASH_WALL_FALL_START = FLOOR_LIFT_TIME + SMASH_HOP_DUR
    const val WALL_STEP_HIT_TIME = SMASH_WALL_FALL_START + SMASH_WALL_FALL_DUR
    const val WALL_STEP_LIFT_TIME = WALL_STEP_HIT_TIME + SMASH_STUCK_DUR
    const val SMASH_END = WALL_STEP_LIFT_TIME + SMASH_RETURN_DUR

    /**
     * The places of the smash, as the center of the left fist in art px of the standing mech. The first blow covers the
     * platform (x 32 to 64) and the bump (x 64 to 96) by two thirds each; the second one is against the wall, over the
     * step (x 4 to 16).
     */
    const val SMASH_X = 64.5f
    const val SMASH_WALL_X = WilyMechFistMotion.SLAM_MIN_X
    const val SMASH_HOVER_Y = 44f
    const val SMASH_WALL_HOVER_Y = 118f
    const val SMASH_FLOOR_Y = 208f + WilyMechFistMotion.STUCK_DEPTH - WilyMechFistMotion.FIST_LONG / 2f

    /** The center of a down fist whose knuckles are at the platform's top (art y 112). */
    private const val SMASH_PLATFORM_Y = 112f - WilyMechFistMotion.FIST_LONG / 2f

    /** The falling fist goes through the platform here: the fall is accelerated from the hover on. */
    val PLATFORM_HIT_TIME = SMASH_FALL_START +
        SMASH_FALL_DUR * sqrt((SMASH_PLATFORM_Y - SMASH_HOVER_Y) / (SMASH_FLOOR_Y - SMASH_HOVER_Y))

    const val PLATE_CLOSE_TIME = SMASH_END

    const val END = PLATE_CLOSE_TIME + 0.5f

    /** The start of the fists' power-on beat ([WilyMechFistPowerOn]): it ends, and the fists are live, at [END]. */
    const val FIST_POWER_ON_TIME = END - WilyMechFistPowerOn.STAND_UP_DUR

    /** The capsule's way from where phase 2 ended to the dock, 0 to 1, eased in and out. */
    fun driftRatio(time: Float): Float {
        val t = (time / DRIFT_DUR).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** The start time of heave [index] (0 to [HEAVES] - 1): each one shakes the camera. */
    fun heaveStart(index: Int) = RISE_START + index * HEAVE_DUR

    /**
     * How far the mech is under its standing place, in whole art px: [WilyMechPose.LYING_OFFSET_Y] before the rise, then
     * up a third in each heave (fast, then slowing), 0 from [RISE_END].
     */
    fun dropY(time: Float): Int {
        if (time < RISE_START) return WilyMechPose.LYING_OFFSET_Y
        if (time >= RISE_END) return 0
        val heaves = (time - RISE_START) / HEAVE_DUR
        val heave = heaves.toInt()
        val p = heaves - heave
        val eased = 1f - (1f - p) * (1f - p)
        val lifted = (heave + eased) * WilyMechPose.LYING_OFFSET_Y / HEAVES
        return WilyMechPose.LYING_OFFSET_Y - MathUtils.round(lifted)
    }

    /** The frame of the `light` strips: lying silhouette, standing in shadow from the rise, rim, half, lit. */
    fun lightFrame(time: Float) = when {
        time < RISE_START -> WilyMechPose.LYING_SILHOUETTE_FRAME
        time < LEVEL_2_TIME -> 1
        time < LEVEL_3_TIME -> 2
        time < LIT_TIME -> 3
        else -> WilyMechPose.LIT_FRAME
    }

    /** The screen flash's alpha: 1 for [FLASH_HOLD] from [LIT_TIME], then a fade to 0 over [FLASH_FADE]; else 0. */
    fun flashAlpha(time: Float): Float {
        val t = time - LIT_TIME
        return when {
            t < 0f -> 0f
            t < FLASH_HOLD -> 1f
            t < FLASH_HOLD + FLASH_FADE -> 1f - (t - FLASH_HOLD) / FLASH_FADE
            else -> 0f
        }
    }

    /** The time when the vein joint of [step] (0 at the head) shows: the veins grow out over the link window. */
    fun jointLinkTime(step: Int, maxStep: Int) = LINK_START + step * LINK_DUR / (maxStep + 1)

    private const val REACTOR_GLOW_DUR = 0.85f

    fun reactorLit(glowTime: Float) = glowTime >= 0.3f && glowTime < 0.725f

    /** Time into the reactor glow once the veins have linked, or -1 outside the glow. */
    fun pulseTime(time: Float): Float {
        val t = time - LINK_END
        return if (t >= 0f && t < REACTOR_GLOW_DUR) t else -1f
    }

    /**
     * Puts in [out] the center (art px) of the left fist that smashes the room flat ([SMASH_START]), from and back to
     * rest at the height [restY]; the right fist mirrors it. It is knuckles down from the start of the rise to its last
     * lift, and returns in the side pose. Returns the pose to draw.
     */
    fun smashFist(time: Float, restY: Float, out: Vector2): WilyMechFistPose {
        val restX = WilyMechFistMotion.REST_X
        if (time < SMASH_START || time >= SMASH_END) {
            out.set(restX, restY)
            return WilyMechFistPose.SIDE
        }
        when {
            time < SMASH_FALL_START -> out.set(restX, restY).lerp(
                SMASH_X,
                SMASH_HOVER_Y,
                eased((time - SMASH_START) / SMASH_RISE_DUR)
            )

            time < FLOOR_HIT_TIME -> out.set(
                SMASH_X,
                fallY(
                    fromY = SMASH_HOVER_Y,
                    ratio = (time - SMASH_FALL_START) / SMASH_FALL_DUR
                )
            )

            time < FLOOR_LIFT_TIME -> out.set(SMASH_X, SMASH_FLOOR_Y)

            time < SMASH_WALL_FALL_START -> out.set(SMASH_X, SMASH_FLOOR_Y).lerp(
                SMASH_WALL_X,
                SMASH_WALL_HOVER_Y,
                eased((time - FLOOR_LIFT_TIME) / SMASH_HOP_DUR)
            )

            time < WALL_STEP_HIT_TIME -> out.set(
                SMASH_WALL_X,
                fallY(
                    fromY = SMASH_WALL_HOVER_Y,
                    ratio = (time - SMASH_WALL_FALL_START) / SMASH_WALL_FALL_DUR
                )
            )

            time < WALL_STEP_LIFT_TIME -> out.set(SMASH_WALL_X, SMASH_FLOOR_Y)

            else -> out.set(SMASH_WALL_X, SMASH_FLOOR_Y).lerp(
                restX,
                restY,
                eased((time - WALL_STEP_LIFT_TIME) / SMASH_RETURN_DUR)
            )
        }
        return if (time < WALL_STEP_LIFT_TIME) WilyMechFistPose.DOWN else WilyMechFistPose.SIDE
    }

    private fun Vector2.lerp(toX: Float, toY: Float, ratio: Float) = set(x + (toX - x) * ratio, y + (toY - y) * ratio)

    private fun eased(ratio: Float) = ratio * ratio * (3f - 2f * ratio)

    private fun fallY(fromY: Float, ratio: Float) = fromY + (SMASH_FLOOR_Y - fromY) * ratio * ratio

    /** True when the beat at [time] falls in the tick from [from] (excluded) to [to] (included). */
    fun beatIn(time: Float, from: Float, to: Float) = from < time && time <= to
}
