package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.Batch
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.entities.special.FlatSpriteClipper
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Clips a live sprite (the player's, an arena platform's) to the alpha of a boss sprite over it: an axis-aligned frame
 * of the Wily atlas page, such as the hull or a barrel.
 */
internal class WilyPlayerSilhouette(private val mask: () -> WilyHullAlpha) {
    private val clipper = FlatSpriteClipper()

    fun draw(batch: Batch, hull: GameSprite, player: GameSprite) {
        if (hull.hidden || player.hidden || hull.texture == null || player.texture == null ||
            hull.color.a <= 0f || player.color.a <= 0f || hull.priority <= player.priority) return
        val vertices = hull.vertices
        val left = vertices[0] + hull.drawOffsetX
        val bottom = vertices[1] + hull.drawOffsetY
        val right = vertices[10] + hull.drawOffsetX
        val top = vertices[11] + hull.drawOffsetY
        if (right <= left || top <= bottom) return
        val box = player.boundingRectangle
        val minX = maxOf(left, box.x + player.drawOffsetX)
        val maxX = minOf(right, box.x + box.width + player.drawOffsetX)
        val minY = maxOf(bottom, box.y + player.drawOffsetY)
        val maxY = minOf(top, box.y + box.height + player.drawOffsetY)
        if (maxX <= minX || maxY <= minY) return
        val alpha = mask()
        check(hull.texture.width == alpha.width && hull.texture.height == alpha.height) {
            "Wily hull texture must use the WilyFinalBoss-0 atlas page"
        }
        val u0 = vertices[3]
        val v0 = vertices[4]
        val u1 = vertices[13]
        val v1 = vertices[14]
        val columns = kotlin.math.abs((u1 * alpha.width).roundToInt() - (u0 * alpha.width).roundToInt())
        val rows = kotlin.math.abs((v1 * alpha.height).roundToInt() - (v0 * alpha.height).roundToInt())
        if (columns == 0 || rows == 0) return
        val dx = (right - left) / columns
        val dy = (top - bottom) / rows
        val firstX = floor((minX - left) / dx).toInt().coerceIn(0, columns - 1)
        val lastX = ceil((maxX - left) / dx).toInt().coerceIn(1, columns)
        val firstY = floor((minY - bottom) / dy).toInt().coerceIn(0, rows - 1)
        val lastY = ceil((maxY - bottom) / dy).toInt().coerceIn(1, rows)
        for (y in firstY until lastY) {
            var x = firstX
            while (x < lastX) {
                val v = v0 + (v1 - v0) * (y + 0.5f) / rows
                val value = alpha.at(
                    u = u0 + (u1 - u0) * (x + 0.5f) / columns,
                    v = v
                )
                val start = x++
                while (x < lastX && alpha.at(
                        u = u0 + (u1 - u0) * (x + 0.5f) / columns,
                        v = v
                    ) == value) x++
                if (value == 0) continue
                val color = Color.toFloatBits(0f, 0f, 0f, player.color.a * hull.color.a * value / 255f)
                clipper.draw(
                    drawer = batch,
                    sprite = player,
                    color = color,
                    minX = left + start * dx,
                    maxX = left + x * dx,
                    minY = bottom + y * dy,
                    maxY = bottom + (y + 1) * dy
                )
            }
        }
    }
}

internal class WilyHullAlpha(
    val width: Int,
    val height: Int,
    private val opaqueBits: ByteArray,
    private val partialPixels: ByteArray?
) {
    constructor(width: Int, height: Int, pixels: ByteArray) : this(width, height, ByteArray(0), pixels)

    fun at(u: Float, v: Float): Int {
        val x = (u * width).toInt().coerceIn(0, width - 1)
        val y = (v * height).toInt().coerceIn(0, height - 1)
        val index = y * width + x
        val pixels = partialPixels
        if (pixels != null) return pixels[index].toInt() and 255
        return if (opaqueBits[index ushr 3].toInt() and (1 shl (index and 7)) != 0) 255 else 0
    }

    companion object {
        /** The Wily atlas packs its hull frames unrotated on this single, nearest-filtered page. */
        fun load(): WilyHullAlpha {
            val pixmap = Pixmap(Gdx.files.internal("sprites/sprite_sheets/WilyFinalBoss-0.png"))
            try {
                val count = pixmap.width * pixmap.height
                val opaque = ByteArray((count + 7) / 8)
                var partial: ByteArray? = null
                for (y in 0 until pixmap.height) {
                    for (x in 0 until pixmap.width) {
                        val index = y * pixmap.width + x
                        val alpha = pixmap.getPixel(x, y) and 255
                        if (alpha != 0 && alpha != 255 && partial == null) {
                            partial = ByteArray(count)
                            for (previous in 0 until index)
                                if (opaque[previous ushr 3].toInt() and (1 shl (previous and 7)) != 0)
                                    partial[previous] = 255.toByte()
                        }
                        if (partial != null) partial[index] = alpha.toByte()
                        else if (alpha == 255) {
                            val byteIndex = index ushr 3
                            opaque[byteIndex] = (opaque[byteIndex].toInt() or (1 shl (index and 7))).toByte()
                        }
                    }
                }
                return WilyHullAlpha(
                    width = pixmap.width,
                    height = pixmap.height,
                    opaqueBits = if (partial == null) opaque else ByteArray(0),
                    partialPixels = partial
                )
            } finally {
                pixmap.dispose()
            }
        }
    }
}
