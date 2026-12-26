package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.maverick.game.engine.drawables.sprites.GameSprite

/** Draws the part of a sprite that is in a rectangle, tinted in one color, at any rotation, scale or flip. */
internal class FlatSpriteClipper {

    companion object {
        /** A quad cut by the four sides of a rectangle has at most this many corners. */
        private const val MAX_POINTS = 8

        private const val X = 0
        private const val Y = 1
        private const val U = 2
        private const val V = 3
        private const val POINT_STRIDE = 4

        private const val VERTEX_STRIDE = 5
        private const val QUAD_SIZE = 4 * VERTEX_STRIDE
    }

    private var points = FloatArray(MAX_POINTS * POINT_STRIDE)
    private var clipped = FloatArray(MAX_POINTS * POINT_STRIDE)
    private var count = 0

    private val quad = FloatArray(QUAD_SIZE)

    fun draw(drawer: Batch, sprite: GameSprite, color: Float, minX: Float, maxX: Float, minY: Float, maxY: Float) {
        load(sprite)
        clip(Y, maxY, 1f)
        clip(Y, minY, -1f)
        clip(X, maxX, 1f)
        clip(X, minX, -1f)

        var i = 1
        while (i + 1 < count) {
            putVertex(0, 0, color)
            putVertex(1, i, color)
            putVertex(2, i + 1, color)
            putVertex(3, minOf(i + 2, count - 1), color)
            drawer.draw(sprite.texture, quad, 0, QUAD_SIZE)
            i += 2
        }
    }

    // TODO: a sprite with GameSprite.sliceOffsets (Megaman in a black hole's pull) draws here unsliced, so its mud
    //  silhouette stays straight; seen only if a black hole and mud share a room (item 208, #570)
    private fun load(sprite: GameSprite) {
        val vertices = sprite.vertices
        count = 4
        for (i in 0 until count) {
            val from = i * VERTEX_STRIDE
            val to = i * POINT_STRIDE
            points[to + X] = vertices[from] + sprite.drawOffsetX
            points[to + Y] = vertices[from + 1] + sprite.drawOffsetY
            points[to + U] = vertices[from + 3]
            points[to + V] = vertices[from + 4]
        }
    }

    /** Keeps the side of [limit] on [axis] that is below it for a [sign] of 1, and above it for -1. */
    private fun clip(axis: Int, limit: Float, sign: Float) {
        var size = 0
        for (i in 0 until count) {
            val from = i * POINT_STRIDE
            val to = (i + 1) % count * POINT_STRIDE
            val fromDepth = (limit - points[from + axis]) * sign
            val toDepth = (limit - points[to + axis]) * sign
            if (fromDepth >= 0f) {
                points.copyInto(clipped, size * POINT_STRIDE, from, from + POINT_STRIDE)
                size++
            }
            if (fromDepth > 0f && toDepth < 0f || fromDepth < 0f && toDepth > 0f) {
                val alpha = fromDepth / (fromDepth - toDepth)
                val offset = size * POINT_STRIDE
                for (k in 0 until POINT_STRIDE)
                    clipped[offset + k] = points[from + k] + (points[to + k] - points[from + k]) * alpha
                clipped[offset + axis] = limit
                size++
            }
        }
        val swap = points
        points = clipped
        clipped = swap
        count = size
    }

    private fun putVertex(vertex: Int, point: Int, color: Float) {
        val to = vertex * VERTEX_STRIDE
        val from = point * POINT_STRIDE
        quad[to] = points[from + X]
        quad[to + 1] = points[from + Y]
        quad[to + 2] = color
        quad[to + 3] = points[from + U]
        quad[to + 4] = points[from + V]
    }
}
