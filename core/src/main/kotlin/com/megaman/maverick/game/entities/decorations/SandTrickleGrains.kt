package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.fly
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The grains of a [SandTrickle], in game px with y up; one grain is one NES px. Grains spawn at the source and fall
 * onto a pile of NES-px columns. The pile starts as a full cone and never grows: each landing knocks the top grain of a
 * local top near the landing out, and that grain falls through everything until it passes the cull line.
 */
class SandTrickleGrains(private val random: GameRandom) {

    companion object {
        const val COLORS = 3
        const val GRAIN_SIZE = StormRoomMap.GAME_PX_PER_NES_PX
        const val MAX_PILE_COLUMNS = 48
        const val MAX_PILE_HEIGHT = 16
        const val PILE_PEAK = 14
        const val FALLING_CAPACITY = 64
        const val KNOCKED_OUT_CAPACITY = 96
        const val GRAVITY = 30f * ConstVals.PPM
        const val TERMINAL_SPEED = 9f * ConstVals.PPM
        const val MIN_SPAWN_INTERVAL = 0.025f
        const val MAX_SPAWN_INTERVAL = 0.075f
        const val STREAM_HALF_WIDTH = 0.25f * ConstVals.PPM
        const val MAX_START_SPEED_PART = 0.2f
        const val MIN_KNOCKED_OUT_SPEED_X = 0.6f * ConstVals.PPM
        const val MAX_KNOCKED_OUT_SPEED_X = 1.2f * ConstVals.PPM
        const val KNOCK_OUT_REACH = 3
    }

    val falling = DebrisPieces(FALLING_CAPACITY)
    val knockedOut = DebrisPieces(KNOCKED_OUT_CAPACITY)
    var pileColumns = 0
        private set
    var pileLeft = 0f
        private set
    var pileBottom = 0f
        private set

    private val pileHeights = IntArray(MAX_PILE_COLUMNS)
    private val pileColors = ByteArray(MAX_PILE_COLUMNS * MAX_PILE_HEIGHT)
    private var pileTotal = 0
    private var startPileTotal = 0
    private var streamCenterX = 0f
    private var sourceY = 0f
    private var cullY = 0f
    private var timeToNextSpawn = 0f

    /**
     * @param pileColumns at most [MAX_PILE_COLUMNS]; the cone of [PILE_PEAK] is centred on the column under
     * [streamCenterX].
     */
    fun reset(
        streamCenterX: Float,
        sourceY: Float,
        pileLeft: Float,
        pileColumns: Int,
        pileBottom: Float,
        cullY: Float
    ) {
        require(pileColumns in 1..MAX_PILE_COLUMNS) { "pileColumns=$pileColumns is not in 1..$MAX_PILE_COLUMNS" }
        this.streamCenterX = streamCenterX
        this.sourceY = sourceY
        this.pileLeft = pileLeft
        this.pileColumns = pileColumns
        this.pileBottom = pileBottom
        this.cullY = cullY
        falling.clear()
        knockedOut.clear()
        timeToNextSpawn = 0f
        pileTotal = 0
        val centerColumn = columnAt(streamCenterX)
        for (column in 0 until pileColumns) {
            val height = max(0, PILE_PEAK - abs(column - centerColumn))
            pileHeights[column] = height
            for (row in 0 until height) pileColors[column * MAX_PILE_HEIGHT + row] = randomColor()
            pileTotal += height
        }
        startPileTotal = pileTotal
    }

    fun pileHeight(column: Int) = pileHeights[column]

    fun pileColor(column: Int, row: Int) = pileColors[column * MAX_PILE_HEIGHT + row].toInt()

    fun update(delta: Float) {
        timeToNextSpawn -= delta
        while (timeToNextSpawn <= 0f) {
            spawnGrain()
            timeToNextSpawn += random.nextFloat(MIN_SPAWN_INTERVAL, MAX_SPAWN_INTERVAL)
        }
        updateFalling(delta)
        updateKnockedOut(delta)
    }

    private fun spawnGrain() {
        if (falling.count == falling.capacity) return
        falling.add(
            x = random.nextFloat(streamCenterX - STREAM_HALF_WIDTH, streamCenterX + STREAM_HALF_WIDTH),
            y = sourceY,
            velocityX = 0f,
            velocityY = -random.nextFloat(0f, MAX_START_SPEED_PART) * TERMINAL_SPEED,
            variant = randomColor()
        )
    }

    private fun updateFalling(delta: Float) {
        var i = 0
        while (i < falling.count) {
            falling.velocityY[i] = max(falling.velocityY[i] - GRAVITY * delta, -TERMINAL_SPEED)
            falling.fly(
                i = i,
                delta = delta
            )
            val column = columnAt(falling.x[i])
            if (falling.y[i] > pileBottom + pileHeights[column] * GRAIN_SIZE) {
                i++
                continue
            }
            land(
                column = column,
                color = falling.variant[i]
            )
            falling.remove(i)
        }
    }

    private fun updateKnockedOut(delta: Float) {
        var i = 0
        while (i < knockedOut.count) {
            knockedOut.velocityY[i] = max(knockedOut.velocityY[i] - GRAVITY * delta, -TERMINAL_SPEED)
            knockedOut.fly(
                i = i,
                delta = delta
            )
            if (knockedOut.y[i] < cullY) knockedOut.remove(i) else i++
        }
    }

    /**
     * A grain that lands while the knocked-out buffer is full, or on a full column, sinks into the pile and is gone, so
     * that the pile total and the knocked-out count stay bounded.
     */
    private fun land(column: Int, color: Byte) {
        if (knockedOut.count == knockedOut.capacity) return
        val restColumn = avalancheColumn(column)
        val height = pileHeights[restColumn]
        if (height == MAX_PILE_HEIGHT) return
        pileColors[restColumn * MAX_PILE_HEIGHT + height] = color
        pileHeights[restColumn] = height + 1
        pileTotal++
        while (pileTotal > startPileTotal) knockOutTopGrain(restColumn)
    }

    private fun avalancheColumn(column: Int): Int {
        var current = column
        while (true) {
            val height = pileHeights[current]
            val leftIsLower = current > 0 && pileHeights[current - 1] < height - 1
            val rightIsLower = current < pileColumns - 1 && pileHeights[current + 1] < height - 1
            current = when {
                leftIsLower && rightIsLower -> if (random.nextBoolean()) current - 1 else current + 1
                leftIsLower -> current - 1
                rightIsLower -> current + 1
                else -> return current
            }
        }
    }

    /**
     * Knocks out the top grain of a local top (a column no lower than its neighbours) within [KNOCK_OUT_REACH] columns
     * of [restColumn], or of [restColumn] itself when there is none. A random column anywhere on the pile narrows the
     * cone over time (each landing adds at the middle and takes from the slopes); a local top near the landing keeps
     * the cone and every step of at most 1.
     */
    private fun knockOutTopGrain(restColumn: Int) {
        val first = max(restColumn - KNOCK_OUT_REACH, 0)
        val last = min(restColumn + KNOCK_OUT_REACH, pileColumns - 1)
        var candidates = 0
        for (column in first..last) if (isLocalTop(column)) candidates++
        var column = restColumn
        if (candidates > 0) {
            var left = random.nextInt(0, candidates - 1)
            for (candidate in first..last) {
                if (!isLocalTop(candidate)) continue
                if (left == 0) {
                    column = candidate
                    break
                }
                left--
            }
        }
        val height = pileHeights[column] - 1
        pileHeights[column] = height
        pileTotal--
        val direction = if (random.nextBoolean()) -1f else 1f
        val speedX = if (random.nextBoolean()) 0f else
            direction * random.nextFloat(MIN_KNOCKED_OUT_SPEED_X, MAX_KNOCKED_OUT_SPEED_X)
        knockedOut.add(
            x = pileLeft + (column + 0.5f) * GRAIN_SIZE,
            y = pileBottom + (height + 0.5f) * GRAIN_SIZE,
            velocityX = speedX,
            velocityY = 0f,
            variant = pileColors[column * MAX_PILE_HEIGHT + height]
        )
    }

    private fun isLocalTop(column: Int): Boolean {
        val height = pileHeights[column]
        return height > 0 &&
            (column == 0 || height >= pileHeights[column - 1]) &&
            (column == pileColumns - 1 || height >= pileHeights[column + 1])
    }

    private fun columnAt(x: Float) = ((x - pileLeft) / GRAIN_SIZE).toInt().coerceIn(0, pileColumns - 1)

    private fun randomColor() = random.nextInt(0, COLORS - 1).toByte()
}
