package com.megaman.maverick.game.grains

import kotlin.math.max
import kotlin.math.min

/**
 * Limits the grains of each chunk of a [GrainGrid] to [size] neighbouring shades, the window that holds the most of
 * its grains (the lighter one at a tie). A grain of a shade outside the window draws in the nearest shade inside it.
 * A window follows the grains of its chunk at each [refresh], which reads and clears the grid's changed chunks.
 */
class GrainShadeWindows(private val size: Int) {

    private var lows = ByteArray(0)
    private var counts = IntArray(0)
    private var shades = 0

    fun reset(grid: GrainGrid, shades: Int) {
        this.shades = shades
        val chunks = grid.chunksWide * grid.chunksHigh
        if (lows.size < chunks) lows = ByteArray(chunks)
        if (counts.size < shades) counts = IntArray(shades)
        lows.fill(max(0, shades - size).toByte(), 0, chunks)
    }

    fun refresh(grid: GrainGrid) {
        for (chunk in 0 until grid.chunksWide * grid.chunksHigh) {
            if (!grid.isChunkChanged(chunk)) continue
            grid.clearChunkChanged(chunk)
            if (grid.grainsInChunk(chunk) == 0) continue
            lows[chunk] = bestLow(
                grid = grid,
                chunk = chunk
            ).toByte()
        }
    }

    fun shadeIn(chunk: Int, shade: Int): Int {
        val low = lows[chunk].toInt()
        return shade.coerceIn(low, low + size - 1)
    }

    private fun bestLow(grid: GrainGrid, chunk: Int): Int {
        counts.fill(0, 0, shades)
        val firstX = (chunk % grid.chunksWide) * GrainGrid.CHUNK
        val firstY = (chunk / grid.chunksWide) * GrainGrid.CHUNK
        for (y in firstY until min(firstY + GrainGrid.CHUNK, grid.height))
            for (x in firstX until min(firstX + GrainGrid.CHUNK, grid.width)) {
                val cell = grid.cellAt(
                    x = x,
                    y = y
                )
                if (GrainGrid.isGrain(cell)) counts[GrainGrid.shadeOf(cell)]++
            }
        var best = max(0, shades - size)
        var bestCount = -1
        for (low in max(0, shades - size) downTo 0) {
            var count = 0
            for (shade in low until min(low + size, shades)) count += counts[shade]
            if (count > bestCount) {
                best = low
                bestCount = count
            }
        }
        return best
    }
}
