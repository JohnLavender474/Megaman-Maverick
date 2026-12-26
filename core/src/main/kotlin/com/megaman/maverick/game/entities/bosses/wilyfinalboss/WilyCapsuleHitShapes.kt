package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.GameObjectPools

/** Where a `WilyCapsuleBarrel` sits on the capsule: a side barrel, or the hard-mode bottom barrel under the skirt. */
enum class WilyCapsuleBarrelMount { LEFT, RIGHT, BOTTOM }

/**
 * The hit shapes of the phase 2 capsule, traced in the capsule frame: the `SHIELD` boxes over the skull, the
 * `DAMAGEABLE` boxes and circle of the enclosure that holds Dr. Wily, down to and with its two spikes, the `SHIELD`
 * boxes of the skirt, and the boxes of each barrel (`WilyCapsuleBarrel` entities): a whole barrel's boxes are its
 * `SHIELD` and `DAMAGER` boxes, a broken barrel's stub boxes its `DAMAGER` boxes. The outlines are the same in every
 * phase 2 frame. Each shield box meets the enclosure on an edge, with no gap and no overlap; a side barrel's boxes stop
 * at the enclosure's left edge (frame x 40), 2 px short of its art; the bottom barrel's boxes start under its mount
 * (frame y 103), which the skirt's boxes cover.
 *
 * Phase 3 uses the skull's boxes too, and the skirt's boxes under its damageable box (from [FIRST_CHIN_SHIELD]), and adds
 * the shield and the damagers of the jaw plate ([placeJawPlateShield], [placeJawPlateDamager]).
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

    /**
     * The shield of the closed phase 3 jaw plate, as [SKULL_SHIELD_BOXES]: a cap over the plate's top, the plate's body
     * with its edges (frame x 33 to 95), then the chin in steps that follow its taper, down to its tip (frame y 115).
     * Each box covers the widest row of its band. The plate's art is frame x 33 to 95, y 59 to 115. The first box is the
     * cap ([JAW_PLATE_CAP]); the second one ([JAW_PLATE_TOP]) is the part of the open plate that a shot at the bottom of
     * the damageable box can touch.
     */
    private val JAW_PLATE_SHIELD_BOXES = intArrayOf(
        36, 52, 92, 59,
        33, 59, 95, 68,
        33, 68, 95, 88,
        34, 88, 94, 95,
        37, 95, 91, 101,
        40, 101, 88, 107,
        43, 107, 85, 111,
        46, 111, 82, 115
    )

    /** The jaw plate box that closes the gap between the skull and the plate, on only while the head is covered. */
    const val JAW_PLATE_CAP = 0
    private const val JAW_PLATE_TOP = 1

    /**
     * How far each side of [JAW_PLATE_TOP] draws in while the head is open, NES px: 1 px inside the damageable box of
     * phase 3 (frame x 40 to 88, down to y 96), so that a shot as tall as a tile reaches that box first.
     */
    private const val JAW_PLATE_OPEN_INSET = 8

    /** The rows of the damageable box of phase 3 in the capsule frame, NES px: the first one and the one past the last. */
    private const val HEAD_OPEN_TOP = 56
    private const val HEAD_OPEN_BOTTOM = 96
    private const val HEAD_OPEN_LEFT = 40
    private const val HEAD_OPEN_RIGHT = 88

    /** The drawn mouth barrel with its lugs, NES px: its columns in the capsule frame and its height. */
    private const val MOUTH_BARREL_LEFT = 43
    private const val MOUTH_BARREL_RIGHT = 85
    private const val MOUTH_BARREL_HEIGHT = 15

    /** The height of the tallest shot that the rows of a flying head stay clear for, NES px: a tile. */
    private const val SHOT_HEIGHT = 16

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

    /** The skirt under the enclosure, as [SKULL_SHIELD_BOXES]: its top between the spikes, then row by row down. */
    private val SKIRT_SHIELD_BOXES = intArrayOf(
        51, 88, 77, 92,
        39, 92, 89, 94,
        40, 94, 88, 96,
        42, 96, 86, 99,
        45, 99, 83, 102,
        50, 102, 78, 103
    )

    /** The first skirt box that is all under the damageable box of phase 3 (frame y 96); it is narrower than that box. */
    const val FIRST_CHIN_SHIELD = 3

    /** The side of a barrel's square cell, NES px. */
    const val BARREL_CELL_SIZE = 32

    /** The left barrel cell's top left in the capsule frame, NES px; the right cell mirrors it. */
    private const val BARREL_CELL_LEFT = 12
    private const val BARREL_CELL_TOP = 50

    /** The bottom barrel cell's top left in the capsule frame, NES px; its mount pivot is (64, 97). */
    private const val BOTTOM_CELL_LEFT = 48
    private const val BOTTOM_CELL_TOP = 97

    /** The bottom barrel's mount: its top left in the capsule frame and its size, NES px. */
    const val BOTTOM_MOUNT_LEFT = 48
    const val BOTTOM_MOUNT_TOP = 91
    const val BOTTOM_MOUNT_WIDTH = 32
    const val BOTTOM_MOUNT_HEIGHT = 12

    /** The bottom barrel's orb mouth in the capsule frame, NES px. */
    const val BOTTOM_MOUTH_X = 64
    const val BOTTOM_MOUTH_Y = 122

    /**
     * The whole left barrel, as [SKULL_SHIELD_BOXES] in the capsule frame, from its top down; the right barrel mirrors
     * them.
     */
    private val SIDE_BARREL_BOXES = intArrayOf(
        26, 52, 38, 55,
        22, 55, 40, 58,
        18, 58, 40, 62,
        14, 62, 40, 72,
        14, 72, 40, 76,
        16, 76, 38, 79,
        19, 79, 32, 81
    )

    /** The left barrel's broken stub, as [SIDE_BARREL_BOXES]. */
    private val SIDE_STUB_BOXES = intArrayOf(
        24, 55, 40, 67,
        22, 67, 38, 71,
        28, 71, 32, 74
    )

    /** The whole bottom barrel under its mount, as [SKULL_SHIELD_BOXES]. */
    private val BOTTOM_BARREL_BOXES = intArrayOf(
        52, 103, 76, 105,
        53, 105, 75, 107,
        52, 107, 76, 119,
        53, 119, 75, 121,
        52, 121, 76, 123,
        54, 123, 74, 125,
        56, 125, 72, 127
    )

    /** The bottom barrel's broken stub under its mount, as [SKULL_SHIELD_BOXES]. */
    private val BOTTOM_STUB_BOXES = intArrayOf(
        53, 103, 75, 108,
        56, 108, 72, 112,
        59, 112, 64, 114
    )

    /**
     * The hull's contact `DAMAGER` boxes (phases 2 and 3), as [SKULL_SHIELD_BOXES]: the body from the skull down to the
     * skirt, then the skirt's narrowing rows, so that the bottom corners hurt no one past the art (owner, 2026-12-21).
     */
    private val HULL_DAMAGER_BOXES = intArrayOf(
        40, 40, 88, 96,
        42, 96, 86, 99,
        45, 99, 83, 102,
        50, 102, 78, 103
    )

    /** Center x, center y and radius of each enclosure circle in the capsule frame, NES px, y down: Dr. Wily. */
    private val SEAT_CIRCLES = intArrayOf(64, 67, 10)

    val skullShieldCount: Int
        get() = SKULL_SHIELD_BOXES.size / 4

    val jawPlateShieldCount: Int
        get() = JAW_PLATE_SHIELD_BOXES.size / 4

    val seatBoxCount: Int
        get() = SEAT_BOXES.size / 4

    val seatCircleCount: Int
        get() = SEAT_CIRCLES.size / 3

    val skirtShieldCount: Int
        get() = SKIRT_SHIELD_BOXES.size / 4

    val hullDamagerCount: Int
        get() = HULL_DAMAGER_BOXES.size / 4

    /** The most boxes of any barrel, whole or broken: a barrel entity makes this many fixtures of each type. */
    val maxBarrelBoxCount: Int
        get() = maxOf(
            SIDE_BARREL_BOXES.size,
            SIDE_STUB_BOXES.size,
            BOTTOM_BARREL_BOXES.size,
            BOTTOM_STUB_BOXES.size
        ) / 4

    /** The boxes of the barrel on [mount], its stub when [broken]. */
    fun barrelBoxCount(mount: WilyCapsuleBarrelMount, broken: Boolean) = barrelBoxes(
        mount = mount,
        broken = broken
    ).size / 4

    private fun barrelBoxes(mount: WilyCapsuleBarrelMount, broken: Boolean) = when (mount) {
        WilyCapsuleBarrelMount.BOTTOM -> if (broken) BOTTOM_STUB_BOXES else BOTTOM_BARREL_BOXES
        else -> if (broken) SIDE_STUB_BOXES else SIDE_BARREL_BOXES
    }

    /** Sets [box] and [offset] to skull box [index], as [placeBox]. */
    fun placeSkullShield(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        boxes = SKULL_SHIELD_BOXES,
        index = index,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    /**
     * Sets [box] and [offset] to jaw plate shield box [index], as [placeBox], for a plate that has dropped [drop] NES px
     * ([WilyMechJawPlate.dropOf]). The cap reaches down to the dropped plate; it is of use only while the head is not open
     * to shots.
     *
     * @param headOpen true under a dropped plate, whose top then gives way to the damageable box; false for the cube print,
     * where that box ends over the plate ([placeHeadDamageable])
     */
    fun placeJawPlateShield(
        index: Int,
        drop: Int,
        headOpen: Boolean,
        frameAboveBody: Float,
        box: GameRectangle,
        offset: Vector2
    ) {
        val inset = if (headOpen && index == JAW_PLATE_TOP) JAW_PLATE_OPEN_INSET else 0
        placeBox(
            left = JAW_PLATE_SHIELD_BOXES[index * 4] + inset,
            top = JAW_PLATE_SHIELD_BOXES[index * 4 + 1] + if (index == JAW_PLATE_CAP) 0 else drop,
            right = JAW_PLATE_SHIELD_BOXES[index * 4 + 2] - inset,
            bottom = JAW_PLATE_SHIELD_BOXES[index * 4 + 3] + drop,
            frameAboveBody = frameAboveBody,
            box = box,
            offset = offset
        )
    }

    /**
     * Sets [box] and [offset] to the damageable box of phase 3, as [placeBox]. In the cube print it ends at the top of
     * what is drawn in front of Dr. Wily: the parted plate at [plateFrame], or the mouth barrel over it.
     *
     * @param barrelDrop [WilyMechMouthBarrel.dropOn] of a barrel that shows, null with none
     */
    fun placeHeadDamageable(
        openForPrint: Boolean,
        plateFrame: Int,
        barrelDrop: Int?,
        frameAboveBody: Float,
        box: GameRectangle,
        offset: Vector2
    ) {
        val plateTop = JAW_PLATE_SHIELD_BOXES[JAW_PLATE_TOP * 4 + 1] + WilyMechJawPlate.dropOf(plateFrame)
        val barrelTop = if (barrelDrop == null) plateTop else mouthBarrelTop(barrelDrop)
        placeBox(
            left = HEAD_OPEN_LEFT,
            top = HEAD_OPEN_TOP,
            right = HEAD_OPEN_RIGHT,
            bottom = if (openForPrint) minOf(plateTop, barrelTop) else HEAD_OPEN_BOTTOM,
            frameAboveBody = frameAboveBody,
            box = box,
            offset = offset
        )
    }

    /** Sets [box] and [offset] to the drawn mouth barrel, as [placeBox]: its shield in the cube print. */
    fun placeMouthBarrelShield(barrelDrop: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        left = MOUTH_BARREL_LEFT,
        top = mouthBarrelTop(barrelDrop),
        right = MOUTH_BARREL_RIGHT,
        bottom = mouthBarrelTop(barrelDrop) + MOUTH_BARREL_HEIGHT,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    private fun mouthBarrelTop(barrelDrop: Int) = WilyMechMouthBarrel.CELL_Y - WilyMechPose.HEAD_CELL_Y + barrelDrop

    /**
     * As [placeJawPlateShield], for a head that is [headDrop] NES px under its dock (over it when negative) and away
     * from the plate. A level shot at the open head can cross the hanging plate, so the box gives up the rows where such
     * a shot flies. The box is less tall than that band, so at most one end of it is cut.
     *
     * @return false when no row of the box is left: its shield is to be off
     */
    fun placeJawPlateShieldBesideHead(
        index: Int,
        drop: Int,
        headDrop: Int,
        frameAboveBody: Float,
        box: GameRectangle,
        offset: Vector2
    ): Boolean {
        var top = JAW_PLATE_SHIELD_BOXES[index * 4 + 1] + drop
        var bottom = JAW_PLATE_SHIELD_BOXES[index * 4 + 3] + drop
        val fireTop = HEAD_OPEN_TOP + headDrop - SHOT_HEIGHT
        val fireBottom = HEAD_OPEN_BOTTOM + headDrop + SHOT_HEIGHT
        if (top < fireTop) bottom = minOf(bottom, fireTop) else top = maxOf(top, minOf(fireBottom, bottom))
        if (index == JAW_PLATE_CAP || top >= bottom) return false
        placeBox(
            left = JAW_PLATE_SHIELD_BOXES[index * 4],
            top = top,
            right = JAW_PLATE_SHIELD_BOXES[index * 4 + 2],
            bottom = bottom,
            frameAboveBody = frameAboveBody,
            box = box,
            offset = offset
        )
        return true
    }

    /**
     * Sets [box] and [offset] to jaw plate damager box [index], as [placeBox], for a plate that has dropped [drop] NES
     * px: the drawn plate, so the shield's boxes with no inset. The cap ([JAW_PLATE_CAP]) is no part of the art and has
     * no damager.
     */
    fun placeJawPlateDamager(index: Int, drop: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) =
        placeBox(
            left = JAW_PLATE_SHIELD_BOXES[index * 4],
            top = JAW_PLATE_SHIELD_BOXES[index * 4 + 1] + drop,
            right = JAW_PLATE_SHIELD_BOXES[index * 4 + 2],
            bottom = JAW_PLATE_SHIELD_BOXES[index * 4 + 3] + drop,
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

    /** Sets [box] and [offset] to hull damager box [index], as [placeBox]. */
    fun placeHullDamager(index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) = placeBox(
        boxes = HULL_DAMAGER_BOXES,
        index = index,
        frameAboveBody = frameAboveBody,
        box = box,
        offset = offset
    )

    /**
     * Sets [out] to the center of the cell of the barrel on [mount] from the body center, for a frame drawn centered
     * [frameAboveBody] game px above the body center, game px.
     */
    fun barrelCenter(mount: WilyCapsuleBarrelMount, frameAboveBody: Float, out: Vector2): Vector2 {
        val half = BARREL_CELL_SIZE / 2f
        val onBottomMount = mount == WilyCapsuleBarrelMount.BOTTOM
        frameOffset(
            x = (if (onBottomMount) BOTTOM_CELL_LEFT else BARREL_CELL_LEFT) + half,
            y = (if (onBottomMount) BOTTOM_CELL_TOP else BARREL_CELL_TOP) + half,
            frameAboveBody = frameAboveBody,
            out = out
        )
        if (mount == WilyCapsuleBarrelMount.RIGHT) out.x = -out.x
        return out
    }

    /**
     * Sets [box] to the size of box [index] of the barrel on [mount] (its stub when [broken]), and [offset] to its
     * center from the barrel cell's center, game px.
     */
    fun placeBarrelBox(
        mount: WilyCapsuleBarrelMount,
        broken: Boolean,
        index: Int,
        box: GameRectangle,
        offset: Vector2
    ) {
        placeBox(
            boxes = barrelBoxes(
                mount = mount,
                broken = broken
            ),
            index = index,
            frameAboveBody = 0f,
            box = box,
            offset = offset
        )
        val cell = barrelCenter(
            mount = if (mount == WilyCapsuleBarrelMount.BOTTOM) mount else WilyCapsuleBarrelMount.LEFT,
            frameAboveBody = 0f,
            out = GameObjectPools.fetch(Vector2::class)
        )
        offset.sub(cell)
        if (mount == WilyCapsuleBarrelMount.RIGHT) offset.x = -offset.x
    }

    /** Sets [out] to the bottom barrel's orb mouth from the body center, for a frame [frameAboveBody] up, game px. */
    fun bottomMouth(frameAboveBody: Float, out: Vector2): Vector2 {
        frameOffset(
            x = BOTTOM_MOUTH_X.toFloat(),
            y = BOTTOM_MOUTH_Y.toFloat(),
            frameAboveBody = frameAboveBody,
            out = out
        )
        return out
    }

    /** Sets [out] to the center of the bottom barrel's mount from the frame center, game px. */
    fun bottomMountCenter(out: Vector2): Vector2 {
        frameOffset(
            x = BOTTOM_MOUNT_LEFT + BOTTOM_MOUNT_WIDTH / 2f,
            y = BOTTOM_MOUNT_TOP + BOTTOM_MOUNT_HEIGHT / 2f,
            frameAboveBody = 0f,
            out = out
        )
        return out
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
    private fun placeBox(boxes: IntArray, index: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) =
        placeBox(
            left = boxes[index * 4],
            top = boxes[index * 4 + 1],
            right = boxes[index * 4 + 2],
            bottom = boxes[index * 4 + 3],
            frameAboveBody = frameAboveBody,
            box = box,
            offset = offset
        )

    private fun placeBox(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        frameAboveBody: Float,
        box: GameRectangle,
        offset: Vector2
    ) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        box.setSize(
            width = (right - left) * px,
            height = (bottom - top) * px
        )
        frameOffset(
            x = (left + right) / 2f,
            y = (top + bottom) / 2f,
            frameAboveBody = frameAboveBody,
            out = offset
        )
    }

    fun frameOffset(x: Float, y: Float, frameAboveBody: Float, out: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val half = FRAME_SIZE / 2f
        out.set((x - half) * px, (half - y) * px + frameAboveBody)
    }
}
