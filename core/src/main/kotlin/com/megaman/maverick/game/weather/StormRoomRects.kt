package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.IntArray as GdxIntArray
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The parts of a [StormRoomMap] where each sort of storm dust shows, as few large rectangles. Built once per spawn. */
class StormRoomRects {

    companion object {
        const val DUST_CELL = 4
        private const val SOLID_CELL = 2
        private const val LIP_CELL = 2
        private const val LIP_ROWS = 9
        private const val LIP_PAST_FAR = 22
        private const val LIP_ON_ROCK = 6
        private const val LIP_ZONE_INSET = 24
        private const val BLOCK_ZONE_INSET = 12
        private const val FLOOR_SAND_ROWS = 8

        /** The left of a rectangle in wind space from its two sides in the world, in NES pixels. */
        fun windLeft(worldLeft: Int, worldRight: Int, wind: Facing) = if (wind == Facing.RIGHT) -worldRight else worldLeft

        fun worldLeft(windLeft: Int, width: Int, wind: Facing) =
            if (wind == Facing.RIGHT) -(windLeft + width) else windLeft
    }

    /** Open air inside the ragged ends of the zone. */
    val dust = StormRects()

    /** The lee pockets and the covered places. */
    val shelter = StormRects()

    /** Blocks without their outline, inside the zone. */
    val blockInsides = StormRects()

    /** Blocks with their outline. */
    val solids = StormRects()

    /** The 8 rows above each floor top that the wind reaches. */
    val floorTops = StormRects()

    /** The bright rows on the boundary of each pocket. */
    val lips = StormRects()

    private lateinit var map: StormRoomMap
    private var mapLeft = 0
    private var zoneFirst = 0
    private var zoneLast = 0
    private var rowRects = GdxIntArray()
    private var nextRowRects = GdxIntArray()

    fun build(map: StormRoomMap, field: ShelterField) {
        this.map = map
        mapLeft = windLeft(
            worldLeft = map.left,
            worldRight = map.left + map.width,
            wind = map.wind
        )
        val zoneLeft = windLeft(
            worldLeft = floor(map.zoneLeft).toInt(),
            worldRight = ceil(map.zoneRight).toInt(),
            wind = map.wind
        )
        zoneFirst = zoneLeft - mapLeft
        zoneLast = zoneFirst + ceil(map.zoneRight).toInt() - floor(map.zoneLeft).toInt()

        collect(rects = dust, cell = DUST_CELL) { x, y ->
            isDusty(
                x = x,
                y = y
            )
        }
        collect(rects = shelter, cell = DUST_CELL) { x, y ->
            kindAt(
                x = x,
                y = y
            ) == StormRoomMap.POCKET
        }
        collect(rects = solids, cell = SOLID_CELL) { x, y ->
            isSolid(
                x = x,
                y = y
            )
        }
        collect(rects = blockInsides, cell = SOLID_CELL) { x, y ->
            kindAt(
                x = x,
                y = y
            ) == StormRoomMap.BLOCK && isInZone(
                x = x,
                y = y,
                inset = BLOCK_ZONE_INSET
            )
        }
        collectFloorTops()
        lips.clear()
        val pockets = field.pocketBounds
        for (i in 0 until pockets.size) addLip(pockets[i])
    }

    private fun kindAt(x: Int, y: Int) = map.kinds[y * map.width + map.windX(x)]

    private fun isSolid(x: Int, y: Int): Boolean {
        val kind = kindAt(
            x = x,
            y = y
        )
        return kind == StormRoomMap.BLOCK || kind == StormRoomMap.BLOCK_EDGE
    }

    private fun isDusty(x: Int, y: Int) = map.stripClip[y * map.width + map.windX(x)] == StormRoomMap.STRIPS_ON

    private fun isInZone(x: Int, y: Int, inset: Int): Boolean {
        val worldRow = map.top - y
        return x >= zoneFirst + inset && x < zoneLast - inset && worldRow <= map.zoneTop && worldRow > map.zoneBottom
    }

    /** Each run of cells that repeats in the next row of cells makes one taller rectangle. */
    private inline fun collect(rects: StormRects, cell: Int, isOn: (Int, Int) -> Boolean) {
        rects.clear()
        rowRects.clear()
        for (row in 0 until map.height / cell) {
            nextRowRects.clear()
            val top = row * cell - map.top
            var x = 0
            var above = 0
            while (x < map.width) {
                if (!isOn(x + cell / 2, row * cell + cell / 2)) {
                    x += cell
                    continue
                }
                val first = x
                while (x < map.width && isOn(x + cell / 2, row * cell + cell / 2)) x += cell
                val left = mapLeft + first
                val right = mapLeft + x
                while (above < rowRects.size && rects.left(rowRects[above]) < left) above++
                if (above < rowRects.size && rects.left(rowRects[above]) == left && rects.right(rowRects[above]) == right) {
                    rects.extendDown(
                        index = rowRects[above],
                        bottom = top + cell
                    )
                    nextRowRects.add(rowRects[above])
                    continue
                }
                nextRowRects.add(rects.size)
                rects.add(
                    left = left,
                    top = top,
                    right = right,
                    bottom = top + cell
                )
            }
            val swapped = rowRects
            rowRects = nextRowRects
            nextRowRects = swapped
        }
    }

    private fun collectFloorTops() {
        floorTops.clear()
        for (y in FLOOR_SAND_ROWS until map.height) {
            var x = 0
            while (x < map.width) {
                val first = x
                while (
                    x < map.width &&
                    isSolid(
                        x = x,
                        y = y
                    ) &&
                    isDusty(
                        x = x,
                        y = y - 1
                    )
                ) x++
                if (x == first) {
                    x++
                    continue
                }
                floorTops.add(
                    left = mapLeft + first,
                    top = y - FLOOR_SAND_ROWS - map.top,
                    right = mapLeft + x,
                    bottom = y - map.top
                )
            }
        }
    }

    private fun addLip(pocket: GameRectangle) {
        val nesPx = ConstVals.GAME_PX_PER_NES_PX
        val worldLeft = (pocket.getX() / nesPx).roundToInt()
        val worldRight = (pocket.getMaxX() / nesPx).roundToInt()
        val leeWidth = worldRight - worldLeft
        val face = windLeft(
            worldLeft = worldLeft,
            worldRight = worldRight,
            wind = map.wind
        ) + leeWidth - mapLeft
        val rockTop = map.top - (pocket.getMaxY() / nesPx).roundToInt()
        val floorRow = map.top - (pocket.getY() / nesPx).roundToInt()
        val first = max(face - leeWidth - LIP_PAST_FAR, zoneFirst + LIP_ZONE_INSET)
        val last = min(face + LIP_ON_ROCK, zoneLast - LIP_ZONE_INSET)
        var previousTop = Int.MIN_VALUE
        for (x in first until last step LIP_CELL) {
            val boundary = StormRoomMap.boundary(
                dx = max(face - x - 1, 0).toFloat(),
                height = (floorRow - rockTop).toFloat()
            )
            val bottom = ceil(rockTop + boundary).toInt()
            val top = bottom - LIP_ROWS
            val isOpen = top >= 0 &&
                bottom <= floorRow &&
                kindAt(
                    x = x,
                    y = top
                ) == StormRoomMap.OPEN &&
                kindAt(
                    x = x,
                    y = bottom - 1
                ) == StormRoomMap.OPEN
            if (!isOpen) {
                previousTop = Int.MIN_VALUE
                continue
            }
            if (top == previousTop) {
                lips.extendRight(
                    index = lips.size - 1,
                    right = mapLeft + x + LIP_CELL
                )
                continue
            }
            previousTop = top
            lips.add(
                left = mapLeft + x,
                top = top - map.top,
                right = mapLeft + x + LIP_CELL,
                bottom = bottom - map.top
            )
        }
    }
}
