package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The `SHIELD` boxes over the skull of the phase 2 capsule, above Dr. Wily's seat, traced from the skull's outline in
 * the capsule frame. The outline is the same in every phase 2 frame. The lowest box ends at frame y [SEAT_TOP], the
 * top edge of the damageable box over Dr. Wily, so no box overlaps it.
 */
object WilyCapsuleSkullShields {

    /** The side of the square phase 2 capsule frame, NES px. */
    const val FRAME_SIZE = 128

    /** The frame row (NES px, from the top) of the damageable box's top edge. */
    const val SEAT_TOP = 56

    /** Left, top, right and bottom (both exclusive) of each box in the capsule frame, NES px, y down. */
    private val BOXES = intArrayOf(
        36, 20, 92, 24,
        26, 24, 102, 28,
        18, 28, 110, 32,
        12, 32, 116, 36,
        11, 36, 117, 46,
        13, 46, 115, 50,
        16, 50, 112, 52,
        40, 52, 88, SEAT_TOP
    )

    val count: Int
        get() = BOXES.size / 4

    /**
     * Sets [box] to the size of box [index], and [offset] to the box center from the body center, for a frame drawn
     * centered [frameAboveBody] game px above the body center. All values out are game px.
     */
    fun place(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val left = BOXES[index * 4]
        val top = BOXES[index * 4 + 1]
        val right = BOXES[index * 4 + 2]
        val bottom = BOXES[index * 4 + 3]
        box.setSize((right - left) * px, (bottom - top) * px)
        val half = FRAME_SIZE / 2f
        offset.set(
            ((left + right) / 2f - half) * px,
            (half - (top + bottom) / 2f) * px + frameAboveBody
        )
    }
}
