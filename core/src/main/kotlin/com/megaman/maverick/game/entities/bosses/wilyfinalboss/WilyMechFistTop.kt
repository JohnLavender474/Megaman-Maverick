package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The top of a phase 3 side fist that Mega Man stands on, and the warning look of the rest of the fist (owner,
 * 2026-12-23), in art px of the fist's cell ([WilyMechFistMotion]). No platform is drawn: the top [BAND] rows of the
 * fist keep their lit art and never hurt, and the rows under them show the `warn` frames while the fist hurts.
 * This top is the fist's block while it burns red or is stuck; a blue fist is a block on all sides
 * ([WilyMechFistBlock]) with its top at the same line.
 *
 * Mega Man's jump rises 56 art px. The top of a fist on the low lane is 59 over the floor, so the top catches him: at
 * or after the top of his jump, with his feet less than [BAND] under the top line and over its span, he is set on it.
 * A down fist has its rocket end up, so it has no such top.
 */
object WilyMechFistTop {

    /** The top art row of a side fist: the line that Mega Man stands on. */
    const val LINE_IN_CELL_Y = 2f

    /**
     * The rows from the line down that never hurt, and the reach of the catch. The fist's damager starts under them, so
     * the catch band and the damager never overlap.
     */
    const val BAND = 8f

    /** The flat part of the top, for the left fist; the right fist's cell is flipped ([spanLeft]). */
    private const val SPAN_LEFT_IN_CELL_X = 18f
    const val SPAN_WIDTH = 40f

    /**
     * The art px that the damager ends over the fist's bottom: on the low lane it ends at art y 190, 2 over a crouched
     * Mega Man on the floor, while the art's lowest row is flush with him.
     */
    const val DAMAGER_BOTTOM_TRIM = 3f

    /** The damager leaves a player alone whose feet are this little under the band: he is about to be caught. */
    const val GRAZE = 2f

    /** The warning pulse of a fist that hurts and does not attack: [REST_PULSE_DUR] plain, then as long warm. */
    const val REST_PULSE_DUR = 0.3f

    /** The pulse of a flying fist: the hot and the warm frame take turns. */
    const val FLIGHT_PULSE_DUR = 0.1f

    const val WARM_FRAME = 0
    const val HOT_FRAME = 1
    const val WARN_FRAMES = 2

    /** The span's left edge from the cell's left edge, for the fist of [side]. */
    fun spanLeft(side: WilyMechSide) = if (side == WilyMechSide.LEFT) SPAN_LEFT_IN_CELL_X
    else WilyMechFistMotion.SIDE_CELL_WIDTH - SPAN_LEFT_IN_CELL_X - SPAN_WIDTH

    /** A fist at rest hovers 1.5 art px ([WilyMechFistCurves.hover]); its top stays on up to this far over rest. */
    private const val REST_HEIGHT_SLACK = 2f

    /**
     * True when a side fist with its center at art y [centerY] keeps its top while it is not solid: never higher than
     * at rest. A rider there passes under the head's barrels (art y 105).
     */
    fun lowEnough(centerY: Float) = centerY >= WilyMechFistMotion.REST_Y - REST_HEIGHT_SLACK

    /**
     * The warn frame of a fist that has hurt for [hurtTime] seconds and does not attack, or -1 for the plain art: it
     * starts plain, so a fist that comes to rest does not change its picture in that frame.
     */
    fun restWarnFrame(hurtTime: Float) = if (hurtTime % (2f * REST_PULSE_DUR) >= REST_PULSE_DUR) WARM_FRAME else -1

    /** The warn frame of a flying fist at [clock] seconds. */
    fun flightWarnFrame(clock: Float) = if ((clock / FLIGHT_PULSE_DUR).toInt() % 2 == 0) HOT_FRAME else WARM_FRAME
}
