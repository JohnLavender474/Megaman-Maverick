package com.megaman.maverick.game.grains

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Grains in flight over a [GrainGrid], in cells with y up: cell (x, y) spans x to x + 1. A grain flies under gravity
 * and drifts toward a wind speed. It bounces off the side of a taken cell, stops under one, and settles into the grid
 * at the last free cell when it comes down on one. It leaves only when it flies out of the grid.
 */
class GrainParticles(val capacity: Int) {

    companion object {
        const val DEPOSIT_RISE = 4
    }

    var count = 0
        private set

    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val velocityX = FloatArray(capacity)
    val velocityY = FloatArray(capacity)
    val shade = ByteArray(capacity)

    fun isFull() = count == capacity

    fun add(x: Float, y: Float, velocityX: Float, velocityY: Float, shade: Int): Boolean {
        if (count == capacity) return false
        this.x[count] = x
        this.y[count] = y
        this.velocityX[count] = velocityX
        this.velocityY[count] = velocityY
        this.shade[count] = shade.toByte()
        count++
        return true
    }

    fun clear() {
        count = 0
    }

    /**
     * Moves each grain in steps of at most one cell, so it cannot pass through a cell.
     *
     * @param windVelocityX the speed the grains drift toward; 0 is no wind, and then no drift
     * @param windPull the share of the gap to the wind speed closed per second
     * @param wallBounce the share of its x speed that a grain keeps, reversed, when it hits a side
     */
    fun update(
        delta: Float,
        grid: GrainGrid,
        gravity: Float,
        windVelocityX: Float,
        windPull: Float,
        wallBounce: Float
    ) {
        var i = 0
        while (i < count) {
            velocityY[i] -= gravity * delta
            if (windVelocityX != 0f) velocityX[i] += (windVelocityX - velocityX[i]) * min(windPull * delta, 1f)
            val ended = fly(
                i = i,
                delta = delta,
                grid = grid,
                wallBounce = wallBounce
            )
            if (ended) remove(i) else i++
        }
    }

    private fun fly(i: Int, delta: Float, grid: GrainGrid, wallBounce: Float): Boolean {
        val steps = max(1, ceil(max(abs(velocityX[i]), abs(velocityY[i])) * delta).toInt())
        val stepDelta = delta / steps
        for (step in 0 until steps) {
            val lastX = x[i]
            val lastY = y[i]
            var nextX = lastX + velocityX[i] * stepDelta
            var nextY = lastY + velocityY[i] * stepDelta
            if (isTaken(
                    grid = grid,
                    cellX = nextX,
                    cellY = lastY
                )
            ) {
                nextX = lastX
                velocityX[i] = -velocityX[i] * wallBounce
            }
            if (isTaken(
                    grid = grid,
                    cellX = nextX,
                    cellY = nextY
                )
            ) {
                if (velocityY[i] <= 0f && deposit(
                        i = i,
                        grid = grid,
                        cellX = floor(nextX).toInt(),
                        cellY = floor(lastY).toInt()
                    )
                ) return true
                nextY = lastY
                velocityY[i] = 0f
            }
            x[i] = nextX
            y[i] = nextY
            if (!grid.isInside(
                    x = floor(nextX).toInt(),
                    y = floor(nextY).toInt()
                )
            ) return true
        }
        return false
    }

    private fun deposit(i: Int, grid: GrainGrid, cellX: Int, cellY: Int): Boolean {
        for (rise in 0..DEPOSIT_RISE) if (grid.addGrain(
                x = cellX,
                y = cellY + rise,
                shade = shade[i].toInt()
            )
        ) return true
        return false
    }

    private fun isTaken(grid: GrainGrid, cellX: Float, cellY: Float): Boolean {
        val x = floor(cellX).toInt()
        val y = floor(cellY).toInt()
        return grid.isInside(
            x = x,
            y = y
        ) && grid.cellAt(
            x = x,
            y = y
        ) != GrainGrid.EMPTY
    }

    private fun remove(i: Int) {
        count--
        x[i] = x[count]
        y[i] = y[count]
        velocityX[i] = velocityX[count]
        velocityY[i] = velocityY[count]
        shade[i] = shade[count]
    }
}
