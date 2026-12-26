package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import kotlin.math.sqrt

/**
 * The timeline of the phase 2 to 3 transition, in seconds from its start: the capsule drifts to the dock, and on the way
 * the mech's jaw plate comes up and shuts over Dr. Wily ([PLATE_SHUT_TIME]), where it stays; the mech
 * rises in 3 heaves (lying silhouette to standing in shadow), the capsule docks and its broken barrels blink in whole,
 * the light levels step up to lit with the reactor's glow and a white screen flash, the fists smash the room flat (the
 * two arena platforms, the bumps of the floor and the wall steps) and return to rest. The capsule and its barrels hurt
 * on contact and bounce every shot all the time (owner, 2026-12-24); no shot costs Dr. Wily health, and the barrels
 * take hits and break as in the fight. The fists hurt nobody until [END]: they stay dormant in the lit mech, also for
 * the smash, and power on last ([FIST_POWER_ON_TIME]). They bounce shots from [RISE_START], where they show.
 */
object WilyMechStandUp {

    /**
     * The capsule hurts while it drifts, so its way is one that Mega Man can keep clear of: first to the middle of the
     * room ([driftXRatio]), then up or down to the dock ([driftYRatio]). So a capsule that starts low comes out from
     * under a platform before it rises, and never sweeps who stands on one. Both parts start slowly, and from the
     * side walls the way to the middle stays slower than his run (6 tiles/s).
     */
    const val DRIFT_X_DUR = 1.2f
    const val DRIFT_Y_START = 0.7f
    const val DRIFT_DUR = 2f

    const val RISE_START = 0.5f

    /** The jaw plate leaves the rising mech and flies up to the capsule, which still drifts; from its shut it rides on it. */
    const val PLATE_UP_START = RISE_START
    const val PLATE_SHUT_TIME = PLATE_UP_START + 0.8f

    const val HEAVES = 3
    const val HEAVE_DUR = 1f
    const val RISE_END = RISE_START + HEAVES * HEAVE_DUR

    /** The neck meets the capsule as the rise ends. */
    const val DOCK_TIME = RISE_END

    /**
     * The barrels of the capsule blink in as the neck meets the capsule (owner, 2026-12-23: "The barrels should always
     * become fixed at the beginning of a phase"): the capsule sits at the dock, still, from [DRIFT_DUR], and no heave
     * shakes the camera any more. The blink is the one of the fight ([WilyCapsuleBarrel.BLINK_IN_DURATION]). At its
     * end, [BARRELS_MENDED_TIME], the damage of phase 2 is gone, also from a barrel that was only damaged, and the
     * complete sound plays once; the hits of the stand-up stay. The mech stands still in its shadow meanwhile; the
     * light steps up and the smash draw the eye only after it, and [END] is 3.3 s later.
     */
    const val BARRELS_BLINK_TIME = DOCK_TIME
    const val BARRELS_MENDED_TIME = BARRELS_BLINK_TIME + WilyCapsuleBarrel.BLINK_IN_DURATION

    const val LEVEL_2_TIME = BARRELS_MENDED_TIME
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
    const val SMASH_FLOOR_Y = WilyMechFistMotion.FLOOR_Y + WilyMechFistMotion.STUCK_DEPTH -
        WilyMechFistMotion.FIST_LONG / 2f

    /** The center of a down fist whose knuckles are at the platform's top (art y 112). */
    private const val SMASH_PLATFORM_Y = 112f - WilyMechFistMotion.FIST_LONG / 2f

    /** The falling fist goes through the platform here: the fall is accelerated from the hover on. */
    val PLATFORM_HIT_TIME = SMASH_FALL_START +
        SMASH_FALL_DUR * sqrt((SMASH_PLATFORM_Y - SMASH_HOVER_Y) / (SMASH_FLOOR_Y - SMASH_HOVER_Y))

    const val END = SMASH_END + 0.5f

    /** The start of the fists' power-on beat ([WilyMechFistPowerOn]): it ends, and the fists are live, at [END]. */
    const val FIST_POWER_ON_TIME = END - WilyMechFistPowerOn.STAND_UP_DUR

    private const val REACTOR_GLOW_DUR = 0.85f

    /** The capsule's way across from where phase 2 ended to the dock, 0 to 1, eased in and out. */
    fun driftXRatio(time: Float) = Interpolation.smooth.apply((time / DRIFT_X_DUR).coerceIn(0f, 1f))

    /** The capsule's way up or down to the dock, as [driftXRatio]. */
    fun driftYRatio(time: Float) =
        Interpolation.smooth.apply(((time - DRIFT_Y_START) / (DRIFT_DUR - DRIFT_Y_START)).coerceIn(0f, 1f))

    /** The jaw plate's way from the mech, where it hangs open, to its shut place on the capsule, 0 to 1. */
    fun plateUpRatio(time: Float) =
        Interpolation.smooth.apply(((time - PLATE_UP_START) / (PLATE_SHUT_TIME - PLATE_UP_START)).coerceIn(0f, 1f))

    fun plateShut(time: Float) = time >= PLATE_SHUT_TIME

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

    fun reactorLit(glowTime: Float) = glowTime >= 0.3f && glowTime < 0.725f

    /** Time into the reactor glow, which starts as the light steps up, or -1 outside the glow. */
    fun reactorGlowTime(time: Float): Float {
        val t = time - LEVEL_2_TIME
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
                toX = SMASH_X,
                toY = SMASH_HOVER_Y,
                ratio = Interpolation.smooth.apply((time - SMASH_START) / SMASH_RISE_DUR)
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
                toX = SMASH_WALL_X,
                toY = SMASH_WALL_HOVER_Y,
                ratio = Interpolation.smooth.apply((time - FLOOR_LIFT_TIME) / SMASH_HOP_DUR)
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
                toX = restX,
                toY = restY,
                ratio = Interpolation.smooth.apply((time - WALL_STEP_LIFT_TIME) / SMASH_RETURN_DUR)
            )
        }
        return if (time < WALL_STEP_LIFT_TIME) WilyMechFistPose.DOWN else WilyMechFistPose.SIDE
    }

    private fun Vector2.lerp(toX: Float, toY: Float, ratio: Float) = set(x + (toX - x) * ratio, y + (toY - y) * ratio)

    private fun fallY(fromY: Float, ratio: Float) = fromY + (SMASH_FLOOR_Y - fromY) * ratio * ratio

    /** True when the beat at [time] falls in the tick from [from] (excluded) to [to] (included). */
    fun beatIn(time: Float, from: Float, to: Float) = from < time && time <= to
}
