package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * The grains of a [SandPile], in game px with y up; one grain is one NES px ([SandGrainArt.SIZE]). The pile is a mound
 * of NES-px columns with 45-degree sides and a flat top at most [MAX_PILE_HEIGHT] grains high. A kick takes grains off
 * the tops of the columns that it covers and throws them out as [kicked] grains, which fly until they fall back to the
 * pile's floor or their life ends. A pile never grows back: only a new [reset] fills it again.
 */
class SandPileGrains(private val random: GameRandom) {

    companion object {
        const val MAX_PILE_COLUMNS = 64
        const val MAX_PILE_HEIGHT = 16
        const val KICKED_CAPACITY = 96
        const val SAME_COLOR_CHANCE = 0.7f
        const val MIN_KICK_SPEED = 1f * ConstVals.PPM
        const val FULL_KICK_SPEED = 6f * ConstVals.PPM
        const val MAX_KICK_STRENGTH = 1.5f
        const val MAX_ROWS_PER_KICK = 3
        const val LANDING_SPEED = 4f * ConstVals.PPM
        const val LANDING_ROWS = 4
        const val LANDING_REACH = 4
        const val MIN_THROW_SPEED_X = 0.75f * ConstVals.PPM
        const val MAX_THROW_SPEED_X = 3f * ConstVals.PPM
        const val MIN_THROW_SPEED_Y = 1f * ConstVals.PPM
        const val MAX_THROW_SPEED_Y = 4f * ConstVals.PPM
        const val LANDING_THROW_BOOST = 1.5f
        const val GRAVITY = 20f * ConstVals.PPM
        const val KICKED_LIFE = 1.2f
    }

    val kicked = DebrisPieces(KICKED_CAPACITY)
    var pileColumns = 0
        private set
    var pileLeft = 0f
        private set
    var pileBottom = 0f
        private set
    var pileTotal = 0
        private set

    private val pileHeights = IntArray(MAX_PILE_COLUMNS)
    private val pileColors = ByteArray(MAX_PILE_COLUMNS * MAX_PILE_HEIGHT)

    fun reset(pileLeft: Float, pileColumns: Int, pileBottom: Float, maxRows: Int) {
        require(pileColumns in 1..MAX_PILE_COLUMNS) { "pileColumns=$pileColumns is not in 1..$MAX_PILE_COLUMNS" }
        require(maxRows in 1..MAX_PILE_HEIGHT) { "maxRows=$maxRows is not in 1..$MAX_PILE_HEIGHT" }
        this.pileLeft = pileLeft
        this.pileColumns = pileColumns
        this.pileBottom = pileBottom
        kicked.clear()
        pileTotal = 0
        for (column in 0 until pileColumns) {
            val height = min(maxRows, min(column, pileColumns - 1 - column) + 1)
            pileHeights[column] = height
            var color = randomColor()
            for (row in 0 until height) {
                if (random.nextFloat(
                        min = 0f,
                        max = 1f
                    ) >= SAME_COLOR_CHANCE
                ) color = randomColor()
                pileColors[column * MAX_PILE_HEIGHT + row] = color
            }
            pileTotal += height
        }
    }

    fun pileHeight(column: Int) = pileHeights[column]

    fun pileColor(column: Int, row: Int) = pileColors[column * MAX_PILE_HEIGHT + row].toInt()

    /**
     * Runs once per contact step, so a toucher that stays on the pile keeps taking grains while it moves. A grain
     * kicked while [kicked] is full is gone from the pile all the same.
     *
     * @return the number of grains taken off the pile
     */
    fun kick(left: Float, right: Float, velocityX: Float, velocityY: Float): Int {
        if (pileTotal == 0 || right <= pileLeft || left >= pileLeft + pileColumns * SandGrainArt.SIZE) return 0
        val isLanding = velocityY < -LANDING_SPEED
        val speedX = abs(velocityX)
        if (!isLanding && speedX < MIN_KICK_SPEED) return 0
        val strength = min(speedX / FULL_KICK_SPEED, MAX_KICK_STRENGTH)
        val reach = if (isLanding) LANDING_REACH else 0
        val first = max(columnAt(left) - reach, 0)
        val last = min(columnAt(right) + reach, pileColumns - 1)
        val rows = if (isLanding) LANDING_ROWS else
            max(1, min(MAX_ROWS_PER_KICK, (strength * MAX_ROWS_PER_KICK).roundToInt()))
        val centerX = (left + right) / 2f
        var taken = 0
        for (column in first..last) {
            val directionX = if (isLanding) awayFrom(
                column = column,
                centerX = centerX
            ) else sign(velocityX)
            val boost = if (isLanding) LANDING_THROW_BOOST else 0.5f + strength
            val columnRows = min(rows, pileHeights[column])
            repeat(columnRows) {
                takeTopGrain(
                    column = column,
                    directionX = directionX,
                    boost = boost
                )
            }
            taken += columnRows
        }
        return taken
    }

    fun update(delta: Float) {
        kicked.advanceTime(delta)
        var i = 0
        while (i < kicked.count) {
            kicked.velocityY[i] -= GRAVITY * delta
            kicked.fly(
                i = i,
                delta = delta
            )
            val ended = kicked.time[i] >= KICKED_LIFE || (kicked.velocityY[i] < 0f && kicked.y[i] <= pileBottom)
            if (ended) kicked.remove(i) else i++
        }
    }

    private fun takeTopGrain(column: Int, directionX: Float, boost: Float) {
        val height = pileHeights[column] - 1
        pileHeights[column] = height
        pileTotal--
        kicked.add(
            x = columnCenterX(column),
            y = pileBottom + (height + 0.5f) * SandGrainArt.SIZE,
            velocityX = directionX * boost * random.nextFloat(
                min = MIN_THROW_SPEED_X,
                max = MAX_THROW_SPEED_X
            ),
            velocityY = boost * random.nextFloat(
                min = MIN_THROW_SPEED_Y,
                max = MAX_THROW_SPEED_Y
            ),
            variant = pileColors[column * MAX_PILE_HEIGHT + height]
        )
    }

    private fun columnCenterX(column: Int) = pileLeft + (column + 0.5f) * SandGrainArt.SIZE

    private fun columnAt(x: Float) = ((x - pileLeft) / SandGrainArt.SIZE).toInt().coerceIn(0, pileColumns - 1)

    private fun awayFrom(column: Int, centerX: Float): Float {
        val side = sign(columnCenterX(column) - centerX)
        if (side != 0f) return side
        return if (random.nextBoolean()) 1f else -1f
    }

    private fun randomColor() = random.nextInt(
        min = 0,
        maxInclusive = SandGrainArt.COLORS - 1
    ).toByte()
}
