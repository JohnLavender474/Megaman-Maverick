package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

class StormRoomMap {

    companion object {
        const val OPEN: Byte = 0
        const val BLOCK: Byte = 1
        const val BLOCK_EDGE: Byte = 2
        const val POCKET: Byte = 3
        const val FULL_FACTOR = 255
        const val LIP_STEPS = 8f
        const val GAME_PX_PER_NES_PX = 2f
        const val NES_PX_PER_TILE = ConstVals.PPM / 2
        const val EDGE_PX = 2
        const val LEE_PX = 48
        const val POCKET_MIN = 28
        const val FAR_RAMP = 12
        const val LIP_PX = 9
        const val LIP_PAST_FAR = 22
        const val LIP_ON_ROCK = 6
        private const val MARGIN_TILES_X = ShelterField.PROBE_LENGTH.toInt()
        private const val MARGIN_TILES_Y = 1
        private const val MIN_FACE_TILES = 2
        private const val LEE_TILES = 3
        private const val DROOP_POWER = 1.6f
        private const val CURL_STEP = 10f
        private const val CURL_DEPTH = 8f

        fun boundary(dx: Float, height: Float): Float {
            val droop = max(0f, height - POCKET_MIN)
            val inLee = (dx / LEE_PX).coerceIn(0f, 1f)
            val curl = max(0f, (dx - LEE_PX) / CURL_STEP)
            return droop * inLee.pow(DROOP_POWER) + curl * curl * CURL_DEPTH
        }
    }

    var left = 0
        private set
    var top = 0
        private set
    var width = 0
        private set
    var height = 0
        private set
    var zoneLeft = 0f
        private set
    var zoneRight = 0f
        private set
    var zoneBottom = 0f
        private set
    var zoneTop = 0f
        private set
    var wind = Facing.LEFT
        private set

    var kinds = ByteArray(0)
        private set
    var factors = ByteArray(0)
        private set
    var lips = ByteArray(0)
        private set

    private var openNear = ByteArray(0)
    private var blockCells = BooleanArray(0)
    private var coverCells = BooleanArray(0)
    private var tilesWide = 0
    private var tilesHigh = 0

    fun build(field: ShelterField, zone: GameRectangle, wind: Facing) {
        this.wind = wind
        val ppm = ConstVals.PPM.toFloat()
        val tileLeft = floor(zone.getX() / ppm).toInt() - MARGIN_TILES_X
        val tileRight = ceil(zone.getMaxX() / ppm).toInt() + MARGIN_TILES_X
        val tileBottom = floor(zone.getY() / ppm).toInt() - MARGIN_TILES_Y
        val tileTop = ceil(zone.getMaxY() / ppm).toInt() + MARGIN_TILES_Y
        tilesWide = tileRight - tileLeft
        tilesHigh = tileTop - tileBottom
        left = tileLeft * NES_PX_PER_TILE
        top = tileTop * NES_PX_PER_TILE
        width = tilesWide * NES_PX_PER_TILE
        height = tilesHigh * NES_PX_PER_TILE
        zoneLeft = zone.getX() / GAME_PX_PER_NES_PX
        zoneRight = zone.getMaxX() / GAME_PX_PER_NES_PX
        zoneBottom = zone.getY() / GAME_PX_PER_NES_PX
        zoneTop = zone.getMaxY() / GAME_PX_PER_NES_PX

        ensureCapacity()
        kinds.fill(OPEN, 0, width * height)
        factors.fill(FULL_FACTOR.toByte(), 0, width * height)
        lips.fill(0, 0, width * height)

        val blocks = field.blockBounds
        for (i in 0 until blocks.size) rasterize(blocks[i], BLOCK, onlyOver = null)
        markBlockEdges()
        loadCells(field)
        for (column in 1 until tilesWide) addFaces(column)
        clearLipsOutsideOpen()

        val lees = field.leeBounds
        for (i in 0 until lees.size) rasterize(lees[i], POCKET, onlyOver = OPEN)
        val exposed = field.exposedBounds
        for (i in 0 until exposed.size) rasterize(exposed[i], OPEN, onlyOver = POCKET)
    }

    private fun ensureCapacity() {
        val pixels = width * height
        if (kinds.size < pixels) {
            kinds = ByteArray(pixels)
            factors = ByteArray(pixels)
            lips = ByteArray(pixels)
            openNear = ByteArray(pixels)
        }
        val cells = tilesWide * tilesHigh
        if (blockCells.size < cells) {
            blockCells = BooleanArray(cells)
            coverCells = BooleanArray(cells)
        }
    }

    private fun rasterize(bounds: GameRectangle, kind: Byte, onlyOver: Byte?) {
        val x0 = max(floor(bounds.getX() / GAME_PX_PER_NES_PX).toInt() - left, 0)
        val x1 = min(ceil(bounds.getMaxX() / GAME_PX_PER_NES_PX).toInt() - left, width)
        val y0 = max(top - ceil(bounds.getMaxY() / GAME_PX_PER_NES_PX).toInt(), 0)
        val y1 = min(top - floor(bounds.getY() / GAME_PX_PER_NES_PX).toInt(), height)
        for (y in y0 until y1) {
            val row = y * width
            for (x in x0 until x1) {
                val i = row + x
                if (onlyOver != null && kinds[i] != onlyOver) continue
                kinds[i] = kind
                factors[i] = FULL_FACTOR.toByte()
                lips[i] = 0
            }
        }
    }

    private fun markBlockEdges() {
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var near: Byte = 0
                for (dx in -EDGE_PX..EDGE_PX) {
                    if (kinds[row + (x + dx).coerceIn(0, width - 1)] == OPEN) {
                        near = 1
                        break
                    }
                }
                openNear[row + x] = near
            }
        }
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (kinds[row + x] != BLOCK) continue
                for (dy in -EDGE_PX..EDGE_PX) {
                    if (openNear[(y + dy).coerceIn(0, height - 1) * width + x] == 1.toByte()) {
                        kinds[row + x] = BLOCK_EDGE
                        break
                    }
                }
            }
        }
    }

    private fun loadCells(field: ShelterField) {
        val half = NES_PX_PER_TILE / 2
        for (row in 0 until tilesHigh) for (column in 0 until tilesWide) {
            blockCells[row * tilesWide + column] =
                kinds[(row * NES_PX_PER_TILE + half) * width + column * NES_PX_PER_TILE + half] != OPEN
            coverCells[row * tilesWide + column] = false
        }
        val covers = field.coverBounds
        val tile = ConstVals.PPM.toFloat()
        for (i in 0 until covers.size) {
            val cover = covers[i]
            for (row in 0 until tilesHigh) for (column in 0 until tilesWide) {
                val centerX = (left / NES_PX_PER_TILE + column + 0.5f) * tile
                val centerY = (top / NES_PX_PER_TILE - row - 0.5f) * tile
                if (cover.contains(centerX, centerY)) coverCells[row * tilesWide + column] = true
            }
        }
    }

    private fun windColumn(column: Int) = if (wind == Facing.RIGHT) tilesWide - 1 - column else column

    private fun windX(x: Int) = if (wind == Facing.RIGHT) width - 1 - x else x

    private fun isFace(row: Int, column: Int) =
        coverCells[row * tilesWide + windColumn(column)] && !blockCells[row * tilesWide + windColumn(column - 1)]

    private fun addFaces(column: Int) {
        var row = 0
        while (row < tilesHigh) {
            if (!isFace(row, column)) {
                row++
                continue
            }
            val firstRow = row
            while (row < tilesHigh && isFace(row, column)) row++
            if (row - firstRow < MIN_FACE_TILES) continue
            var leeTiles = 0
            while (leeTiles < LEE_TILES && column - leeTiles - 1 >= 0 &&
                !blockCells[(row - 1) * tilesWide + windColumn(column - leeTiles - 1)]
            ) leeTiles++
            addPocket(
                face = column * NES_PX_PER_TILE,
                rockTop = firstRow * NES_PX_PER_TILE,
                floor = row * NES_PX_PER_TILE,
                leeWidth = leeTiles * NES_PX_PER_TILE
            )
        }
    }

    private fun addPocket(face: Int, rockTop: Int, floor: Int, leeWidth: Int) {
        val rockHeight = (floor - rockTop).toFloat()
        val first = max(face - leeWidth - LIP_PAST_FAR, 0)
        val last = min(face + LIP_ON_ROCK, width)
        for (u in first until last) {
            val x = windX(u)
            val dx = face - u
            val boundaryY = rockTop + boundary(max(dx, 0).toFloat(), rockHeight)
            val boundaryRow = ceil(boundaryY).toInt().coerceIn(0, floor)
            if (dx in 1..leeWidth) {
                for (y in boundaryRow until floor) if (kinds[y * width + x] == OPEN) kinds[y * width + x] = POCKET
            } else if (dx > leeWidth && dx <= leeWidth + FAR_RAMP) {
                val ramp = ((dx - leeWidth).toFloat() / FAR_RAMP * FULL_FACTOR).roundToInt()
                for (y in boundaryRow until floor) {
                    val i = y * width + x
                    factors[i] = min(factors[i].toInt() and 0xFF, ramp).toByte()
                }
            }
            val lipTop = max(floor(boundaryY - LIP_PX).toInt(), 0)
            for (y in lipTop until min(boundaryRow, floor)) {
                val distance = boundaryY - y
                if (distance <= 0f || distance > LIP_PX) continue
                val i = y * width + x
                val steps = max((distance * LIP_STEPS).roundToInt(), 1)
                val old = lips[i].toInt()
                if (old == 0 || steps < old) lips[i] = steps.toByte()
            }
        }
    }

    private fun clearLipsOutsideOpen() {
        for (i in 0 until width * height) if (kinds[i] != OPEN) lips[i] = 0
    }
}
