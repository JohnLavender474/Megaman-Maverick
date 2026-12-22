package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import kotlin.math.roundToInt

/**
 * The light in the slit of the parted jaw plate ([WilyMechCubePrinter]): a lens with an orange and white
 * core in broken red rows, which grows out from the emitter. The plate draws over it, so the light shows between its teeth. The sprite's position is
 * the emitter.
 */
class WilyMechPrinterGlowSprite(priority: DrawingPriority, private val white: TextureRegion) : GameSprite(priority) {

    companion object {
        /** Art px at full glow. */
        private const val RED_HALF_WIDTH = 28
        private const val RED_HALF_HEIGHT = 9
        private const val ORANGE_HALF_WIDTH = 17
        private const val ORANGE_HALF_HEIGHT = 4
        private const val WHITE_HALF_WIDTH = 12
        private const val WHITE_HALF_HEIGHT = 2
        private const val FLICKER_FRAMES = 3
    }

    /** 0 to 1. */
    var glow = 0f

    /** Seconds of a clock that stops with the boss. */
    var time = 0f

    override fun draw(drawer: Batch) {
        if (hidden) return
        val color = drawer.packedColor
        val flicker = WilyMechPrintLight.frame(time) / FLICKER_FRAMES % 2
        drawLens(
            drawer = drawer,
            color = WilyMechPrintLight.RED,
            fullHalfWidth = RED_HALF_WIDTH - flicker,
            fullHalfHeight = RED_HALF_HEIGHT,
            rowStep = 2
        )
        drawLens(
            drawer = drawer,
            color = WilyMechPrintLight.ORANGE,
            fullHalfWidth = ORANGE_HALF_WIDTH + flicker,
            fullHalfHeight = ORANGE_HALF_HEIGHT,
            rowStep = 1
        )
        drawLens(
            drawer = drawer,
            color = WilyMechPrintLight.WHITE,
            fullHalfWidth = WHITE_HALF_WIDTH - 2 * flicker,
            fullHalfHeight = WHITE_HALF_HEIGHT,
            rowStep = 1
        )
        drawer.packedColor = color
    }

    private fun drawLens(drawer: Batch, color: Float, fullHalfWidth: Int, fullHalfHeight: Int, rowStep: Int) {
        val halfHeight = (fullHalfHeight * glow).roundToInt()
        for (row in -halfHeight..halfHeight step rowStep) {
            val rowRatio = row / (halfHeight + 1f)
            val halfWidth = (fullHalfWidth * glow * (1f - rowRatio * rowRatio)).roundToInt()
            if (halfWidth == 0) continue
            WilyMechPrintLight.fill(
                drawer = drawer,
                white = white,
                color = color,
                left = x + drawOffsetX,
                top = y + drawOffsetY,
                x = -halfWidth,
                y = row,
                width = 2 * halfWidth,
                height = 1
            )
        }
    }
}
