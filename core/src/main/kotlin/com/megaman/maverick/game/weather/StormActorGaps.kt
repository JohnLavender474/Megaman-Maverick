package com.megaman.maverick.game.weather

import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** The places where the front dust thins out over an actor, as stepped ellipses. */
class StormActorGaps {

    companion object {
        private const val STEPS = 6
        private const val HEIGHT_SCALE = 1.25f
        private val STEP_WIDTHS = FloatArray(STEPS) { step ->
            val y = (step + 0.5f) / STEPS * 2f - 1f
            sqrt(1f - y * y)
        }
    }

    val overPlayers = StormRects()
    val overMets = StormRects()

    fun clear() {
        overPlayers.clear()
        overMets.clear()
    }

    fun addPlayer(x: Float, y: Float, radius: Float) = addEllipse(
        rects = overPlayers,
        x = x,
        y = y,
        radius = radius
    )

    fun addMet(x: Float, y: Float, radius: Float) = addEllipse(
        rects = overMets,
        x = x,
        y = y,
        radius = radius
    )

    private fun addEllipse(rects: StormRects, x: Float, y: Float, radius: Float) {
        val centerX = floor(x).toInt()
        val halfHeight = radius * HEIGHT_SCALE
        val top = floor(y - halfHeight).toInt()
        val stepHeight = (2f * halfHeight / STEPS).roundToInt()
        for (step in 0 until STEPS) {
            val halfWidth = (radius * STEP_WIDTHS[step]).roundToInt()
            rects.add(
                left = centerX - halfWidth,
                top = top + step * stepHeight,
                right = centerX + halfWidth,
                bottom = top + (step + 1) * stepHeight
            )
        }
    }
}
