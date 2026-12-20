package com.maverick.game.engine.drawables.sprites

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.badlogic.gdx.utils.FloatArray as GdxFloatArray

enum class SliceAxis {
    /** Rows from the bottom of the drawn quad up; each row moves along x. */
    ROWS,

    /** Columns from the left of the drawn quad; each column moves along y. */
    COLUMNS
}

/**
 * A sprite that can draw its quad as slices of [sliceSize] world units along [sliceAxis], each moved along itself by
 * its entry in [sliceOffsets]; a slice past the last entry does not move. With no offsets it draws as one quad, as a
 * [GameSprite] does. The slices keep the draw offset, the far-half draw, the flip and the color.
 */
open class SlicedGameSprite(
    priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
    hidden: Boolean = false
) : GameSprite(priority, hidden) {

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
    var sliceAxis = SliceAxis.ROWS
    val sliceOffsets = GdxFloatArray()

    private var shiftX = 0f
    private var shiftY = 0f

    /** Throws [SpriteSliceRotationException] when it has [sliceOffsets] and the rotation is off a 90-degree step. */
    override fun draw(drawer: Batch) {
        if (sliceOffsets.isEmpty) {
            super.draw(drawer)
            return
        }
        if (hidden || texture == null) return
        if (rotation % 90f != 0f) throw SpriteSliceRotationException(rotation)
        drawSlices(
            drawer = drawer,
            offsetX = drawOffsetX,
            offsetY = drawOffsetY
        )
        if (wrapOffsetX != 0f) drawSlices(
            drawer = drawer,
            offsetX = drawOffsetX + wrapOffsetX,
            offsetY = drawOffsetY
        )
    }

    private fun drawSlices(drawer: Batch, offsetX: Float, offsetY: Float) {
        val quad = vertices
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
        val rows = sliceAxis == SliceAxis.ROWS
        val start = if (rows) minY else minX
        val end = if (rows) maxY else maxX
        val count = MathUtils.ceil((end - start) / sliceSize - MathUtils.FLOAT_ROUNDING_ERROR)
        for (i in 0 until count) {
            val from = start + i * sliceSize
            val to = minOf(from + sliceSize, end)
            val offset = if (i < sliceOffsets.size) sliceOffsets[i] else 0f
            shiftX = if (rows) offsetX + offset else offsetX
            shiftY = if (rows) offsetY else offsetY + offset
            val left = if (rows) minX else from
            val right = if (rows) maxX else to
            val bottom = if (rows) from else minY
            val top = if (rows) to else maxY
            for (corner in 0 until 4) putCorner(
                quad = quad,
                index = corner,
                x = if (corner < 2) left else right,
                y = if (corner == 1 || corner == 2) top else bottom
            )
            drawer.draw(texture, slice, 0, QUAD_SIZE)
        }
    }

    private fun putCorner(quad: FloatArray, index: Int, x: Float, y: Float) {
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
