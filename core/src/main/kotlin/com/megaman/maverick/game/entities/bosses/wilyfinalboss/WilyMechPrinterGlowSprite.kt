package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import kotlin.math.roundToInt

/**
 * The light in the slot of the mouth barrel while it prints cubes ([WilyMechCubePrinter]): a lens with a lilac and
 * white core in broken violet rows, which grows out from the emitter. It is no higher than the barrel, so none of it falls
 * on Dr. Wily. It draws over the barrel and under the plate. The sprite's position is the emitter.
 */
class WilyMechPrinterGlowSprite(priority: DrawingPriority, private val white: TextureRegion) : GameSprite(priority) {

    companion object {
        /** Art px at full glow. */
        private const val VIOLET_HALF_WIDTH = 22
        private const val VIOLET_HALF_HEIGHT = 6
        private const val LILAC_HALF_WIDTH = 15
        private const val LILAC_HALF_HEIGHT = 3
        private const val WHITE_HALF_WIDTH = 12
        private const val WHITE_HALF_HEIGHT = 1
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
            color = WilyMechPrintLight.VIOLET,
            fullHalfWidth = VIOLET_HALF_WIDTH - flicker,
            fullHalfHeight = VIOLET_HALF_HEIGHT,
            rowStep = 2
        )
        drawLens(
            drawer = drawer,
            color = WilyMechPrintLight.LILAC,
            fullHalfWidth = LILAC_HALF_WIDTH + flicker,
            fullHalfHeight = LILAC_HALF_HEIGHT,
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
