package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2

object NesPixelGrid {

    const val PIXEL = 2f

    fun snap(value: Float) = MathUtils.round(value / PIXEL) * PIXEL

    fun snap(point: Vector2): Vector2 = point.set(snap(point.x), snap(point.y))
}
