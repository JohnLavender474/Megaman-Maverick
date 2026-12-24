package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The two looks of a live phase 3 fist (owner, 2026-12-23), their frames and their clocks. Blue is calm: the plain lit
 * art and a blue rocket flame that streams fast from the nozzle, as of a rocket that holds itself in the air; the hold
 * before a launch flashes white and flares the blue flame. Red is violent: from the rocket's ignition until the fist
 * sticks, its body strobes white-hot and red, an aura that changes shape each frame burns around it, and the jet takes
 * the place of the glow. Red starts with the white-hot frame and the jet's burst.
 *
 * The tempo rises with the danger: the calm flame steps every 3 frames of the game and is the shortest, the flare is
 * faster and longer, and the red jet is the fastest and the longest.
 *
 * Red covers the whole fist, and the aura burns on every side of it, over the top too: each side of a red fist hurts.
 */
object WilyMechFistGlowLook {

    /** The red body, cells of the fist: [WHITE_HOT_FRAME], [RED_FRAME], [HOT_FRAME]. */
    const val SIDE_BODY_REGION = "phase_3/mech/fist/red"
    const val DOWN_BODY_REGION = "phase_3/mech/fist_down/red"
    const val DIVE_BODY_REGION = "phase_3/mech/fist_dive/red"
    const val BODY_FRAMES = 3
    private const val WHITE_HOT_FRAME = 0
    private const val RED_FRAME = 1
    private const val HOT_FRAME = 2
    private val STROBE = intArrayOf(WHITE_HOT_FRAME, RED_FRAME, HOT_FRAME, RED_FRAME)

    /**
     * The aura, under the fist: the fist's cell with [AURA_MARGIN_LONG] more along its axis per end. That of a dive
     * fist has the fist's cell.
     */
    const val SIDE_AURA_REGION = "phase_3/mech/fist/aura"
    const val DOWN_AURA_REGION = "phase_3/mech/fist_down/aura"
    const val DIVE_AURA_REGION = "phase_3/mech/fist_dive/aura"
    const val AURA_FRAMES = 4
    const val AURA_MARGIN_LONG = 24
    const val AURA_MARGIN_SHORT = 16

    /**
     * The jet of a red fist, with the nozzle on its right edge: [JET_BURST_FRAMES] of the ignition, then a loop. That
     * of a dive fist is slanted, in the fist's cell.
     */
    const val JET_REGION = "phase_3/mech/fist/jet"
    const val DIVE_JET_REGION = "phase_3/mech/fist_dive/jet"
    const val JET_FRAMES = 6
    const val JET_CELL_SIZE = 48
    private const val JET_BURST_FRAMES = 2

    /** One step of the red look: 2 frames of the game. */
    private const val STROBE_FRAME_DUR = 0.03f

    /**
     * The blue glow, a flame that leaves the nozzle backward: [GLOW_FRAMES] calm frames, then as many of the flare of
     * a tell. Each set is one loop of a stream, so the frames show in their order.
     */
    const val GLOW_FRAMES = 6
    private const val CALM_GLOW_FRAME_DUR = 0.05f
    private const val FLARE_GLOW_FRAME_DUR = 0.04f

    /** The white flash of a hold: slow at first, then over twice as fast until the fist turns red. */
    private const val PLAIN_FRAME = 0
    private const val FLASH_FRAME = 1
    private const val BLINK_INTERVAL = 0.09f
    private const val FAST_BLINK_INTERVAL = 0.04f
    private const val FAST_BLINK_DUR = 0.24f

    /** The `tell` frame at [time] seconds of a hold, [timeToRed] before the fist turns red: the flash first. */
    fun holdBlinkFrame(time: Float, timeToRed: Float): Int {
        val flashes = if (timeToRed > FAST_BLINK_DUR) (time / BLINK_INTERVAL).toInt() % 2 == 0
        else (timeToRed / FAST_BLINK_INTERVAL).toInt() % 2 == 1
        return if (flashes) FLASH_FRAME else PLAIN_FRAME
    }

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
