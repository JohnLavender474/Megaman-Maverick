package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals

object NesPixelGrid {

    const val PIXEL = ConstVals.GAME_PX_PER_NES_PX

    fun snap(value: Float) = MathUtils.round(value / PIXEL) * PIXEL

    fun snap(point: Vector2): Vector2 = point.set(snap(point.x), snap(point.y))
}
