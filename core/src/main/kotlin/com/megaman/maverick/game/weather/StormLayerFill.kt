package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.drawables.pixels.BayerThresholds
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class StormLayerFill {

    companion object {
        const val WIDTH = 256
        const val HEIGHT = 224
        const val SHINE_WIDTH = 128
        const val SHINE_HEIGHT = 64
        const val SHINE_X = 86
        const val SHINE_Y = 66

        const val LIGHT = 0xFCE0A8FF.toInt()
        const val MID = 0xFCA044FF.toInt()
        const val DARK = 0xE45C10FF.toInt()
        const val CLEAR = 0

        const val EDGE = 28f
        const val RAMP = 80f
        /** Both terms of each band are at most its amplitude. Allow a pixel beyond 30 * 2 * (0.25 + 0.15 + 0.10). */
        private const val MAX_FINGERS = 31f
        private const val VEIL_IN_LEAD = 18f
        private const val VEIL_IN_BACK = 30f
        private const val VEIL_OUT_LEAD = 12f
        private const val VEIL_OUT_BACK = 22f
        private const val VEIL_MIN_DEPTH = 8f
        private const val FRONT_LEAD = 18f
        private const val FRONT_BACK = 72f
        private const val FRONT_MIN_DEPTH = 6f
        private const val LAG_CONTRAST = 1.5f
        private const val STREAK_CONTRAST = 2.2f
        const val VEIL_IN_SPEED = 272f
        const val VEIL_OUT_SPEED = 320f
        const val SUN_X = 150.5f
        const val SUN_Y = 130f
        const val SUN_SHINE_CORE = 24f
        const val SUN_CORE = 27f
        const val SUN_RIM = 30f
        const val SUN_HALO = 58f
        const val SUN_CAP = 0.8f
        const val SHINE_MIN_DENSITY = SUN_CAP * 0.999f

        const val FRONT_IN = 1.25f
        const val FRONT_SPEED = 480f
        const val FRONT_ENVELOPE = 48f
        const val FRONT_BANK = 96f
        const val TAIL_LEAD = 40f
        const val CLOUD_SPEED = 160f
        const val SURGE_SPEED = 224f
        const val SURGE_LENGTH = 224f
        const val SURGE_OFFSET = 47f
        const val SURGE_EDGE = 0.10f
        const val SURGE_TAIL = 0.42f

        fun veilTailAt(tailTime: Float) = WIDTH + EDGE + RAMP - VEIL_OUT_SPEED * tailTime
        const val BASE = 0.38f
        const val PEAK = 0.85f
        const val BLOCK_FACTOR = 0.6f
        const val BLOCK_CAP = 0.15f
        const val LIP_DENSITY = 0.8f
        const val LIP_LIGHT = 0.42f
        const val LIP_MID = 0.05f
        const val ZONE_RAMP = 24f
        private const val CACHED_ACTORS = 16
        const val ACTOR_Y_SCALE = 0.8f
        const val LIP_ENVELOPE_SCALE = 1.5f

        const val FAR_SPEED = 100f
        const val MID_SPEED = 200f
        const val NEAR_SPEED = 350f
        const val GUST_SPEED = 450f
        const val GRIT_SPEED = 550f
        const val GRIT_FALL_SPEED = 70f
        const val SHEET_SPEED = 290f
        const val FAR_LEAD = 40f
        const val MID_LEAD = 64f
        const val NEAR_LEAD = -28f
        const val DUST_STRIP_TAIL_LEAD = 20f
        const val SPAN_JITTER = 8
        const val BAND_ROWS = 8
        const val MAX_COLUMNS_PER_ROW = 16
        private const val STRIP_COUNT = 5
        private const val FAR_STRIP = 0
        private const val MID_STRIP = 1
        private const val NEAR_STRIP = 2
        private const val GUST_STRIP = 3
        private const val GRIT_STRIP = 4
        private const val BANDS = HEIGHT / BAND_ROWS
        private const val NO_END = 1_000_000
        private const val STRIP_MASK = StormStripArt.STRIP_WIDTH - 1
        private const val SHEET_MASK = StormStripArt.SHEET_WIDTH - 1
        private val SPAN_ENDS = IntArray(STRIP_COUNT * 2 * BANDS) { i ->
            val hash = ((i + 1) * 1103515245 + 12345) ushr 16 and 0x7FFF
            hash % (2 * SPAN_JITTER + 1) - SPAN_JITTER
        }

        private const val STREAK_ROWS = 2
        private val ROW_STREAK = FloatArray(HEIGHT) { y ->
            val hash = ((y / STREAK_ROWS + 1) * 1103515245 + 12345) ushr 16 and 0x7FFF
            hash / 0x7FFF.toFloat() * 2f - 1f
        }

        private const val SINE_SIZE = 4096
        private const val SINE_MASK = SINE_SIZE - 1
        private const val SINE_SCALE = (SINE_SIZE / (2.0 * PI)).toFloat()
        private val SINE = FloatArray(SINE_SIZE) { sin(it * 2.0 * PI / SINE_SIZE).toFloat() }
        private val CREST_ROWS = floatArrayOf(0.15f, 0.85f, 0.45f, 0.65f)
        private val SUN_DISTANCE = FloatArray(SHINE_WIDTH * SHINE_HEIGHT) { i ->
            val x = SHINE_X + i % SHINE_WIDTH
            val y = SHINE_Y + i / SHINE_WIDTH
            if (y >= SUN_Y) Float.MAX_VALUE
            else sqrt((x - SUN_X) * (x - SUN_X) + (y - SUN_Y) * (y - SUN_Y))
        }

        private const val QUARTER_TURN = SINE_SIZE / 4f
        private const val INV_FRONT_BANK = 1f / FRONT_BANK
        private const val INV_SURGE_LENGTH = 1f / SURGE_LENGTH
        private const val INV_SURGE_EDGE = 1f / SURGE_EDGE
        private const val INV_SURGE_TAIL = 1f / SURGE_TAIL
        private const val INV_HALO = 1f / (SUN_HALO - SUN_RIM)
        private const val INV_FULL_FACTOR = 1f / StormRoomMap.FULL_FACTOR
        private const val INV_ZONE_RAMP = 1f / ZONE_RAMP

        private fun sine(radians: Float) = SINE[(radians * SINE_SCALE).toInt() and SINE_MASK]

        private fun cosine(radians: Float) = SINE[(radians * SINE_SCALE + QUARTER_TURN).toInt() and SINE_MASK]

        private fun clamp01(value: Float) = if (value < 0f) 0f else if (value > 1f) 1f else value
    }

    private class SeparableWave {
        val rowSin = FloatArray(HEIGHT)
        val rowCos = FloatArray(HEIGHT)
        val columnSin = FloatArray(WIDTH)
        val columnCos = FloatArray(WIDTH)

        fun setRow(y: Int, radians: Float) {
            rowSin[y] = sine(radians)
            rowCos[y] = cosine(radians)
        }

        fun setColumn(x: Int, amplitude: Float, radians: Float) {
            columnSin[x] = amplitude * sine(radians)
            columnCos[x] = amplitude * cosine(radians)
        }
    }

    var veilVisible = false
        private set
    var frontVisible = false
        private set

    private val bayer8 = BayerThresholds.EIGHT
    private val bayer4 = BayerThresholds.FOUR
    private val bayer2 = BayerThresholds.TWO

    private val band1 = SeparableWave()
    private val band2 = SeparableWave()
    private val band3 = SeparableWave()
    private val cloud1 = SeparableWave()
    private val cloud2 = SeparableWave()
    private val cloud3 = SeparableWave()

    private val formulaX = FloatArray(WIDTH)
    private val formulaColumn = IntArray(WIDTH)
    private val columnMask = BooleanArray(WIDTH)
    private val spanLow = IntArray(STRIP_COUNT)
    private val spanHigh = IntArray(STRIP_COUNT)
    private val baseLow = FloatArray(STRIP_COUNT)
    private val baseHigh = FloatArray(STRIP_COUNT)
    private val mapColumn = IntArray(WIDTH)
    private val zoneColumn = FloatArray(WIDTH)
    private val lipPhase = FloatArray(WIDTH)

    private val mapRow = IntArray(HEIGHT)
    private val zoneRow = BooleanArray(HEIGHT)
    private val glow = FloatArray(HEIGHT)
    private val low = FloatArray(HEIGHT)
    private val edgeIn = FloatArray(HEIGHT)
    private val edgeOut = FloatArray(HEIGHT)
    private val edgeFront = FloatArray(HEIGHT)
    private val edgeTail = FloatArray(HEIGHT)
    private val inverseDepthIn = FloatArray(HEIGHT)
    private val inverseDepthOut = FloatArray(HEIGHT)
    private val inverseDepthFront = FloatArray(HEIGHT)
    private val inverseDepthTail = FloatArray(HEIGHT)
    private val wobble = FloatArray(HEIGHT)
    private val crest = FloatArray(WIDTH * 4)

    private val actorCap = FloatArray(WIDTH * HEIGHT) { PEAK }
    private val previousActors = StormActorCaps(CACHED_ACTORS)
    private var actorMaskValid = true

    init {
        for (y in 0 until 4) for (x in 0 until WIDTH)
            crest[y * WIDTH + x] = CREST_ROWS[y] + 0.12f * (((x / 4 + y / 2) % 2) - 0.5f)
    }

    private var veilFront = 0f
    private var tailOn = false
    private var veilTail = 0f
    private var dustFront = 0f
    private var surgeShift = 0f
    private var kinds = ByteArray(0)
    private var factors = ByteArray(0)
    private var lips = ByteArray(0)
    private var stripClip = ByteArray(0)
    private var sheetRows = ByteArray(0)
    private var shelterLevels = ByteArray(0)
    private var mapWidth = 0
    private var mirrored = false
    private var fillViewLeft = 0
    private var columns: StormColumns? = null
    private var art: StormStripArt? = null
    private var farOffset = 0
    private var midOffset = 0
    private var nearOffset = 0
    private var gustOffset = 0
    private var gritOffset = 0
    private var gritFall = 0
    private var sheetOffset = 0

    fun fill(
        time: StormLookTime,
        map: StormRoomMap,
        viewLeft: Int,
        viewTop: Int,
        actors: StormActorCaps,
        columns: StormColumns,
        art: StormStripArt,
        pixels: StormLayerPixels,
        sunlightEnabled: Boolean = true
    ) {
        veilVisible = time.visible
        frontVisible = time.visible && time.frontTime > FRONT_IN
        if (!veilVisible) return

        val motion = time.motionTime
        veilFront = WIDTH + EDGE - VEIL_IN_SPEED * time.frontTime
        tailOn = time.tailTime > 0f
        veilTail = veilTailAt(time.tailTime)
        dustFront = WIDTH + EDGE - FRONT_SPEED * (time.frontTime - FRONT_IN)
        surgeShift = SURGE_SPEED * motion + SURGE_OFFSET

        prepareColumns(map, viewLeft, motion)
        prepareRows(map, viewTop, motion)
        if (frontVisible) prepareActorCaps(actors)

        kinds = map.kinds
        factors = map.factors
        lips = map.lips
        stripClip = map.stripClip
        sheetRows = map.sheetRows
        shelterLevels = map.shelterLevels
        mapWidth = map.width
        fillViewLeft = viewLeft
        this.columns = columns
        this.art = art
        prepareStrips(motion)

        val veil = pixels.veil
        val shine = pixels.shine
        val backStrips = pixels.backStrips
        val front = pixels.front
        val frontStrips = pixels.frontStrips
        for (y in 0 until HEIGHT) {
            fillVeilRow(y, veil, shine, sunlightEnabled)
            prepareColumnRow(y)
            fillStripRow(y, backStrips, frontStrips)
            if (frontVisible) fillFrontRow(y, front)
        }
        this.columns = null
        this.art = null
    }

    private fun prepareStrips(motion: Float) {
        farOffset = floor(FAR_SPEED * motion).toInt()
        midOffset = floor(MID_SPEED * motion).toInt()
        nearOffset = floor(NEAR_SPEED * motion).toInt()
        gustOffset = floor(GUST_SPEED * motion).toInt()
        gritOffset = floor(GRIT_SPEED * motion).toInt()
        gritFall = floor(GRIT_FALL_SPEED * motion).toInt()
        sheetOffset = floor(SHEET_SPEED * motion).toInt()
        val noEnd = NO_END.toFloat()
        setSpan(FAR_STRIP, veilFront + FAR_LEAD, if (tailOn) veilTail - FAR_LEAD else noEnd)
        setSpan(MID_STRIP, veilFront + MID_LEAD, if (tailOn) veilTail - MID_LEAD else noEnd)
        setSpan(NEAR_STRIP, veilFront + NEAR_LEAD, if (tailOn) veilTail - NEAR_LEAD else noEnd)
        val dustHigh = if (tailOn) veilTail - DUST_STRIP_TAIL_LEAD else noEnd
        if (frontVisible) {
            setSpan(GUST_STRIP, dustFront, dustHigh)
            setSpan(GRIT_STRIP, dustFront, dustHigh)
        } else {
            setSpan(GUST_STRIP, noEnd, -noEnd)
            setSpan(GRIT_STRIP, noEnd, -noEnd)
        }
    }

    private fun setSpan(strip: Int, low: Float, high: Float) {
        baseLow[strip] = low
        baseHigh[strip] = high
    }

    private fun prepareColumnRow(y: Int) {
        val columns = columns!!
        columnMask.fill(false)
        var count = 0
        for (c in 0 until columns.size) {
            if (y < columns.top(c) || y >= columns.bottom(c)) continue
            val left = columns.left(c).coerceAtLeast(0)
            val right = columns.right(c).coerceAtMost(WIDTH)
            if (left < right) java.util.Arrays.fill(columnMask, left, right, true)
            count++
            if (count == MAX_COLUMNS_PER_ROW) break
        }
    }

    private fun fillStripRow(y: Int, backStrips: IntArray, frontStrips: IntArray) {
        val art = art!!
        val row = y * WIDTH
        val rowBase = mapRow[y]
        val band = y / BAND_ROWS
        for (s in 0 until STRIP_COUNT) {
            val jitter = (s * BANDS + band) * 2
            spanLow[s] = floor(baseLow[s]).toInt() + SPAN_ENDS[jitter]
            spanHigh[s] = floor(baseHigh[s]).toInt() + SPAN_ENDS[jitter + 1]
        }
        val stripRow = (y % StormStripArt.STRIP_HEIGHT) * StormStripArt.STRIP_WIDTH
        val gritRow = Math.floorMod(y - gritFall, StormStripArt.STRIP_HEIGHT) * StormStripArt.STRIP_WIDTH
        val farLow = spanLow[FAR_STRIP]
        val farHigh = spanHigh[FAR_STRIP]
        val midLow = spanLow[MID_STRIP]
        val midHigh = spanHigh[MID_STRIP]
        val nearLow = spanLow[NEAR_STRIP]
        val nearHigh = spanHigh[NEAR_STRIP]
        val dustLow = spanLow[GUST_STRIP]
        val dustHigh = spanHigh[GUST_STRIP]
        val gritLow = spanLow[GRIT_STRIP]
        val gritHigh = spanHigh[GRIT_STRIP]

        val first = minOf(minOf(farLow, midLow, nearLow), dustLow, gritLow).coerceIn(0, WIDTH)
        val end = maxOf(maxOf(farHigh, midHigh, nearHigh), dustHigh, gritHigh).coerceIn(0, WIDTH)
        val left = if (mirrored) WIDTH - end else first
        val right = if (mirrored) WIDTH - first else end
        if (left > 0 || right < WIDTH || rowBase < 0) {
            java.util.Arrays.fill(backStrips, row, row + WIDTH, CLEAR)
            java.util.Arrays.fill(frontStrips, row, row + WIDTH, CLEAR)
            if (rowBase < 0) return
        }
        for (x in left until right) {
            val i = row + x
            val mapIndex = mapIndex(rowBase, x)
            if (mapIndex < 0 || stripClip[mapIndex] != StormRoomMap.STRIPS_ON ||
                isSheltered(
                    mapIndex = mapIndex,
                    rowBase = rowBase,
                    x = x
                )
            ) {
                backStrips[i] = CLEAR
                frontStrips[i] = CLEAR
                continue
            }
            val fx = formulaColumn[x]

            var back = CLEAR
            if (fx >= midLow && fx < midHigh) back = art.mid[stripRow + ((fx + midOffset) and STRIP_MASK)]
            if (back == CLEAR && fx >= farLow && fx < farHigh)
                back = art.far[stripRow + ((fx + farOffset) and STRIP_MASK)]
            backStrips[i] = back

            var strip = CLEAR
            if (!columnMask[x]) {
                if (fx >= gritLow && fx < gritHigh) strip = art.grit[gritRow + ((fx + gritOffset) and STRIP_MASK)]
                val inDust = fx >= dustLow && fx < dustHigh
                if (strip == CLEAR && inDust) strip = art.gust[stripRow + ((fx + gustOffset) and STRIP_MASK)]
                if (strip == CLEAR && fx >= nearLow && fx < nearHigh)
                    strip = art.near[stripRow + ((fx + nearOffset) and STRIP_MASK)]
                val sheetRow = sheetRows[mapIndex].toInt()
                if (strip == CLEAR && inDust && sheetRow > 0) {
                    val worldX = fillViewLeft + x
                    val along = if (mirrored) -worldX - 1 else worldX
                    strip = art.sandSheet[(sheetRow - 1) * StormStripArt.SHEET_WIDTH +
                        ((along + sheetOffset) and SHEET_MASK)]
                }
            }
            frontStrips[i] = strip
        }
    }

    /**
     * Indexes the Bayer matrix by map cell, not by screen px, so the band does not swim on a scroll. It stays aligned
     * across rooms only while the map's left and top are whole tiles (multiples of 8 NES px).
     */
    private fun isSheltered(mapIndex: Int, rowBase: Int, x: Int): Boolean {
        if (mapIndex < 0) return false
        val level = (shelterLevels[mapIndex].toInt() and 0xFF) * INV_FULL_FACTOR
        return level > bayer8[(rowBase and 7) * 8 + (mapColumn[x] and 7)]
    }

    private fun mapIndex(rowBase: Int, x: Int): Int {
        val column = mapColumn[x]
        return if (rowBase >= 0 && column >= 0) rowBase * mapWidth + column else -1
    }

    private fun fillVeilRow(y: Int, veil: IntArray, shine: IntArray, sunlightEnabled: Boolean) {
        val row = y * WIDTH
        val rowBase = mapRow[y]
        val y8 = (y and 7) * 8
        val y4 = ((y - 1) and 3) * 4
        val y2 = (y and 1) * 2
        val inShineRows = y >= SHINE_Y && y < SHINE_Y + SHINE_HEIGHT
        val glowRow = glow[y]
        val edgeInRow = edgeIn[y]
        val edgeOutRow = edgeOut[y]
        val inverseDepthInRow = inverseDepthIn[y]
        val inverseDepthOutRow = inverseDepthOut[y]
        val first = floor(veilFront - edgeInRow - MAX_FINGERS).toInt().coerceIn(0, WIDTH)
        val end = if (tailOn) (veilTail + edgeOutRow + MAX_FINGERS + 1f).toInt().coerceIn(0, WIDTH) else WIDTH
        val left = if (mirrored) WIDTH - end else first
        val right = if (mirrored) WIDTH - first else end
        if (left > 0 || right < WIDTH) {
            java.util.Arrays.fill(veil, row, row + WIDTH, CLEAR)
            if (inShineRows) {
                val start = (y - SHINE_Y) * SHINE_WIDTH
                java.util.Arrays.fill(shine, start, start + SHINE_WIDTH, CLEAR)
            }
        }
        val opaqueRow = !inShineRows && veilFront + RAMP + VEIL_IN_BACK + MAX_FINGERS <= 0f && !tailOn
        val b1s = band1.rowSin[y]
        val b1c = band1.rowCos[y]
        val b2s = band2.rowSin[y]
        val b2c = band2.rowCos[y]
        val b3s = band3.rowSin[y]
        val b3c = band3.rowCos[y]

        for (x in left until right) {
            val i = row + x
            val fx = formulaX[x]
            val mapIndex = mapIndex(rowBase, x)
            val kind = if (mapIndex >= 0) kinds[mapIndex] else StormRoomMap.OPEN
            val sheltered = isSheltered(
                mapIndex = mapIndex,
                rowBase = rowBase,
                x = x
            )

            val band = 0.5f +
                b1s * band1.columnCos[x] + b1c * band1.columnSin[x] +
                b2s * band2.columnCos[x] + b2c * band2.columnSin[x] +
                b3s * band3.columnCos[x] + b3c * band3.columnSin[x]
            val tone = bayer4[y4 + ((x - 2) and 3)]
            if (opaqueRow) {
                val bright = clamp01(glowRow + 0.7f * (band - 0.5f))
                veil[i] = if (sheltered || 1f - bright > tone) DARK else MID
                continue
            }
            val fingers = 30f * (band - 0.5f)
            var density = clamp01((fx - veilFront + edgeInRow + fingers) * inverseDepthInRow)
            if (tailOn) density = min(density, clamp01((veilTail - fx + edgeOutRow + fingers) * inverseDepthOutRow))

            var sunDistance = Float.MAX_VALUE
            var shineIndex = -1
            var halo = 0f
            if (inShineRows && x >= SHINE_X && x < SHINE_X + SHINE_WIDTH) {
                shineIndex = (y - SHINE_Y) * SHINE_WIDTH + (x - SHINE_X)
                if (sunlightEnabled) sunDistance = SUN_DISTANCE[shineIndex]
                if (sunDistance <= SUN_CORE) density = min(density, SUN_CAP)
                if (sunDistance != Float.MAX_VALUE) halo = clamp01(1f - (sunDistance - SUN_RIM) * INV_HALO)
            }

            val veilOn = density > bayer8[y8 + (x and 7)]
            if (!veilOn) veil[i] = CLEAR
            else {
                val bright = clamp01(glowRow + 0.7f * (band - 0.5f))
                val dark = (1f - bright) * clamp01(1.5f * density - 0.3f) * clamp01(1f - 1.6f * halo)
                veil[i] = when {
                    sheltered -> DARK
                    sunDistance <= SUN_RIM -> LIGHT
                    halo > 0f && halo * halo > tone -> LIGHT
                    dark > tone -> DARK
                    else -> MID
                }
            }

            if (shineIndex >= 0) {
                val amount = when {
                    sunDistance <= SUN_SHINE_CORE -> 0.75f
                    sunDistance <= SUN_RIM -> 0.5f
                    else -> 0.5f * halo * halo
                }
                val overBlock = kind == StormRoomMap.BLOCK || kind == StormRoomMap.BLOCK_EDGE
                shine[shineIndex] = if (veilOn && !overBlock && density >= SHINE_MIN_DENSITY &&
                    amount > bayer2[y2 + (x and 1)]
                ) LIGHT else CLEAR
            }
        }
    }

    private fun fillFrontRow(y: Int, front: IntArray) {
        val row = y * WIDTH
        val rowBase = mapRow[y]
        val inZoneRow = zoneRow[y]
        val y8 = (y and 7) * 8
        val y4 = ((y - 1) and 3) * 4
        val crestRow = (y and 3) * WIDTH
        val edgeFrontRow = edgeFront[y]
        val inverseDepthFrontRow = inverseDepthFront[y]
        val c1s = cloud1.rowSin[y]
        val c1c = cloud1.rowCos[y]
        val c2s = cloud2.rowSin[y]
        val c2c = cloud2.rowCos[y]
        val c3s = cloud3.rowSin[y]
        val c3c = cloud3.rowCos[y]

        java.util.Arrays.fill(front, row, row + WIDTH, CLEAR)
        if (!inZoneRow || rowBase < 0) return
        for (x in 0 until WIDTH) {
            val i = row + x
            val zone = zoneColumn[x]
            if (zone <= 0f || columnMask[x]) continue
            val fx = formulaX[x]
            val behindFront = fx - dustFront + edgeFrontRow
            if (behindFront <= 0f) continue
            var envelope = clamp01(behindFront * inverseDepthFrontRow)
            if (tailOn) {
                envelope = min(envelope, clamp01((veilTail - TAIL_LEAD - fx + edgeTail[y]) * inverseDepthTail[y]))
                if (envelope <= 0f) continue
            }
            val mapIndex = mapIndex(rowBase, x)
            if (mapIndex < 0) continue
            val kind = kinds[mapIndex]
            val threshold = bayer8[y8 + (x and 7)]
            val sheltered = isSheltered(
                mapIndex = mapIndex,
                rowBase = rowBase,
                x = x
            )
            if (actorCap[i] <= threshold || kind == StormRoomMap.BLOCK_EDGE ||
                (kind == StormRoomMap.BLOCK && threshold >= BLOCK_CAP) ||
                (sheltered && lips[mapIndex] <= 0)
            ) continue

            val cloud = clamp01(
                0.5f + c1s * cloud1.columnCos[x] + c1c * cloud1.columnSin[x] +
                    c2s * cloud2.columnCos[x] + c2c * cloud2.columnSin[x] +
                    c3s * cloud3.columnCos[x] + c3c * cloud3.columnSin[x]
            )
            var p = (fx + surgeShift + wobble[y]) * INV_SURGE_LENGTH
            p -= p.toInt()
            if (p < 0f) p += 1f
            var surge = if (p < SURGE_EDGE) p * INV_SURGE_EDGE
            else clamp01(1f - (p - SURGE_EDGE) * INV_SURGE_TAIL)
            surge = max(surge, clamp01(1f - behindFront * INV_FRONT_BANK))

            var dust = min(envelope * (BASE * cloud + surge * (0.2f + 0.8f * cloud)) * low[y], PEAK)
            val factor = when {
                sheltered -> 0f
                kind == StormRoomMap.OPEN || kind == StormRoomMap.POCKET ->
                    (factors[mapIndex].toInt() and 0xFF) * INV_FULL_FACTOR
                else -> BLOCK_FACTOR
            }
            dust *= factor * zone

            var lipDust = 0f
            val lip = lips[mapIndex].toInt()
            if (lip > 0 && zone >= 1f) {
                val distance = lip / StormRoomMap.LIP_STEPS
                lipDust = LIP_DENSITY * (1f - (distance - 1f) / StormRoomMap.LIP_PX) *
                    (0.6f + 0.4f * sine(lipPhase[x] + 0.9f * distance)) *
                    clamp01(envelope * LIP_ENVELOPE_SCALE)
                dust = max(dust, lipDust)
            }
            dust = min(dust, actorCap[i])
            if (dust <= threshold) continue
            val tone = bayer4[y4 + ((x - 2) and 3)]
            front[i] = when {
                kind == StormRoomMap.BLOCK -> MID
                lipDust > LIP_LIGHT -> LIGHT
                lipDust > LIP_MID -> MID
                clamp01(2.4f * (cloud - 0.66f)) > crest[crestRow + x] -> LIGHT
                clamp01(1.6f * dust - 0.55f) * (1.15f - cloud) > tone -> DARK
                else -> MID
            }
        }
    }

    private fun prepareColumns(map: StormRoomMap, viewLeft: Int, motion: Float) {
        mirrored = map.wind == Facing.RIGHT
        for (x in 0 until WIDTH) {
            val column = if (mirrored) WIDTH - 1 - x else x
            val fx = column.toFloat()
            formulaColumn[x] = column
            formulaX[x] = fx
            val mapX = viewLeft + x - map.left
            mapColumn[x] = if (mapX in 0 until map.width) mapX else -1
            val worldX = viewLeft + x + 0.5f
            zoneColumn[x] = clamp01((worldX - map.zoneLeft) * INV_ZONE_RAMP) *
                clamp01((map.zoneRight - worldX) * INV_ZONE_RAMP)
            band1.setColumn(x, 0.25f, 1.8f * sine(0.035f * (fx + 24f * motion)))
            band2.setColumn(x, 0.15f, 0.02f * (fx + 40f * motion) + 1.7f)
            band3.setColumn(x, 0.10f, 0.11f * (fx + 64f * motion))
            cloud1.setColumn(x, 0.27f, 0.040f * (fx + CLOUD_SPEED * motion))
            cloud2.setColumn(x, 0.16f, 0.021f * (fx + 220f * motion) + 1.1f)
            cloud3.setColumn(x, 0.10f, 0.19f * (fx + 260f * motion))
            lipPhase[x] = 0.33f * (fx + 300f * motion)
        }
    }

    private fun prepareRows(map: StormRoomMap, viewTop: Int, motion: Float) {
        for (y in 0 until HEIGHT) {
            val row = map.top - viewTop + y
            mapRow[y] = if (row in 0 until map.height) row else -1
            val worldY = viewTop - y - 0.5f
            zoneRow[y] = worldY >= map.zoneBottom && worldY <= map.zoneTop
            glow[y] = if (y < SUN_Y) 0.15f + 0.55f * (y / SUN_Y) * (y / SUN_Y) else 0.30f
            low[y] = 0.8f + 0.4f * y / HEIGHT
            setEdge(
                offsets = edgeIn,
                inverseDepths = inverseDepthIn,
                y = y,
                motion = motion,
                phase = 0f,
                ramp = RAMP,
                lead = VEIL_IN_LEAD,
                back = VEIL_IN_BACK,
                minDepth = VEIL_MIN_DEPTH
            )
            setEdge(
                offsets = edgeOut,
                inverseDepths = inverseDepthOut,
                y = y,
                motion = motion,
                phase = 1.3f,
                ramp = RAMP,
                lead = VEIL_OUT_LEAD,
                back = VEIL_OUT_BACK,
                minDepth = VEIL_MIN_DEPTH
            )
            setEdge(
                offsets = edgeFront,
                inverseDepths = inverseDepthFront,
                y = y,
                motion = motion,
                phase = 0.6f,
                ramp = FRONT_ENVELOPE,
                lead = FRONT_LEAD,
                back = FRONT_BACK,
                minDepth = FRONT_MIN_DEPTH
            )
            setEdge(
                offsets = edgeTail,
                inverseDepths = inverseDepthTail,
                y = y,
                motion = motion,
                phase = 2.1f,
                ramp = RAMP,
                lead = VEIL_OUT_LEAD,
                back = VEIL_OUT_BACK,
                minDepth = VEIL_MIN_DEPTH
            )
            wobble[y] = 14f * sine(0.05f * y + 2f * motion) + 6f * sine(0.17f * y - 3.1f * motion)
            band1.setRow(y, 0.21f * y)
            band2.setRow(y, 0.47f * y)
            band3.setRow(y, 0.9f * y)
            cloud1.setRow(y, 2f * sine(0.031f * y + 0.7f + 0.5f * motion))
            cloud2.setRow(y, 0.083f * y)
            cloud3.setRow(y, 0.33f * y)
        }
    }

    /**
     * Keeps each row inside a timing envelope: its first grain at most [lead] ahead of the front line and its full
     * density at most [ramp] + [back] behind it. The veil leads and backs are measured so that the veil covers the
     * view before the gust starts (frontTime [StormLookTime.ART_TELEGRAPH]) and clears it by
     * [StormLookTime.TAIL_DURATION], with no veil on the first telegraph frame and no hole on the first tail frame;
     * a larger lead or back breaks one of these.
     */
    private fun setEdge(
        offsets: FloatArray,
        inverseDepths: FloatArray,
        y: Int,
        motion: Float,
        phase: Float,
        ramp: Float,
        lead: Float,
        back: Float,
        minDepth: Float
    ) {
        val maxDepth = ramp + lead + back
        val wave = 0.75f * sine(0.1f * y + 0.7f * motion + phase) +
            0.25f * sine(0.23f * y - 1.1f * motion + 2f + phase)
        val lag = clamp01(0.5f + 0.5f * LAG_CONTRAST * wave)
        val mix = 0.65f * ROW_STREAK[y] + 0.35f * sine(0.07f * y + 0.4f * motion + phase)
        val streak = clamp01(0.5f + 0.5f * STREAK_CONTRAST * mix)
        val depth = minDepth + (maxDepth - minDepth) * streak
        offsets[y] = lead - lag * (maxDepth - depth)
        inverseDepths[y] = 1f / depth
    }

    private fun prepareActorCaps(actors: StormActorCaps) {
        if (actorMaskValid && previousActors.matches(actors)) return
        actorMaskValid = actors.size <= previousActors.capacity
        previousActors.clear()
        actorCap.fill(PEAK)
        for (a in 0 until actors.size) {
            val ax = actors.x(a)
            val ay = actors.y(a)
            val inner = actors.innerRadius(a)
            val outer = actors.outerRadius(a)
            val cap = actors.cap(a)
            if (actorMaskValid) previousActors.add(
                x = ax,
                y = ay,
                innerRadius = inner,
                outerRadius = outer,
                cap = cap
            )
            val reachY = outer / ACTOR_Y_SCALE
            val x0 = max(floor(ax - outer).toInt(), 0)
            val x1 = min(floor(ax + outer).toInt() + 1, WIDTH)
            val y0 = max(floor(ay - reachY).toInt(), 0)
            val y1 = min(floor(ay + reachY).toInt() + 1, HEIGHT)
            for (y in y0 until y1) {
                val dy = (y - ay) * ACTOR_Y_SCALE
                for (x in x0 until x1) {
                    val dx = x - ax
                    val squared = dx * dx + dy * dy
                    if (squared >= outer * outer) continue
                    val value = if (squared <= inner * inner) cap
                    else cap + (PEAK - cap) * (sqrt(squared) - inner) / (outer - inner)
                    val i = y * WIDTH + x
                    if (value < actorCap[i]) actorCap[i] = value
                }
            }
        }
    }
}
