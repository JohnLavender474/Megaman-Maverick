package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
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
        private const val DROOP_POWER = 1.6f
        private const val CURL_STEP = 10f
        private const val CURL_DEPTH = 8f
        const val BAND_ROWS = 8
        const val POCKET_RAGGED_STEP = 4
        const val POCKET_RAGGED_STEPS = 3
        const val ZONE_STRIP_INSET = 8
        const val ZONE_RAGGED_STEP = 4
        const val ZONE_RAGGED_STEPS = 4
        const val STRIPS_ON: Byte = 0
        const val STRIPS_OFF: Byte = 1
        const val NO_SHEET: Byte = 0
        private const val SHELTER_BAND_PX = 4
        private const val CHAMFER_STRAIGHT = 3
        private const val CHAMFER_DIAGONAL = 4
        private const val FAR_DISTANCE = Int.MAX_VALUE / 2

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
    var stripClip = ByteArray(0)
        private set
    var sheetRows = ByteArray(0)
        private set
    var shelterLevels = ByteArray(0)
        private set

    private var openNear = ByteArray(0)
    private var shelterDistances = IntArray(0)

    fun build(field: ShelterField, zone: GameRectangle, wind: Facing) {
        this.wind = wind
        val ppm = ConstVals.PPM.toFloat()
        val tileLeft = floor(zone.getX() / ppm).toInt() - ShelterField.MARGIN_TILES_X
        val tileRight = ceil(zone.getMaxX() / ppm).toInt() + ShelterField.MARGIN_TILES_X
        val tileBottom = floor(zone.getY() / ppm).toInt() - ShelterField.MARGIN_TILES_Y
        val tileTop = ceil(zone.getMaxY() / ppm).toInt() + ShelterField.MARGIN_TILES_Y
        val tilesWide = tileRight - tileLeft
        val tilesHigh = tileTop - tileBottom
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
        val pockets = field.pocketBounds
        for (i in 0 until pockets.size) addPocket(pockets[i])
        clearLipsOutsideOpen()

        val lees = field.leeBounds
        for (i in 0 until lees.size) rasterize(lees[i], POCKET, onlyOver = OPEN)
        val exposed = field.exposedBounds
        for (i in 0 until exposed.size) rasterize(exposed[i], OPEN, onlyOver = POCKET)

        buildShelterLevels()
        buildStripClip(pockets)
        buildSheetRows()
    }

    fun kindAtWorld(worldX: Float, worldY: Float): Byte {
        val x = floor(worldX / GAME_PX_PER_NES_PX).toInt() - left
        val y = top - 1 - floor(worldY / GAME_PX_PER_NES_PX).toInt()
        if (x < 0 || x >= width || y < 0 || y >= height) return OPEN
        return kinds[y * width + x]
    }

    fun isBlockAtWorld(worldX: Float, worldY: Float): Boolean {
        val kind = kindAtWorld(worldX, worldY)
        return kind == BLOCK || kind == BLOCK_EDGE
    }

    fun floorTopBelow(worldX: Float, fromWorldY: Float, depth: Float): Float {
        val x = floor(worldX / GAME_PX_PER_NES_PX).toInt() - left
        if (x < 0 || x >= width) return Float.NaN
        val first = max(top - 1 - floor(fromWorldY / GAME_PX_PER_NES_PX).toInt(), 0)
        val last = min(first + ceil(depth / GAME_PX_PER_NES_PX).toInt(), height - 1)
        for (y in first..last) {
            val kind = kinds[y * width + x]
            if (kind != BLOCK && kind != BLOCK_EDGE) continue
            if (y == first) return Float.NaN
            return (top - y) * GAME_PX_PER_NES_PX
        }
        return Float.NaN
    }

    private fun buildStripClip(pockets: OwnedArray<GameRectangle>) {
        for (i in 0 until width * height) {
            val inBand = kinds[i] == POCKET && (shelterLevels[i].toInt() and 0xFF) < FULL_FACTOR
            stripClip[i] = if (kinds[i] == OPEN || inBand) STRIPS_ON else STRIPS_OFF
        }
        for (i in 0 until pockets.size) addRaggedPocketEnd(pockets[i])
        val zoneTopRow = top - ceil(zoneTop).toInt()
        val zoneBottomRow = top - floor(zoneBottom).toInt()
        for (y in 0 until height) {
            val row = y * width
            if (y < zoneTopRow || y >= zoneBottomRow) {
                stripClip.fill(STRIPS_OFF, row, row + width)
                continue
            }
            val band = Math.floorDiv(top - y, BAND_ROWS)
            val inset = ZONE_STRIP_INSET + Math.floorMod(band * 37, ZONE_RAGGED_STEPS) * ZONE_RAGGED_STEP
            val first = (ceil(zoneLeft).toInt() + inset - left).coerceIn(0, width)
            val last = (floor(zoneRight).toInt() - inset - left).coerceIn(0, width)
            for (x in 0 until width) if (x < first || x >= last) stripClip[row + x] = STRIPS_OFF
        }
    }

    private fun addRaggedPocketEnd(pocket: GameRectangle) {
        val pocketLeft = (pocket.getX() / GAME_PX_PER_NES_PX).roundToInt() - left
        val pocketRight = (pocket.getMaxX() / GAME_PX_PER_NES_PX).roundToInt() - left
        val rockTop = top - (pocket.getMaxY() / GAME_PX_PER_NES_PX).roundToInt()
        val floor = top - (pocket.getY() / GAME_PX_PER_NES_PX).roundToInt()
        val leeWidth = pocketRight - pocketLeft
        val face = if (wind == Facing.RIGHT) width - pocketLeft else pocketRight
        val boundaryRow = ceil(rockTop + boundary(leeWidth.toFloat(), (floor - rockTop).toFloat())).toInt()
        for (y in max(boundaryRow, 0) until min(floor, height)) {
            val band = Math.floorDiv(top - y, BAND_ROWS)
            val extra = Math.floorMod(band * 53 + face + left, POCKET_RAGGED_STEPS) * POCKET_RAGGED_STEP
            val farEnd = face - leeWidth
            for (u in max(farEnd - extra, 0) until min(farEnd, width)) stripClip[y * width + windX(u)] = STRIPS_OFF
        }
    }

    private fun buildSheetRows() {
        sheetRows.fill(NO_SHEET, 0, width * height)
        val sheetHeight = StormStripArt.SHEET_HEIGHT
        for (y in 1 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (!isBlockKind(kinds[row + x]) || isBlockKind(kinds[row - width + x])) continue
                for (r in 0 until sheetHeight) {
                    val sheetY = y - sheetHeight + r
                    if (sheetY < 0) continue
                    val i = sheetY * width + x
                    if (kinds[i] == OPEN) sheetRows[i] = (r + 1).toByte()
                }
            }
        }
    }

    private fun isBlockKind(kind: Byte) = kind == BLOCK || kind == BLOCK_EDGE

    /**
     * Render only: a POCKET cell within [SHELTER_BAND_PX] of open air gets less than full shelter, and an open cell
     * near a pocket gets some. [ShelterField] alone decides who is sheltered.
     */
    private fun buildShelterLevels() {
        val cells = width * height
        val full = FULL_FACTOR.toByte()
        for (i in 0 until cells) shelterLevels[i] = if (kinds[i] == POCKET) full else 0
        measureShelterDistances(intoPockets = true)
        for (i in 0 until cells) {
            if (kinds[i] != POCKET) continue
            shelterLevels[i] = shelterLevelAt(signedDistance = shelterDistances[i].toFloat() / CHAMFER_STRAIGHT - 0.5f)
        }
        measureShelterDistances(intoPockets = false)
        for (i in 0 until cells) {
            if (!isOpenAir(i)) continue
            shelterLevels[i] = shelterLevelAt(signedDistance = 0.5f - shelterDistances[i].toFloat() / CHAMFER_STRAIGHT)
        }
    }

    private fun shelterLevelAt(signedDistance: Float): Byte {
        val level = (0.5f + signedDistance / (2f * SHELTER_BAND_PX)).coerceIn(0f, 1f)
        return (level * FULL_FACTOR).roundToInt().toByte()
    }

    private fun isOpenAir(i: Int) = kinds[i] == OPEN && (factors[i].toInt() and 0xFF) == FULL_FACTOR

    private fun isShelterSource(i: Int, intoPockets: Boolean) = if (intoPockets) isOpenAir(i) else kinds[i] == POCKET

    private fun isShelterPath(i: Int, intoPockets: Boolean) = if (intoPockets) kinds[i] == POCKET else isOpenAir(i)

    private fun measureShelterDistances(intoPockets: Boolean) {
        for (i in 0 until width * height)
            shelterDistances[i] = if (isShelterSource(i = i, intoPockets = intoPockets)) 0 else FAR_DISTANCE
        for (y in 0 until height) for (x in 0 until width) {
            val i = y * width + x
            if (!isShelterPath(i = i, intoPockets = intoPockets)) continue
            var distance = shelterDistances[i]
            if (x > 0) distance = min(distance, shelterDistances[i - 1] + CHAMFER_STRAIGHT)
            if (y > 0) {
                val above = i - width
                distance = min(distance, shelterDistances[above] + CHAMFER_STRAIGHT)
                if (x > 0) distance = min(distance, shelterDistances[above - 1] + CHAMFER_DIAGONAL)
                if (x < width - 1) distance = min(distance, shelterDistances[above + 1] + CHAMFER_DIAGONAL)
            }
            shelterDistances[i] = distance
        }
        for (y in height - 1 downTo 0) for (x in width - 1 downTo 0) {
            val i = y * width + x
            if (!isShelterPath(i = i, intoPockets = intoPockets)) continue
            var distance = shelterDistances[i]
            if (x < width - 1) distance = min(distance, shelterDistances[i + 1] + CHAMFER_STRAIGHT)
            if (y < height - 1) {
                val below = i + width
                distance = min(distance, shelterDistances[below] + CHAMFER_STRAIGHT)
                if (x < width - 1) distance = min(distance, shelterDistances[below + 1] + CHAMFER_DIAGONAL)
                if (x > 0) distance = min(distance, shelterDistances[below - 1] + CHAMFER_DIAGONAL)
            }
            shelterDistances[i] = distance
        }
    }

    private fun ensureCapacity() {
        val pixels = width * height
        if (kinds.size < pixels) {
            kinds = ByteArray(pixels)
            factors = ByteArray(pixels)
            lips = ByteArray(pixels)
            openNear = ByteArray(pixels)
            stripClip = ByteArray(pixels)
            sheetRows = ByteArray(pixels)
            shelterLevels = ByteArray(pixels)
            shelterDistances = IntArray(pixels)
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

    private fun windX(x: Int) = if (wind == Facing.RIGHT) width - 1 - x else x

    private fun addPocket(pocket: GameRectangle) {
        val pocketLeft = (pocket.getX() / GAME_PX_PER_NES_PX).roundToInt() - left
        val pocketRight = (pocket.getMaxX() / GAME_PX_PER_NES_PX).roundToInt() - left
        addPocket(
            face = if (wind == Facing.RIGHT) width - pocketLeft else pocketRight,
            rockTop = top - (pocket.getMaxY() / GAME_PX_PER_NES_PX).roundToInt(),
            floor = top - (pocket.getY() / GAME_PX_PER_NES_PX).roundToInt(),
            leeWidth = pocketRight - pocketLeft
        )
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
