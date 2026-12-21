package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.GameObjectPools

/**
 * The hit shapes of the phase 2 capsule, traced in the capsule frame: the `SHIELD` boxes over the skull, the
 * `DAMAGEABLE` boxes and circle of the enclosure that holds Dr. Wily, down to and with its two spikes, the `SHIELD`
 * boxes of the skirt and the round port under it, and the `SHIELD` boxes of a side barrel (`WilyCapsuleBarrel`
 * entities). The outlines are the same in every phase 2 frame. Each shield box meets the enclosure on an edge, with no
 * gap and no overlap; a barrel's boxes stop at the enclosure's left edge (frame x 40), 2 px short of its art.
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

    /**
     * The skirt and the round port under the enclosure, as [SKULL_SHIELD_BOXES]: the port's top between the spikes,
     * then the skirt and the port row by row down.
     */
    private val SKIRT_SHIELD_BOXES = intArrayOf(
        51, 88, 77, 92,
        39, 92, 89, 94,
        40, 94, 88, 96,
        42, 96, 86, 99,
        45, 99, 83, 102,
        50, 102, 78, 103,
        58, 103, 70, 107
    )

    /** The side of a barrel's square cell, NES px. */
    const val BARREL_CELL_SIZE = 32

    /** The left barrel cell's top left in the capsule frame, NES px; the right cell mirrors it. */
    private const val BARREL_CELL_LEFT = 12
    private const val BARREL_CELL_TOP = 50

    /**
     * The left barrel, as [SKULL_SHIELD_BOXES] in the capsule frame, from its top down; the right barrel mirrors them.
     */
    private val BARREL_SHIELD_BOXES = intArrayOf(
        26, 52, 38, 55,
        22, 55, 40, 58,
        18, 58, 40, 62,
        14, 62, 40, 72,
        14, 72, 40, 76,
        16, 76, 38, 79,
        19, 79, 32, 81
    )

    /** Center x, center y and radius of each enclosure circle in the capsule frame, NES px, y down: Dr. Wily. */
    private val SEAT_CIRCLES = intArrayOf(64, 67, 10)

    val skullShieldCount: Int
        get() = SKULL_SHIELD_BOXES.size / 4

    val seatBoxCount: Int
        get() = SEAT_BOXES.size / 4

    val seatCircleCount: Int
        get() = SEAT_CIRCLES.size / 3

    val skirtShieldCount: Int
        get() = SKIRT_SHIELD_BOXES.size / 4

    val barrelShieldCount: Int
        get() = BARREL_SHIELD_BOXES.size / 4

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

    /** Sets [box] and [offset] to skirt box [index], as [placeBox]. */
    fun placeSkirtShield(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        boxes = SKIRT_SHIELD_BOXES,
        index = index,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    /**
     * Sets [out] to the center of the [right] or left barrel cell from the body center, for a frame drawn centered
     * [frameAboveBody] game px above the body center, game px.
     */
    fun barrelCenter(right: Boolean, frameAboveBody: Float, out: Vector2): Vector2 {
        val half = BARREL_CELL_SIZE / 2f
        frameOffset(
            x = BARREL_CELL_LEFT + half,
            y = BARREL_CELL_TOP + half,
            frameAboveBody = frameAboveBody,
            out = out
        )
        if (right) out.x = -out.x
        return out
    }

    /**
     * Sets [box] to the size of barrel box [index], and [offset] to its center from the barrel cell's center, for the
     * [right] or left barrel, game px.
     */
    fun placeBarrelShield(index: Int, right: Boolean, box: GameRectangle, offset: Vector2) {
        placeBox(
            boxes = BARREL_SHIELD_BOXES,
            index = index,
            frameAboveBody = 0f,
            box = box,
            offset = offset
        )
        val cell = barrelCenter(
            right = false,
            frameAboveBody = 0f,
            out = GameObjectPools.fetch(Vector2::class)
        )
        offset.sub(cell)
        if (right) offset.x = -offset.x
    }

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
