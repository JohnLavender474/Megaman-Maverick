package com.megaman.maverick.game.weather

/**
 * Rectangles in wind space, in whole NES pixels: x grows against the wind and y grows downward. The right and the bottom
 * are not part of a rectangle.
 */
class StormRects {

    companion object {
        private const val STRIDE = 4
        private const val INITIAL_CAPACITY = 16
    }

    var size = 0
        private set

    private var values = IntArray(INITIAL_CAPACITY * STRIDE)

    fun clear() {
        size = 0
    }

    fun add(left: Int, top: Int, right: Int, bottom: Int) {
        if (left >= right || top >= bottom) return
        val i = size * STRIDE
        if (i == values.size) values = values.copyOf(2 * values.size)
        values[i] = left
        values[i + 1] = top
        values[i + 2] = right
        values[i + 3] = bottom
        size++
    }

    fun left(index: Int) = values[index * STRIDE]

    fun top(index: Int) = values[index * STRIDE + 1]

    fun right(index: Int) = values[index * STRIDE + 2]

    fun bottom(index: Int) = values[index * STRIDE + 3]

    fun extendDown(index: Int, bottom: Int) {
        values[index * STRIDE + 3] = bottom
    }

    fun extendRight(index: Int, right: Int) {
        values[index * STRIDE + 2] = right
    }
}
