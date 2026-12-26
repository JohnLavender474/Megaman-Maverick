package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.min

/**
 * The tell of a pellet volley: a mouth glow, and in phase 1 the jaw, before the shot. A warm-up time is the time since
 * the start of the tell, or [NONE]. The orange barrel flame has its own loop in [WilyMechMouthOrbs].
 *
 * Two tells share the strip of [GLOW_FRAMES] frames of [GLOW_FRAME_DUR]:
 * - The green electric charge of phase 3 plays it once, [LEAD] before the shot.
 * - The ship of phase 1 (`ship` in the names) starts [SHIP_LEAD] before the shot (owner, 2026-12-26: 0.4 s was "still
 *   not enough time before the volley"). Its glow swells in pulses ([SHIP_GLOW_STEPS]), so that no frame stands still.
 *   The jaw is open at the shot and has closed [SHIP_JAW_DUR] after the start.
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

    const val SHIP_LEAD = 0.6f
    const val SHIP_JAW_DUR = 0.8f

    /** The strip frame of each [GLOW_FRAME_DUR]; [SHOT_FRAME] is at [SHIP_LEAD]. */
    private val SHIP_GLOW_STEPS = intArrayOf(0, 1, 2, 3, 2, 3, 4, 5, 4, 5, 6, 7, SHOT_FRAME, 9)

    /** Absorbs the float error of a time that is a whole number of frames, so that [LEAD] reads as [SHOT_FRAME]. */
    private const val FRAME_EPSILON = 1e-4f

    /** The warm-up time of a phase 3 volley that fires in [timeToShot] s; [NONE] while it is further than [LEAD]. */
    fun beforeShot(timeToShot: Float) = if (timeToShot > LEAD) NONE else LEAD - timeToShot

    /** The phase 3 warm-up time [timeSinceShot] s after the shot; [NONE] from [JAW_DUR] on. */
    fun afterShot(timeSinceShot: Float): Float {
        val time = LEAD + timeSinceShot
        return if (time >= JAW_DUR) NONE else time
    }

    fun glowShown(time: Float) = time >= 0f && time < GLOW_FRAMES * GLOW_FRAME_DUR

    fun glowFrame(time: Float) = min(stepAt(time), GLOW_FRAMES - 1)

    fun beforeShipShot(timeToShot: Float) = if (timeToShot > SHIP_LEAD) NONE else SHIP_LEAD - timeToShot

    /** [NONE] once the jaw has closed. */
    fun afterShipShot(timeSinceShot: Float): Float {
        val time = SHIP_LEAD + timeSinceShot
        return if (time >= SHIP_JAW_DUR) NONE else time
    }

    fun shipGlowShown(time: Float) = time >= 0f && time < SHIP_GLOW_STEPS.size * GLOW_FRAME_DUR

    fun shipGlowFrame(time: Float) = SHIP_GLOW_STEPS[min(stepAt(time), SHIP_GLOW_STEPS.size - 1)]

    fun shipJawShown(time: Float) = time >= 0f && time < SHIP_JAW_DUR

    private fun stepAt(time: Float) = ((time + FRAME_EPSILON) / GLOW_FRAME_DUR).toInt()
}
