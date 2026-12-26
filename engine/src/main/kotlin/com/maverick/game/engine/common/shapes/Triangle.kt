package com.maverick.game.engine.common.shapes

class Triangle : GamePolygon() {

    private val points = FloatArray(6)

    init {
        setLocalVertices(points)
    }

    fun setVertices(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Triangle {
        points[0] = ax
        points[1] = ay
        points[2] = bx
        points[3] = by
        points[4] = cx
        points[5] = cy
        setLocalVertices(points)
        return this
    }

    override fun copy(): Triangle {
        val copy = Triangle()
        copy.set(this)
        return copy
    }
}
