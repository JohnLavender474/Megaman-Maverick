package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/** The surface that a left side fist sticks in, from its cell's left edge. */
private const val WALL_IN_CELL_X = WilyMechFistMotion.SIDE_CENTER_IN_CELL_X + WilyMechFistMotion.FIST_LONG / 2f -
    WilyMechFistMotion.STUCK_DEPTH

/** A box in art px from the top left of a phase 3 fist's cell, y down. */
class WilyMechFistBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {

    /** The same box in the flipped cell, [cellWidth] wide, of the right fist. */
    fun mirrored(cellWidth: Int = WilyMechFistMotion.SIDE_CELL_WIDTH) = WilyMechFistBox(
        left = cellWidth - right,
        top = top,
        right = cellWidth - left,
        bottom = bottom
    )

    /** The box with x and y exchanged: the drawn metal of the down fist is that of the left side fist, transposed. */
    fun transposed() = WilyMechFistBox(
        left = top,
        top = left,
        right = bottom,
        bottom = right
    )

    fun grown(reach: Float) = WilyMechFistBox(
        left = left - reach,
        top = top - reach,
        right = right + reach,
        bottom = bottom + reach
    )

    /** The part of a left side fist's box that is not in the wall that the fist sticks in. */
    fun outOfWall() = WilyMechFistBox(
        left = left,
        top = top,
        right = minOf(right, WALL_IN_CELL_X),
        bottom = bottom
    )
}

/**
 * The boxes of one part of a fist for its drawn cells: the left, the right and the down fist, and the left [dive] fist,
 * whose cell is flipped for the right one. A part that no dive fist has leaves [dive] out. The upright hand has its own
 * boxes ([WilyMechPalmPose]).
 */
class WilyMechFistBoxes(
    private val left: Array<WilyMechFistBox>,
    private val right: Array<WilyMechFistBox>,
    private val down: Array<WilyMechFistBox>,
    private val dive: Array<WilyMechFistBox>? = null
) {

    private val diveRight = dive?.mapBoxes { it.mirrored(WilyMechFistMotion.DIVE_CELL_SIZE) }

    fun of(pose: WilyMechFistPose, side: WilyMechSide): Array<WilyMechFistBox> = when {
        pose == WilyMechFistPose.DOWN -> down
        pose == WilyMechFistPose.DIVE ->
            checkNotNull(if (side == WilyMechSide.LEFT) dive else diveRight) { "These boxes have no dive pose" }

        side == WilyMechSide.LEFT -> left
        else -> right
    }
}

/**
 * The metal of a phase 3 fist, traced from the lit art (`fist/light`, `fist_down/tell`, `stuck_wall`,
 * `stuck_floor`, `fist_dive/tell`), and the fixtures that sit on it. From the rocket end: the nozzle, the cuff,
 * the wide body (the hand) and the thumb.
 *
 * The block is only the wide body, one box with a flat top: the nozzle and the cuff are drawn under the line of the
 * top, so a player there would stand on air, and a second block for them would be a step of 3 art px that stops his
 * feet and his head. They are not solid: behind the block he falls past them, through the rocket's flame
 * ([WilyMechFistFlame]). The blue and the red fist have the same block. A stuck fist has no flame, so its block goes on
 * to the end of the cuff ([STUCK_DOWN_BLOCK], [CUFF_REACH]).
 *
 * The metal of a dive fist is slanted, and a box is not: its block ([DIVE_BLOCK]) is a compromise, and 4 boxes cover
 * the corners of the metal that stick out of it.
 */
object WilyMechFistHull {

    private val HAND = WilyMechFistBox(18f, 2f, 60f, 40f)
    private val THUMB = WilyMechFistBox(28f, 40f, 57f, 45f)
    private val CUFF = WilyMechFistBox(10f, 5f, 18f, 37f)
    private val NOZZLE = WilyMechFistBox(4f, 11f, 10f, 31f)
    private val METAL = gdxArrayOf(HAND, THUMB, CUFF, NOZZLE)

    /**
     * The block of the left side fist, down to the thumb. It starts 1 art px inside the hand: a fist at its
     * launch place ([WilyMechFistMotion.LAUNCH_X]) then leaves 17 art px to its wall, and Mega Man (16) falls through
     * there and is not wedged. A resting fist leaves 29.
     */
    private val SIDE_BLOCK = WilyMechFistBox(
        left = HAND.left + 1f,
        top = HAND.top,
        right = HAND.right,
        bottom = THUMB.bottom
    )

    /** The block of the down fist: its top is the shoulder of the hand. The thumb is lower, so it is left out. */
    private val DOWN_BLOCK = HAND.transposed()

    /**
     * The block of a fist stuck in the floor: as [DOWN_BLOCK], but up to the top of the cuff, which is the flat top of
     * the picture once no flame burns on it. That is 40 art px over the floor, and a jump rises 56. Only the nozzle
     * sticks out of it, 6 art px.
     */
    val STUCK_DOWN_BLOCK = WilyMechFistBox(
        left = DOWN_BLOCK.left,
        top = CUFF.left,
        right = DOWN_BLOCK.right,
        bottom = DOWN_BLOCK.bottom
    )

    /** From the block of a side fist to the end of its cuff. Only the nozzle sticks out of the two then, 6 art px. */
    val CUFF_REACH = SIDE_BLOCK.left - CUFF.left

    private val SIDE_BLOCK_RIGHT = SIDE_BLOCK.mirrored()

    /**
     * The block of the left dive fist, about as large as that of a down fist. At most 6 art px of air are in its
     * corners, so that nobody stands on air. The corners of the metal stick out of it by 8 to 13 art px, and are not
     * solid: [DIVE_ROCKET_END], [DIVE_CUFF_CORNER], [DIVE_UPPER_KNUCKLE] and [DIVE_LOWER_KNUCKLE].
     */
    private val DIVE_BLOCK = WilyMechFistBox(39f, 38f, 76f, 74f)
    private val DIVE_ROCKET_END = WilyMechFistBox(41f, 30f, 61f, 38f)
    private val DIVE_CUFF_CORNER = WilyMechFistBox(33f, 37f, 39f, 56f)
    private val DIVE_UPPER_KNUCKLE = WilyMechFistBox(76f, 51f, 87f, 64f)
    private val DIVE_LOWER_KNUCKLE = WilyMechFistBox(51f, 74f, 68f, 84f)
    private val DIVE_BLOCK_RIGHT = DIVE_BLOCK.mirrored(WilyMechFistMotion.DIVE_CELL_SIZE)

    /**
     * How far the red damager reaches past each face of the block, in art px. The block keeps a player's body outside,
     * so a damager of the same bounds would never reach him. His feet and his head touch a block from up to 2 art px
     * away, his sides from 1.6, so the damager reaches all that touches the fist. A crouch or a slide under the low
     * lane has 5 art px of room, so 3 are left.
     */
    private const val DAMAGER_REACH = 2f

    /** The shields: all the drawn metal. */
    val SHIELDS = WilyMechFistBoxes(
        left = METAL,
        right = METAL.mapBoxes { it.mirrored() },
        down = METAL.mapBoxes { it.transposed() },
        dive = gdxArrayOf(DIVE_BLOCK, DIVE_ROCKET_END, DIVE_CUFF_CORNER, DIVE_UPPER_KNUCKLE, DIVE_LOWER_KNUCKLE)
    )

    /** The shields of a stuck fist: the metal that is out of the wall or the ground. */
    val STUCK_SHIELDS = METAL.mapBoxes { it.outOfWall() }.let { metal ->
        WilyMechFistBoxes(
            left = metal,
            right = metal.mapBoxes { it.mirrored() },
            down = metal.mapBoxes { it.transposed() }
        )
    }

    /** The damagers of a red fist's body: the block with [DAMAGER_REACH], and the metal that is no block. */
    val RED_DAMAGERS = WilyMechFistBoxes(
        left = gdxArrayOf(SIDE_BLOCK.grown(DAMAGER_REACH), CUFF, NOZZLE),
        right = gdxArrayOf(SIDE_BLOCK_RIGHT.grown(DAMAGER_REACH), CUFF.mirrored(), NOZZLE.mirrored()),
        down = gdxArrayOf(
            DOWN_BLOCK.grown(DAMAGER_REACH),
            CUFF.transposed(),
            NOZZLE.transposed(),
            THUMB.transposed()
        ),
        dive = gdxArrayOf(
            DIVE_BLOCK.grown(DAMAGER_REACH),
            DIVE_ROCKET_END,
            DIVE_CUFF_CORNER,
            DIVE_UPPER_KNUCKLE,
            DIVE_LOWER_KNUCKLE
        )
    )

    const val MAX_SHIELDS = 5
    const val MAX_RED_DAMAGERS = 5

    fun block(pose: WilyMechFistPose, side: WilyMechSide) = when {
        pose == WilyMechFistPose.DOWN -> DOWN_BLOCK
        pose == WilyMechFistPose.DIVE -> if (side == WilyMechSide.LEFT) DIVE_BLOCK else DIVE_BLOCK_RIGHT
        side == WilyMechSide.LEFT -> SIDE_BLOCK
        else -> SIDE_BLOCK_RIGHT
    }
}

internal fun Array<WilyMechFistBox>.mapBoxes(change: (WilyMechFistBox) -> WilyMechFistBox): Array<WilyMechFistBox> {
    val out = Array<WilyMechFistBox>(size)
    for (i in 0 until size) out.add(change(this[i]))
    return out
}
