package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The damager of a phase 3 fist's rocket flame (owner, 2026-12-23: as the flame of `RocketPlatform`, it always hurts).
 * While the fist shows its blue glow or its red jet, a box that covers the bright core of the drawn flame hurts on
 * touch, whatever the body does. It is no block, no push and no target.
 *
 * The boxes are in art px from the top left of the fist's cell, for the left fist; the right fist's cell is flipped
 * ([WilyMechSide]). Each is traced from the frames: the white and the light blue of the glow (`fist/glow`,
 * `fist_down/glow`), the white and the yellow of the jet (`fist/jet`, its steady frames), without the outer band and
 * the flicker of the burst frames. A side fist's box stays behind its block, whose rocket face is at x
 * [SIDE_BLOCK_FACE_X], and inside the block's height with a margin of 2 art px, so that a player on its top or under
 * it is out of reach: only one who is behind the rocket end meets it. The glow curls around the rocket end to the top
 * and the underside, and that part is left out. A down fist's rocket end is up, and the box is over its top face (the
 * block's top is at y [DOWN_BLOCK_FACE_Y]): a player who lands there lands in the flame.
 */
object WilyMechFistFlame {

    /** The rocket face of a left side fist's block, and the top face of a down fist's block, in art px of the cell. */
    private const val SIDE_BLOCK_FACE_X = 4f
    private const val DOWN_BLOCK_FACE_Y = 4f

    /** A box in art px from the cell's top left, y down. */
    class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    /** The blue glow: calm frames, a spine of 5 art px behind the face (x -1 to 4). */
    private val SIDE_BLUE = Box(-1f, 4f, SIDE_BLOCK_FACE_X, 36f)
    private val DOWN_BLUE = Box(6f, -1f, 38f, DOWN_BLOCK_FACE_Y)

    /**
     * The red jet: 14 art px behind the face (x -10 to 4), the width of the white-hot base at the nozzle (16 art px).
     * The down box is the side box a quarter turn clockwise, as the jet is drawn.
     */
    private val SIDE_RED = Box(-10f, 16f, SIDE_BLOCK_FACE_X, 33f)
    private val DOWN_RED = Box(
        WilyMechFistMotion.DOWN_CELL_WIDTH - SIDE_RED.bottom,
        SIDE_RED.left,
        WilyMechFistMotion.DOWN_CELL_WIDTH - SIDE_RED.top,
        SIDE_RED.right
    )

    private val SIDE_BLUE_RIGHT = mirrored(SIDE_BLUE)
    private val SIDE_RED_RIGHT = mirrored(SIDE_RED)

    private fun mirrored(box: Box) = WilyMechFistMotion.SIDE_CELL_WIDTH.let { width ->
        Box(width - box.right, box.top, width - box.left, box.bottom)
    }

    /** The box of a fist in [pose] with the red jet ([red]) or the blue glow, for the fist of [side]. */
    fun box(pose: WilyMechFistPose, red: Boolean, side: WilyMechSide) = when {
        pose == WilyMechFistPose.DOWN -> if (red) DOWN_RED else DOWN_BLUE
        side == WilyMechSide.LEFT -> if (red) SIDE_RED else SIDE_BLUE
        else -> if (red) SIDE_RED_RIGHT else SIDE_BLUE_RIGHT
    }
}
