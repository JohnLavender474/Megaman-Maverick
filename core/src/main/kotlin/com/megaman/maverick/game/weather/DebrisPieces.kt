package com.megaman.maverick.game.weather

class DebrisPieces(val capacity: Int) {

    var count = 0
        private set

    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val velocityX = FloatArray(capacity)
    val velocityY = FloatArray(capacity)
    val time = FloatArray(capacity)
    val bounced = BooleanArray(capacity)

    fun add(x: Float, y: Float, velocityX: Float, velocityY: Float): Boolean {
        if (count == capacity) return false
        this.x[count] = x
        this.y[count] = y
        this.velocityX[count] = velocityX
        this.velocityY[count] = velocityY
        time[count] = 0f
        bounced[count] = false
        count++
        return true
    }

    fun advanceTime(delta: Float) {
        for (i in 0 until count) time[i] += delta
    }

    fun remove(i: Int) {
        count--
        x[i] = x[count]
        y[i] = y[count]
        velocityX[i] = velocityX[count]
        velocityY[i] = velocityY[count]
        time[i] = time[count]
        bounced[i] = bounced[count]
    }

    fun clear() {
        count = 0
    }
}
