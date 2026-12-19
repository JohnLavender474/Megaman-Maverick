package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.min

/**
 * The tell of a phase 1 pellet volley. The mouth glow and the jaw start together [LEAD] before the shot. The glow has
 * [GLOW_FRAMES] frames of [GLOW_FRAME_DUR] and does not loop; the shot fires as frame [SHOT_FRAME] starts. The jaw is
 * open at the shot and has closed [JAW_DUR] after the start. A warm-up time is the time since that start, or [NONE].
 */
object WilyVolleyWarmUp {

    const val LEAD = 0.4f
    const val GLOW_FRAMES = 10
    const val GLOW_FRAME_DUR = 0.05f
    const val SHOT_FRAME = 8
    const val JAW_DUR = 0.6f
    const val NONE = -1f
    const val GLOW_FRAME_WIDTH = 64
    const val GLOW_FRAME_HEIGHT = 48

    /** Absorbs the float error of a time that is a whole number of frames, so that [LEAD] reads as [SHOT_FRAME]. */
    private const val FRAME_EPSILON = 1e-4f

    /** The warm-up time of a volley that fires in [timeToShot] s; [NONE] while the shot is further than [LEAD]. */
    fun beforeShot(timeToShot: Float) = if (timeToShot > LEAD) NONE else LEAD - timeToShot

    /** The warm-up time [timeSinceShot] s after the shot; [NONE] once the jaw has closed. */
    fun afterShot(timeSinceShot: Float): Float {
        val time = LEAD + timeSinceShot
        return if (time >= JAW_DUR) NONE else time
    }

    fun glowShown(time: Float) = time >= 0f && time < GLOW_FRAMES * GLOW_FRAME_DUR

    fun glowFrame(time: Float) = min(((time + FRAME_EPSILON) / GLOW_FRAME_DUR).toInt(), GLOW_FRAMES - 1)

    fun jawShown(time: Float) = time >= 0f && time < JAW_DUR
}
