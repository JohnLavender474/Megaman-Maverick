package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.drawables.backgrounds.HangarLights
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A mech part that the [lights] of the hangar brighten while [isLit]: over the sprite, rows of the brighter [frames]
 * of its `light` strip inside the same bands as on the wall. The bands count their rows from the top of the [room], as
 * the hangar art does, so that the comb edges of the wall and the mech meet.
 */
class WilyMechHangarSprite(
    priority: DrawingPriority,
    private val lights: HangarLights,
    private val room: GameRectangle,
    private val frames: Array<TextureRegion>,
    private val isLit: () -> Boolean
) : GameSprite(priority) {

    companion object {
        /**
         * The frame and its brightness for light level 1, 2 and 3: dimmed, so that the mech stays a background. The
         * lit frame is a dark one (owner, 2026-12-22), so levels 2 and 3 take it, not the half frame, to keep the
         * strength of the light.
         */
        private val LEVEL_FRAMES = intArrayOf(1, 4, 4)
        private val LEVEL_BRIGHTNESS = floatArrayOf(1f, 0.65f, 0.9f)
    }

    override fun draw(drawer: Batch) {
        super.draw(drawer)
        if (hidden || lights.size == 0 || !isLit()) return

        val color = drawer.packedColor
        for (level in 1..HangarLights.LEVELS) {
            val brightness = LEVEL_BRIGHTNESS[level - 1]
            drawer.setColor(brightness, brightness, brightness, 1f)
            for (i in 0 until lights.size) if (level <= lights.cap(i)) drawBand(
                drawer = drawer,
                level = level,
                light = i
            )
        }
        drawer.packedColor = color
    }

    private fun drawBand(drawer: Batch, level: Int, light: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val art = frames[LEVEL_FRAMES[level - 1]]
        val cellX = ((x - room.getX()) / px).roundToInt()
        val cellY = ((room.getMaxY() - y - height) / px).roundToInt()
        val centerX = ((lights.x(light) - room.getX()) / px).roundToInt() - cellX
        val centerY = ((room.getMaxY() - lights.y(light)) / px).roundToInt() - cellY
        val left = x + drawOffsetX
        val top = y + drawOffsetY + height
        val radius = lights.radius(light) / px
        val reach = lights.bandRadius(
            radius = radius,
            level = level
        ).toInt()

        for (row in max(0, centerY - reach)..min(art.regionHeight - 1, centerY + reach)) {
            val half = lights.halfWidth(
                radius = radius,
                level = level,
                dy = row - centerY,
                row = cellY + row
            )
            val x0 = max(0, centerX - half)
            val x1 = min(art.regionWidth, centerX + half)
            if (x1 <= x0) continue
            val artX = if (isFlipX) art.regionWidth - x1 else x0
            drawer.draw(
                art.texture, left + x0 * px, top - (row + 1) * px, (x1 - x0) * px, px,
                art.regionX + artX, art.regionY + row, x1 - x0, 1, isFlipX, false
            )
        }
    }
}
