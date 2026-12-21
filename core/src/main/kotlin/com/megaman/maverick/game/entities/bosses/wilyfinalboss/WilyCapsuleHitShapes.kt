package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The hit shapes of the phase 2 capsule, traced in the capsule frame: the `SHIELD` boxes over the skull, and the
 * `DAMAGEABLE` boxes and circle of the enclosure that holds Dr. Wily, down to and with its two spikes. The outlines are
 * the same in every phase 2 frame. The skull's lowest box and the enclosure's top box share the edge at frame y
 * [SEAT_TOP] and the same columns, so no shot passes between them and none overlap. The side barrels and the round port
 * under the enclosure get no shape.
 */
object WilyCapsuleHitShapes {

    /** The side of the square phase 2 capsule frame, NES px. */
    const val FRAME_SIZE = 128

    /** The frame row (NES px, from the top) where the skull's shields end and the enclosure's damageable shapes start. */
    const val SEAT_TOP = 56

    /** Left, top, right and bottom (both exclusive) of each skull box in the capsule frame, NES px, y down. */
    private val SKULL_SHIELD_BOXES = intArrayOf(
        36, 20, 92, 24,
        26, 24, 102, 28,
        18, 28, 110, 32,
        12, 32, 116, 36,
        11, 36, 117, 46,
        13, 46, 115, 50,
        16, 50, 112, 52,
        40, 52, 88, SEAT_TOP
    )

    /** The enclosure boxes, as [SKULL_SHIELD_BOXES]: top rail, posts, console, spikes, the lip between the spikes. */
    private val SEAT_BOXES = intArrayOf(
        40, SEAT_TOP, 88, 60,
        41, 60, 54, 76,
        74, 60, 87, 76,
        41, 76, 87, 84,
        42, 84, 51, 92,
        77, 84, 86, 92,
        51, 84, 77, 88
    )

    /** Center x, center y and radius of each enclosure circle in the capsule frame, NES px, y down: Dr. Wily. */
    private val SEAT_CIRCLES = intArrayOf(64, 67, 10)

    val skullShieldCount: Int
        get() = SKULL_SHIELD_BOXES.size / 4

    val seatBoxCount: Int
        get() = SEAT_BOXES.size / 4

    val seatCircleCount: Int
        get() = SEAT_CIRCLES.size / 3

    /** Sets [box] and [offset] to skull box [index], as [placeBox]. */
    fun placeSkullShield(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        boxes = SKULL_SHIELD_BOXES,
        index = index,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    /** Sets [box] and [offset] to enclosure box [index], as [placeBox]. */
    fun placeSeatBox(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        boxes = SEAT_BOXES,
        index = index,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    /**
     * Sets [circle] to the radius of enclosure circle [index], and [offset] to its center from the body center, for a
     * frame drawn centered [frameAboveBody] game px above the body center. All values out are game px.
     */
    fun placeSeatCircle(index: Int, frameAboveBody: Float, circle: GameCircle, offset: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        circle.setRadius(SEAT_CIRCLES[index * 3 + 2] * px)
        frameOffset(
            x = SEAT_CIRCLES[index * 3].toFloat(),
            y = SEAT_CIRCLES[index * 3 + 1].toFloat(),
            frameAboveBody = frameAboveBody,
            out = offset
        )
    }

    /**
     * Sets [box] to the size of box [index] of [boxes], and [offset] to the box center from the body center, for a
     * frame drawn centered [frameAboveBody] game px above the body center. All values out are game px.
     */
    private fun placeBox(boxes: IntArray, index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val left = boxes[index * 4]
        val top = boxes[index * 4 + 1]
        val right = boxes[index * 4 + 2]
        val bottom = boxes[index * 4 + 3]
        box.setSize((right - left) * px, (bottom - top) * px)
        frameOffset(
            x = (left + right) / 2f,
            y = (top + bottom) / 2f,
            frameAboveBody = frameAboveBody,
            out = offset
        )
    }

    private fun frameOffset(x: Float, y: Float, frameAboveBody: Float, out: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val half = FRAME_SIZE / 2f
        out.set((x - half) * px, (half - y) * px + frameAboveBody)
    }
}
