package com.megaman.maverick.game.weather

class StormActorCaps(val capacity: Int) {

    companion object {
        private const val STRIDE = 5
    }

    var size = 0
        private set

    private val values = FloatArray(capacity * STRIDE)

    internal fun matches(other: StormActorCaps): Boolean {
        if (size != other.size) return false
        for (i in 0 until size * STRIDE) if (values[i] != other.values[i]) return false
        return true
    }

    fun clear() {
        size = 0
    }

    fun add(x: Float, y: Float, innerRadius: Float, outerRadius: Float, cap: Float) {
        // TODO: an actor past the capacity gets no dust cap; a storm room holds far fewer actors (item 078i, #480)
        if (size == capacity) return
        val i = size * STRIDE
        values[i] = x
        values[i + 1] = y
        values[i + 2] = innerRadius
        values[i + 3] = outerRadius
        values[i + 4] = cap
        size++
    }

    fun x(index: Int) = values[index * STRIDE]

    fun y(index: Int) = values[index * STRIDE + 1]

    fun innerRadius(index: Int) = values[index * STRIDE + 2]

    fun outerRadius(index: Int) = values[index * STRIDE + 3]

    fun cap(index: Int) = values[index * STRIDE + 4]
}
