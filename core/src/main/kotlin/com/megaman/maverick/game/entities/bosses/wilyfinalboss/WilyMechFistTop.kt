package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The top of a stuck phase 3 side fist, that Mega Man stands on (owner, 2026-12-23), in art px of the fist's cell
 * ([WilyMechFistMotion]). No platform is drawn. A blue or red fist is a block on all sides ([WilyMechFistBlock]) with
 * its top at the same line and the same rocket end ([WilyMechFistHull]), so a rider keeps his place when it sticks. A
 * down fist has its rocket end up, so it has no such top.
 */
object WilyMechFistTop {

    /** The top art row of a side fist: the line that Mega Man stands on. */
    const val LINE_IN_CELL_Y = 2f

    /** The height of the one-way platform, from the line down. */
    const val PLATFORM_HEIGHT = 8f

    /** The low lane rose 5 art px for ducking. Preserve the same minimum jump height for a stuck fist. */
    const val CATCH_DEPTH = PLATFORM_HEIGHT + 5f

    /** The flat part of the top, for the left fist; the right fist's cell is flipped ([spanLeft]). */
    private const val SPAN_LEFT_IN_CELL_X = 19f
    const val SPAN_WIDTH = 39f

    /** The span's left edge from the cell's left edge, for the fist of [side]. */
    fun spanLeft(side: WilyMechSide) = if (side == WilyMechSide.LEFT) SPAN_LEFT_IN_CELL_X
    else WilyMechFistMotion.SIDE_CELL_WIDTH - SPAN_LEFT_IN_CELL_X - SPAN_WIDTH

    /** A fist at rest hovers 1.5 art px ([WilyMechFistCurves.hover]); its top stays on up to this far over rest. */
    private const val REST_HEIGHT_SLACK = 2f

    /**
     * True when a side fist with its center at art y [centerY] keeps its top while it is stuck: never higher than at
     * rest.
     */
    fun lowEnough(centerY: Float) = centerY >= WilyMechFistMotion.REST_Y - REST_HEIGHT_SLACK
}
