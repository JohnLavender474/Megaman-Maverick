package com.maverick.game.engine.drawables.sprites

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sorting.IComparableDrawable

open class GameSprite(
    override val priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
    var hidden: Boolean = false
) : Sprite(), IComparableDrawable<Batch> {

    constructor(
        texture: Texture,
        priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
        hidden: Boolean = false
    ) : this(priority, hidden) {
        setTexture(texture)
    }

    constructor(
        textureRegion: TextureRegion,
        priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
        hidden: Boolean = false
    ) : this(priority, hidden) {
        setRegion(textureRegion)
    }

    constructor(
        textureRegion: TextureRegion,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
        hidden: Boolean = false
    ) : this(priority, hidden) {
        setRegion(textureRegion)
        setPosition(x, y)
        setSize(width, height)
    }

    constructor(
        texture: Texture,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        priority: DrawingPriority = DrawingPriority(DrawingSection.PLAYGROUND, 0),
        hidden: Boolean = false
    ) : this(priority, hidden) {
        setTexture(texture)
        setPosition(x, y)
        setSize(width, height)
    }

    companion object {
        private const val X1 = 0
        private const val Y1 = 1
        private const val VERTEX_STRIDE = 5
        private const val VERTICES_SIZE = 4 * VERTEX_STRIDE
        private val shiftedVertices = FloatArray(VERTICES_SIZE)
    }

    /** False for a sprite that does not move with its entity's body, for example a part fixed to the room. */
    var usesBodyDrawOffset = true

    var drawOffsetX = 0f
    var drawOffsetY = 0f
    var wrapOffsetX = 0f
    var sliceOffsets: SpriteSliceOffsets? = null

    /** A subclass that overrides this without calling super ignores [sliceOffsets]. */
    override fun draw(drawer: Batch) {
        if (hidden || texture == null) return
        drawShifted(drawer, drawOffsetX, drawOffsetY)
        if (wrapOffsetX != 0f) drawShifted(drawer, drawOffsetX + wrapOffsetX, drawOffsetY)
    }

    private fun drawShifted(drawer: Batch, offsetX: Float, offsetY: Float) {
        val slices = sliceOffsets
        if (slices != null && !slices.offsets.isEmpty) {
            slices.draw(
                drawer = drawer,
                sprite = this,
                offsetX = offsetX,
                offsetY = offsetY
            )
            return
        }
        if (offsetX == 0f && offsetY == 0f) {
            drawer.draw(texture, getVertices(), 0, VERTICES_SIZE)
            return
        }
        getVertices().copyInto(shiftedVertices)
        for (i in 0 until VERTICES_SIZE step VERTEX_STRIDE) {
            shiftedVertices[i + X1] += offsetX
            shiftedVertices[i + Y1] += offsetY
        }
        drawer.draw(texture, shiftedVertices, 0, VERTICES_SIZE)
    }

    override fun compareTo(other: IComparableDrawable<Batch>) = priority.compareTo(other.priority)
}
