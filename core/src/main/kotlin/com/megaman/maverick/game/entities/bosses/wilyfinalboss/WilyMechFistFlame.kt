package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The damager of a phase 3 fist's rocket flame (owner, 2026-12-23: as the flame of `RocketPlatform`, it always hurts).
 * While the fist shows its blue glow or its red jet, boxes that cover the drawn flame hurt on touch, whatever the body
 * does. It is no block, no push and no target.
 *
 * The boxes are in art px from the top left of the fist's cell, for the left fist; the right fist's cell is flipped
 * ([WilyMechSide]). Each is traced from the frames: the white and the light blue of the glow (`fist/glow`,
 * `fist_down/glow`), which is one box on its bright core, and the white, the yellow and the red of the jet
 * (`fist/jet`, its steady frames), which are three boxes, because the jet tapers: the nozzle, the body and the thin
 * tongue (owner, 2026-12-23: "the red parts of the flame should also be damagers"). Left out are the loose sparks, the
 * single pixels of the tip beyond the tongue, the flicker of the glow and the 2 burst frames of the jet's ignition
 * (0.06 s, a nozzle that is as high as the block). A side fist's boxes stay behind its block, whose rocket face is at
 * x [SIDE_BLOCK_FACE_X], and inside the block's height with a margin of 2 art px, so that a player on its top or under
 * it is out of reach: only one who is behind the rocket end meets them. The glow curls around the rocket end to the
 * top and the underside, and that part is left out. A down fist's rocket end is up, and the boxes are over its top
 * face (the block's top is at y [DOWN_BLOCK_FACE_Y]): a player who lands there lands in the flame.
 */
object WilyMechFistFlame {

    /** The most boxes of one flame. */
    const val MAX_BOXES = 3

    /** The rocket face of a left side fist's block, and the top face of a down fist's block, in art px of the cell. */
    private const val SIDE_BLOCK_FACE_X = 4f
    private const val DOWN_BLOCK_FACE_Y = 4f

    /** A box in art px from the cell's top left, y down. */
    class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    /** The blue glow: calm frames, a spine of 5 art px behind the face (x -1 to 4). */
    private val SIDE_BLUE = Box(-1f, 4f, SIDE_BLOCK_FACE_X, 36f)

    /**
     * The red jet, from the nozzle on the rocket face to the tip 42 art px behind it, of which the boxes reach 38: the
     * nozzle (x -14 to 4: 18 x 31, its white-hot base is 31 art px high), the body (x -26 to -14: 12 x 16, as high as
     * the 16 rows of the red that trail on) and the tongue (x -38 to -26: 12 x 4, a streak of 1 or 2 rows). Each stays
     * under the block's height.
     */
    private val SIDE_RED = listOf(
        Box(-14f, 9f, SIDE_BLOCK_FACE_X, 40f),
        Box(-26f, 16f, -14f, 32f),
        Box(-38f, 22f, -26f, 26f)
    )

    private val SIDE_BLUE_LIST = listOf(SIDE_BLUE)
    private val SIDE_BLUE_RIGHT = SIDE_BLUE_LIST.map(::mirrored)
    private val SIDE_RED_RIGHT = SIDE_RED.map(::mirrored)

    private val DOWN_BLUE = listOf(Box(6f, -1f, 38f, DOWN_BLOCK_FACE_Y))

    /** The side boxes a quarter turn clockwise, as the down fist's jet is drawn. */
    private val DOWN_RED = SIDE_RED.map { box ->
        Box(
            WilyMechFistMotion.DOWN_CELL_WIDTH - box.bottom,
            box.left,
            WilyMechFistMotion.DOWN_CELL_WIDTH - box.top,
            box.right
        )
    }

    private fun mirrored(box: Box) = WilyMechFistMotion.SIDE_CELL_WIDTH.let { width ->
        Box(width - box.right, box.top, width - box.left, box.bottom)
    }

    /**
     * The boxes of a fist in [pose] with the red jet ([red]) or the blue glow, for the fist of [side]: at most
     * [MAX_BOXES].
     */
    fun boxes(pose: WilyMechFistPose, red: Boolean, side: WilyMechSide) = when {
        pose == WilyMechFistPose.DOWN -> if (red) DOWN_RED else DOWN_BLUE
        side == WilyMechSide.LEFT -> if (red) SIDE_RED else SIDE_BLUE_LIST
        else -> if (red) SIDE_RED_RIGHT else SIDE_BLUE_RIGHT
    }
}
