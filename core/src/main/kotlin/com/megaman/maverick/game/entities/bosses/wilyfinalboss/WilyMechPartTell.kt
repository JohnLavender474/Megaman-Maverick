package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/** The parts of the phase 3 mech that attack, and so tell an attack. */
enum class WilyMechTellPart { LEFT_FIST, RIGHT_FIST, MOUTH }

/**
 * The time in which an attack part of the phase 3 mech warns, before its attack starts with a tell of its own. The mouth
 * waits, but for a cube card its printer warms up for [WilyMechCubePrinter.TELL_DUR] instead.
 *
 * A fist blinks between its plain and its bright frame, and only when its punch starts right after it (the double punch,
 * the second punch of a slam + punch): white on a fist always runs on into a launch. Every other fist card starts with no
 * tell here, and the first sign is the draw-back of a fist.
 */
object WilyMechPartTell {

    /** An even number of [BLINK_INTERVAL]s, so that the bright frame of the fist's own tell does not run on from it. */
    const val DUR = 0.4f
    private const val BLINK_INTERVAL = 0.1f

    /** True while a fist shows its bright frame, [time] seconds into its tell: the bright one first. */
    fun blinks(time: Float) = (time / BLINK_INTERVAL).toInt() % 2 == 0
}
