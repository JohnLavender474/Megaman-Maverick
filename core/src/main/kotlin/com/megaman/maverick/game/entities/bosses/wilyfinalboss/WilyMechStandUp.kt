package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2

/**
 * The timeline of the phase 2 to 3 transition, in seconds from its start: the capsule drifts to the dock, the mech
 * rises in 3 heaves (lying silhouette to standing in shadow), the capsule docks, the veins grow out and plug in, the
 * light levels step up to lit with a white screen flash, the fists smash the two arena platforms, and the jaw plate
 * closes while the fists' top plates slide out and lock. Nothing in it hurts: the boss and the fists keep every fixture
 * off until [END].
 */
object WilyMechStandUp {

    const val DRIFT_DUR = 2f

    const val RISE_START = 0.5f
    const val HEAVES = 3
    const val HEAVE_DUR = 1f
    const val RISE_END = RISE_START + HEAVES * HEAVE_DUR

    /** The neck meets the capsule as the rise ends. */
    const val DOCK_TIME = RISE_END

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

    const val SMASH_START = LIT_TIME + 0.3f
    const val SMASH_RISE_DUR = 0.35f
    const val SMASH_DROP_DUR = 0.15f
    const val SMASH_RETURN_DUR = 0.5f
    const val SMASH_HIT_TIME = SMASH_START + SMASH_RISE_DUR + SMASH_DROP_DUR
    const val SMASH_END = SMASH_HIT_TIME + SMASH_RETURN_DUR

    /** The down fist hovers this many art px over its platform before it drops. */
    const val SMASH_HOVER = 40f

    const val PLATE_CLOSE_TIME = SMASH_END

    /** The fists' top plates slide out once the fists are back at rest; from the lock on they carry a rider. */
    const val FIST_PLATE_START = SMASH_END
    const val FIST_PLATE_DUR = 0.25f
    const val FIST_PLATE_LOCK_TIME = FIST_PLATE_START + FIST_PLATE_DUR

    const val END = PLATE_CLOSE_TIME + 0.6f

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

    /** The time into the vein pulse that runs out once the veins are linked, or -1 outside of it. */
    fun pulseTime(time: Float): Float {
        val t = time - LINK_END
        return if (t >= 0f && t < WilyMechVeins.PULSE_DUR) t else -1f
    }

    /**
     * Puts in [out] the center (art px) of a fist that smashes the platform under the art point ([hitX], [hitY]): the
     * down fist's center at the hit. From rest at ([restX], [restY]) it turns knuckles down and rises to hover over the
     * hit point, drops onto it at [SMASH_HIT_TIME], and returns in the side pose. Returns the pose to draw.
     */
    fun smashFist(time: Float, restX: Float, restY: Float, hitX: Float, hitY: Float, out: Vector2): WilyMechFistPose {
        val hoverY = hitY - SMASH_HOVER
        val t = time - SMASH_START
        return when {
            t < 0f || time >= SMASH_END -> {
                out.set(restX, restY)
                WilyMechFistPose.SIDE
            }

            t < SMASH_RISE_DUR -> {
                val p = t / SMASH_RISE_DUR
                val eased = p * p * (3f - 2f * p)
                out.set(restX + (hitX - restX) * eased, restY + (hoverY - restY) * eased)
                WilyMechFistPose.DOWN
            }

            time < SMASH_HIT_TIME -> {
                val p = (t - SMASH_RISE_DUR) / SMASH_DROP_DUR
                out.set(hitX, hoverY + (hitY - hoverY) * p * p)
                WilyMechFistPose.DOWN
            }

            else -> {
                val p = (time - SMASH_HIT_TIME) / SMASH_RETURN_DUR
                val eased = p * p * (3f - 2f * p)
                out.set(hitX + (restX - hitX) * eased, hitY + (restY - hitY) * eased)
                WilyMechFistPose.SIDE
            }
        }
    }

    /** How far the fists' top plates have slid out: 0 until [FIST_PLATE_START], 1 from [FIST_PLATE_LOCK_TIME]. */
    fun fistPlateRatio(time: Float) =
        if (time >= FIST_PLATE_LOCK_TIME) 1f else ((time - FIST_PLATE_START) / FIST_PLATE_DUR).coerceIn(0f, 1f)

    /** True when the beat at [time] falls in the tick from [from] (excluded) to [to] (included). */
    fun beatIn(time: Float, from: Float, to: Float) = from < time && time <= to
}
