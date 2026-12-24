package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The look of a phase 3 fist that is harmless because it has no power, and the beat in which it powers on (owner,
 * 2026-12-23: nothing told the player that the fists of the stand-up do not hurt). The rule: a fist in the dark navy
 * and rust of the mech's background body (`fist/off`, `fist_down/off`, the `fist_piece` art) hurts nobody and
 * has no top; the bright orange and white fist with a steady glow does both. The dormant fists of the stand-up bounce
 * shots, as metal does; a replacement does so only once it is live.
 *
 * The beat is the same in the stand-up and for a replacement, in seconds from its start: the rocket coughs (the short
 * flame frames, a rattle) while a white band sweeps from the rocket to the knuckles and leaves the lit art behind it
 * ([SWEEP_DUR]); then the glow sputters until the beat ends, where the fist is live with a steady glow. The fist is
 * harmless for the whole beat.
 */
object WilyMechFistPowerOn {

    /** `fist/off`, cells of the side fist: [HALF_FRAME], [DORMANT_FRAME], then the [SWEEP_FRAMES] of the sweep. */
    const val SIDE_REGION = "phase_3/mech/fist/off"
    const val DOWN_REGION = "phase_3/mech/fist_down/off"
    const val FRAMES = 5

    /** The dormant fist in the mech's half light (light level 3 of the stand-up). */
    const val HALF_FRAME = 0
    const val DORMANT_FRAME = 1
    private const val FIRST_SWEEP_FRAME = 2
    private const val SWEEP_FRAMES = 3
    private const val SWEEP_FRAME_DUR = 0.06f
    const val SWEEP_DUR = SWEEP_FRAMES * SWEEP_FRAME_DUR

    /** The length of the beat at the end of the stand-up, once the fists are back at rest. */
    const val STAND_UP_DUR = 0.5f

    /** A live fist whose rocket was cut on its way sputters this long where it arrives, before its flame hurts. */
    const val RELIGHT_DUR = 0.3f

    private const val SPUTTER_INTERVAL = 0.04f
    private const val RATTLE_INTERVAL = 0.05f

    /** The frame of `fist/off` at [time] of the beat (negative before it), or -1 once the lit art shows. */
    fun frame(time: Float) = when {
        time < 0f -> DORMANT_FRAME
        time < SWEEP_DUR -> FIRST_SWEEP_FRAME + (time / SWEEP_FRAME_DUR).toInt().coerceAtMost(SWEEP_FRAMES - 1)
        else -> -1
    }

    /** True while the rocket coughs: the short flame frames show. */
    fun coughs(time: Float) = time >= 0f && time < SWEEP_DUR

    /** The art px that the cough shakes the fist across its axis: 0 or 1. */
    fun rattle(time: Float) = if (coughs(time) && (time / RATTLE_INTERVAL).toInt() % 2 == 0) 1f else 0f

    /** The glow sputters from the end of the sweep; it burns steadily, and the fist hurts, only after the beat. */
    fun glowSputters(time: Float) = time >= SWEEP_DUR && sputters(time)

    /** True while a glow that goes on and off is on, at [time] of its clock. */
    fun sputters(time: Float) = (time / SPUTTER_INTERVAL).toInt() % 2 == 0
}
