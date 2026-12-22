package com.maverick.game.engine.drawables.sprites

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.FloatArray as GdxFloatArray

enum class SliceAxis {
    /** Rows from the bottom of the drawn quad up; each row moves along x. */
    ROWS,

    /** Columns from the left of the drawn quad; each column moves along y. */
    COLUMNS
}

/**
 * Makes a [GameSprite] that holds it in [GameSprite.sliceOffsets] draw its quad as slices of [sliceSize] world units
 * along [axis], each moved along itself by its entry in [offsets] and across itself by its entry in [acrossOffsets];
 * a slice past the last entry of a list does not move that way. With no [offsets] the sprite draws as one quad. The
 * slices keep the draw offset, the far-half draw, the flip and the color. Several sprites can share one object.
 */
class SpriteSliceOffsets {

    companion object {
        private const val VERTEX_STRIDE = 5
        private const val QUAD_SIZE = 4 * VERTEX_STRIDE
        private const val X = 0
        private const val Y = 1
        private const val C = 2
        private const val U = 3
        private const val V = 4
        private const val BOTTOM_LEFT = 0
        private const val TOP_LEFT = VERTEX_STRIDE
        private const val BOTTOM_RIGHT = 3 * VERTEX_STRIDE
        private val slice = FloatArray(QUAD_SIZE)
    }

    var sliceSize = 1f
    var axis = SliceAxis.ROWS
    val offsets = GdxFloatArray()
    val acrossOffsets = GdxFloatArray()

    /** Throws [SpriteSliceRotationException] when the sprite's rotation is off a 90-degree step. */
    internal fun draw(drawer: Batch, sprite: GameSprite, offsetX: Float, offsetY: Float) {
        if (sprite.rotation % 90f != 0f) throw SpriteSliceRotationException(sprite.rotation)
        val quad = sprite.vertices
        var minX = quad[X]
        var maxX = quad[X]
        var minY = quad[Y]
        var maxY = quad[Y]
        for (i in VERTEX_STRIDE until QUAD_SIZE step VERTEX_STRIDE) {
            minX = minOf(minX, quad[i + X])
            maxX = maxOf(maxX, quad[i + X])
            minY = minOf(minY, quad[i + Y])
            maxY = maxOf(maxY, quad[i + Y])
        }
        val rows = axis == SliceAxis.ROWS
        val start = if (rows) minY else minX
        val end = if (rows) maxY else maxX
        val count = MathUtils.ceil((end - start) / sliceSize - MathUtils.FLOAT_ROUNDING_ERROR)
        for (i in 0 until count) {
            val from = start + i * sliceSize
            val to = minOf(from + sliceSize, end)
            val offset = if (i < offsets.size) offsets[i] else 0f
            val across = if (i < acrossOffsets.size) acrossOffsets[i] else 0f
            val left = if (rows) minX else from
            val right = if (rows) maxX else to
            val bottom = if (rows) from else minY
            val top = if (rows) to else maxY
            for (corner in 0 until 4) putCorner(
                quad = quad,
                index = corner,
                x = if (corner < 2) left else right,
                y = if (corner == 1 || corner == 2) top else bottom,
                shiftX = offsetX + if (rows) offset else across,
                shiftY = offsetY + if (rows) across else offset
            )
            drawer.draw(sprite.texture, slice, 0, QUAD_SIZE)
        }
    }

    private fun putCorner(quad: FloatArray, index: Int, x: Float, y: Float, shiftX: Float, shiftY: Float) {
        val originX = quad[BOTTOM_LEFT + X]
        val originY = quad[BOTTOM_LEFT + Y]
        val alongUX = quad[BOTTOM_RIGHT + X] - originX
        val alongUY = quad[BOTTOM_RIGHT + Y] - originY
        val alongVX = quad[TOP_LEFT + X] - originX
        val alongVY = quad[TOP_LEFT + Y] - originY
        val lengthU = alongUX * alongUX + alongUY * alongUY
        val lengthV = alongVX * alongVX + alongVY * alongVY
        val a = if (lengthU == 0f) 0f else ((x - originX) * alongUX + (y - originY) * alongUY) / lengthU
        val b = if (lengthV == 0f) 0f else ((x - originX) * alongVX + (y - originY) * alongVY) / lengthV
        val to = index * VERTEX_STRIDE
        slice[to + X] = x + shiftX
        slice[to + Y] = y + shiftY
        slice[to + C] = quad[BOTTOM_LEFT + C]
        slice[to + U] = quad[BOTTOM_LEFT + U] + a * (quad[BOTTOM_RIGHT + U] - quad[BOTTOM_LEFT + U]) +
            b * (quad[TOP_LEFT + U] - quad[BOTTOM_LEFT + U])
        slice[to + V] = quad[BOTTOM_LEFT + V] + a * (quad[BOTTOM_RIGHT + V] - quad[BOTTOM_LEFT + V]) +
            b * (quad[TOP_LEFT + V] - quad[BOTTOM_LEFT + V])
    }
}
