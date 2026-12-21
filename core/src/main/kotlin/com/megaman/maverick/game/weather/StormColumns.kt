package com.megaman.maverick.game.weather

class StormColumns(val capacity: Int) {

    companion object {
        private const val STRIDE = 4
    }

    var size = 0
        private set

    private val values = IntArray(capacity * STRIDE)

    fun clear() {
        size = 0
    }

    fun add(left: Int, top: Int, right: Int, bottom: Int) {
        // TODO: a column past the capacity keeps its front dust; a storm room holds far fewer tornadoes (item 078i, #480)
        if (size == capacity) return
        val i = size * STRIDE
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
}
