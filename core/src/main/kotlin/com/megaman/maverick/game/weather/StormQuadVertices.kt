package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.Color
import com.maverick.game.engine.common.enums.Facing

/** [StormQuads] as the vertices of a sprite batch, in game pixels of the world and in white, in the same order. */
class StormQuadVertices {

    companion object {
        const val FLOATS_PER_VERTEX = 5
        const val FLOATS_PER_QUAD = 4 * FLOATS_PER_VERTEX
        private const val INITIAL_CAPACITY = 1024
    }

    var values = FloatArray(INITIAL_CAPACITY * FLOATS_PER_QUAD)
        private set

    fun set(quads: StormQuads, regions: StormSheetRegions, wind: Facing) {
        val floats = quads.size * FLOATS_PER_QUAD
        if (floats > values.size) values = FloatArray(maxOf(floats, 2 * values.size))
        for (i in 0 until quads.size) setQuad(
            index = i,
            quads = quads,
            regions = regions,
            wind = wind
        )
    }

    private fun setQuad(index: Int, quads: StormQuads, regions: StormSheetRegions, wind: Facing) {
        val sheet = quads.sheetOrdinal(index)
        val frame = quads.frame(index)
        val width = quads.width(index)
        val height = quads.height(index)
        val fillsWithSheet = sheet == StormSheet.VEIL_DARK.ordinal
        val worldLeft = StormRoomRects.worldLeft(
            windLeft = quads.left(index),
            width = width,
            wind = wind
        )
        val scale = StormRoomMap.GAME_PX_PER_NES_PX
        val left = worldLeft * scale
        val bottom = -(quads.top(index) + height) * scale
        val right = left + width * scale
        val top = bottom + height * scale

        val regionLeft = regions.left(
            sheetOrdinal = sheet,
            frame = frame
        ) + quads.sheetX(index)
        val regionTop = regions.top(
            sheetOrdinal = sheet,
            frame = frame
        ) + quads.sheetY(index)
        val regionRight = regionLeft + if (fillsWithSheet) StormSheet.VEIL_DARK.width else width
        val regionBottom = regionTop + if (fillsWithSheet) StormSheet.VEIL_DARK.height else height
        val isMirrored = wind == Facing.RIGHT
        val leftU = (if (isMirrored) regionRight else regionLeft) * regions.texelWidth
        val rightU = (if (isMirrored) regionLeft else regionRight) * regions.texelWidth
        val topV = regionTop * regions.texelHeight
        val bottomV = regionBottom * regions.texelHeight

        val at = index * FLOATS_PER_QUAD
        setVertex(
            at = at,
            x = left,
            y = bottom,
            u = leftU,
            v = bottomV
        )
        setVertex(
            at = at + FLOATS_PER_VERTEX,
            x = left,
            y = top,
            u = leftU,
            v = topV
        )
        setVertex(
            at = at + 2 * FLOATS_PER_VERTEX,
            x = right,
            y = top,
            u = rightU,
            v = topV
        )
        setVertex(
            at = at + 3 * FLOATS_PER_VERTEX,
            x = right,
            y = bottom,
            u = rightU,
            v = bottomV
        )
    }

    private fun setVertex(at: Int, x: Float, y: Float, u: Float, v: Float) {
        values[at] = x
        values[at + 1] = y
        values[at + 2] = Color.WHITE_FLOAT_BITS
        values[at + 3] = u
        values[at + 4] = v
    }
}
