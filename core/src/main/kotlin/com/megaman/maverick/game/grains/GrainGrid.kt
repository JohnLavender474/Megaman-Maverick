package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.GameRandom
import kotlin.math.max
import kotlin.math.min

/**
 * Settled grains in a grid of cells, row 0 at the bottom. A cell is [EMPTY], [SOLID] or a grain of one shade. Each
 * [settle] tick moves a grain one cell down, or one cell diagonally down when the cell below is taken, so a heap keeps
 * 45-degree sides. A grain that would move out of the grid leaves it. Only chunks of [CHUNK] x [CHUNK] cells woken by
 * a change are settled; a grid at rest costs nothing.
 */
class GrainGrid {

    companion object {
        const val EMPTY: Byte = 0
        const val SOLID: Byte = 1
        const val CHUNK = 8
        private const val FIRST_GRAIN = 2

        fun grainOf(shade: Int) = (FIRST_GRAIN + shade).toByte()

        fun shadeOf(cell: Byte) = cell - FIRST_GRAIN

        fun isGrain(cell: Byte) = cell >= FIRST_GRAIN
    }

    var width = 0
        private set
    var height = 0
        private set
    var chunksWide = 0
        private set
    var chunksHigh = 0
        private set
    var grainCount = 0
        private set

    private var cells = ByteArray(0)
    private var chunkGrains = IntArray(0)
    private var chunkChanged = BooleanArray(0)
    private var activeChunks = BooleanArray(0)
    private var pendingChunks = BooleanArray(0)
    private var anyPending = false
    private var leftToRight = true

    /** Grows its arrays only; a grid of the same or a smaller size reuses them. */
    fun reset(width: Int, height: Int) {
        require(width > 0 && height > 0) { "The grid must be at least 1 x 1 cells: width=$width, height=$height" }
        this.width = width
        this.height = height
        chunksWide = (width + CHUNK - 1) / CHUNK
        chunksHigh = (height + CHUNK - 1) / CHUNK
        val chunks = chunksWide * chunksHigh
        if (cells.size < width * height) cells = ByteArray(width * height)
        if (chunkGrains.size < chunks) {
            chunkGrains = IntArray(chunks)
            chunkChanged = BooleanArray(chunks)
            activeChunks = BooleanArray(chunks)
            pendingChunks = BooleanArray(chunks)
        }
        cells.fill(EMPTY, 0, width * height)
        chunkGrains.fill(0, 0, chunks)
        chunkChanged.fill(false, 0, chunks)
        activeChunks.fill(false, 0, chunks)
        pendingChunks.fill(false, 0, chunks)
        anyPending = false
        grainCount = 0
    }

    fun isInside(x: Int, y: Int) = x in 0 until width && y in 0 until height

    fun cellAt(x: Int, y: Int) = cells[y * width + x]

    fun chunkOf(x: Int, y: Int) = (y / CHUNK) * chunksWide + x / CHUNK

    fun grainsInChunk(chunk: Int) = chunkGrains[chunk]

    fun isChunkChanged(chunk: Int) = chunkChanged[chunk]

    fun clearChunkChanged(chunk: Int) {
        chunkChanged[chunk] = false
    }

    /** Turns an empty cell solid; a grain or a cell outside the grid stays as it is. */
    fun setSolid(x: Int, y: Int) {
        if (!isInside(
                x = x,
                y = y
            )
        ) return
        val i = y * width + x
        if (cells[i] == EMPTY) cells[i] = SOLID
    }

    /** @return false when the cell is outside the grid or not empty */
    fun addGrain(x: Int, y: Int, shade: Int): Boolean {
        if (!isInside(
                x = x,
                y = y
            )
        ) return false
        val i = y * width + x
        if (cells[i] != EMPTY) return false
        cells[i] = grainOf(shade)
        countGrain(
            x = x,
            y = y,
            change = 1
        )
        wakeAround(
            x = x,
            y = y
        )
        return true
    }

    /** @return the shade of the grain taken, or -1 when the cell holds no grain */
    fun removeGrain(x: Int, y: Int): Int {
        if (!isInside(
                x = x,
                y = y
            )
        ) return -1
        val i = y * width + x
        val cell = cells[i]
        if (!isGrain(cell)) return -1
        cells[i] = EMPTY
        countGrain(
            x = x,
            y = y,
            change = -1
        )
        wakeAround(
            x = x,
            y = y
        )
        return shadeOf(cell)
    }

    /** Settles the woken chunks for the next tick, also when no grain moves there. */
    fun wakeAround(x: Int, y: Int) {
        val firstX = max(x - 1, 0) / CHUNK
        val lastX = min(x + 1, width - 1) / CHUNK
        val firstY = max(y - 1, 0) / CHUNK
        val lastY = min(y + 1, height - 1) / CHUNK
        for (chunkY in firstY..lastY) for (chunkX in firstX..lastX) pendingChunks[chunkY * chunksWide + chunkX] = true
        anyPending = true
    }

    /**
     * One tick: rows bottom up, so a grain moves at most one cell, and the scan direction alternates each tick, so a
     * heap does not drift to one side.
     */
    fun settle(random: GameRandom) {
        if (!anyPending) return
        val settling = pendingChunks
        pendingChunks = activeChunks
        activeChunks = settling
        pendingChunks.fill(false, 0, chunksWide * chunksHigh)
        anyPending = false
        leftToRight = !leftToRight
        for (chunkY in 0 until chunksHigh) {
            if (!anyActiveInRow(chunkY)) continue
            val rowEnd = min((chunkY + 1) * CHUNK, height)
            for (y in chunkY * CHUNK until rowEnd) for (k in 0 until chunksWide) {
                val chunkX = if (leftToRight) k else chunksWide - 1 - k
                if (!activeChunks[chunkY * chunksWide + chunkX]) continue
                val first = chunkX * CHUNK
                val last = min(first + CHUNK, width) - 1
                for (j in 0..last - first) settleCell(
                    x = if (leftToRight) first + j else last - j,
                    y = y,
                    random = random
                )
            }
        }
    }

    private fun anyActiveInRow(chunkY: Int): Boolean {
        for (chunkX in 0 until chunksWide) if (activeChunks[chunkY * chunksWide + chunkX]) return true
        return false
    }

    private fun settleCell(x: Int, y: Int, random: GameRandom) {
        if (!isGrain(cells[y * width + x])) return
        if (y == 0) {
            removeGrain(
                x = x,
                y = y
            )
            return
        }
        if (cells[(y - 1) * width + x] == EMPTY) {
            move(
                x = x,
                y = y,
                toX = x,
                toY = y - 1
            )
            return
        }
        val firstSide = if (random.nextBoolean()) -1 else 1
        for (side in 0..1) {
            val toX = x + if (side == 0) firstSide else -firstSide
            if (toX < 0 || toX >= width) {
                removeGrain(
                    x = x,
                    y = y
                )
                return
            }
            if (cells[(y - 1) * width + toX] == EMPTY && cells[y * width + toX] == EMPTY) {
                move(
                    x = x,
                    y = y,
                    toX = toX,
                    toY = y - 1
                )
                return
            }
        }
    }

    private fun move(x: Int, y: Int, toX: Int, toY: Int) {
        cells[toY * width + toX] = cells[y * width + x]
        cells[y * width + x] = EMPTY
        countGrain(
            x = x,
            y = y,
            change = -1
        )
        countGrain(
            x = toX,
            y = toY,
            change = 1
        )
        wakeAround(
            x = x,
            y = y
        )
        wakeAround(
            x = toX,
            y = toY
        )
    }

    private fun countGrain(x: Int, y: Int, change: Int) {
        val chunk = chunkOf(
            x = x,
            y = y
        )
        chunkGrains[chunk] += change
        chunkChanged[chunk] = true
        grainCount += change
    }
}
