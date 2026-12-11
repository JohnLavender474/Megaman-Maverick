package com.maverick.game.engine.drawables.pixels

object BayerThresholds {

    val TWO = thresholds(2)
    val FOUR = thresholds(4)
    val EIGHT = thresholds(8)

    private fun ranks(size: Int): IntArray {
        require(size >= 2 && size and (size - 1) == 0) { "A Bayer matrix size is a power of 2 from 2: size=$size" }
        var ranks = intArrayOf(0, 2, 3, 1)
        var n = 2
        while (n < size) {
            val next = IntArray(4 * n * n)
            val width = 2 * n
            for (y in 0 until n) for (x in 0 until n) {
                val rank = 4 * ranks[y * n + x]
                next[y * width + x] = rank
                next[y * width + x + n] = rank + 2
                next[(y + n) * width + x] = rank + 3
                next[(y + n) * width + x + n] = rank + 1
            }
            ranks = next
            n = width
        }
        return ranks
    }

    private fun thresholds(size: Int): FloatArray {
        val ranks = ranks(size)
        val count = ranks.size.toFloat()
        return FloatArray(ranks.size) { (ranks[it] + 0.5f) / count }
    }
}
