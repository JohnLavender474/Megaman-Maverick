package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The two looks of a live phase 3 fist (owner, 2026-12-23), their frames and their clocks. Blue is calm: the plain lit
 * art and a slow blue rocket glow; a tell flashes white and flares the blue glow. Red is violent: from the rocket's
 * ignition until the fist sticks, its body strobes white-hot and red, an aura that changes shape each frame burns
 * around it, and the jet takes the place of the glow. Red starts with the white-hot frame and the jet's burst.
 *
 * The top band of a side fist ([WilyMechFistTop.BAND]) keeps its lit art in the red frames, and the side aura has
 * nothing over it: the top stays a calm place to stand.
 */
object WilyMechFistGlowLook {

    /** The red body, cells of the fist: [WHITE_HOT_FRAME], [RED_FRAME], [HOT_FRAME]. */
    const val SIDE_BODY_REGION = "phase_3/mech/fist/red"
    const val DOWN_BODY_REGION = "phase_3/mech/fist_down/red"
    const val BODY_FRAMES = 3
    private const val WHITE_HOT_FRAME = 0
    private const val RED_FRAME = 1
    private const val HOT_FRAME = 2
    private val STROBE = intArrayOf(WHITE_HOT_FRAME, RED_FRAME, HOT_FRAME, RED_FRAME)

    /** The aura, under the fist: the fist's cell with [AURA_MARGIN_LONG] more along its axis per end. */
    const val SIDE_AURA_REGION = "phase_3/mech/fist/aura"
    const val DOWN_AURA_REGION = "phase_3/mech/fist_down/aura"
    const val AURA_FRAMES = 4
    const val AURA_MARGIN_LONG = 24
    const val AURA_MARGIN_SHORT = 16

    /** The jet of a red fist, with the nozzle on its right edge: [JET_BURST_FRAMES] of the ignition, then a loop. */
    const val JET_REGION = "phase_3/mech/fist/jet"
    const val JET_FRAMES = 6
    const val JET_CELL_SIZE = 48
    private const val JET_BURST_FRAMES = 2

    /** One step of the red look: 2 frames of the game. */
    private const val STROBE_FRAME_DUR = 0.03f

    /** The blue glow: [GLOW_FRAMES] calm frames, then as many of the flare of a tell. */
    const val GLOW_FRAMES = 4
    private const val CALM_GLOW_FRAME_DUR = 0.2f
    private const val FLARE_GLOW_FRAME_DUR = 0.04f

    /** The frame of the red body of a fist that has been red for [redTime] seconds: white-hot first. */
    fun bodyFrame(redTime: Float) = STROBE[step(redTime) % STROBE.size]

    fun auraFrame(redTime: Float) = step(redTime) % AURA_FRAMES

    fun jetFrame(redTime: Float): Int {
        val step = step(redTime)
        return if (step < JET_BURST_FRAMES) step else JET_BURST_FRAMES + step % (JET_FRAMES - JET_BURST_FRAMES)
    }

    /** The frame of the glow strip at [clock] seconds; it [flares] in a tell. */
    fun glowFrame(clock: Float, flares: Boolean) =
        if (flares) GLOW_FRAMES + (clock / FLARE_GLOW_FRAME_DUR).toInt() % GLOW_FRAMES
        else (clock / CALM_GLOW_FRAME_DUR).toInt() % GLOW_FRAMES

    private fun step(redTime: Float) = (redTime / STROBE_FRAME_DUR).toInt()
}
