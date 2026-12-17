package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Rectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.getBounds
import kotlin.math.max
import kotlin.math.min

/**
 * Draws all of itself until [clip] is called, and then only what the cuts leave of it. The sprite must not move after
 * [clip], and must not be rotated, flipped or drawn with offsets.
 */
internal class ClippedSprite : GameSprite() {

    private val piece = GameSprite()
    private var parts = OwnedArray { Rectangle() }
    private var spare = OwnedArray { Rectangle() }
    private var clipped = false
    private val terrainCut = Rectangle()

    fun unclip() {
        clipped = false
    }

    /** Hides the part of this sprite inside each plain [Block] (solid terrain), and not inside other block kinds. */
    fun clipAtTerrain() {
        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        for (i in 0 until blocks.size) {
            val block = blocks[i]
            if (block.javaClass != Block::class.java) continue
            val bounds = (block as Block).body.getBounds()
            clip(terrainCut.set(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight()))
        }
    }

    /** Hides the part of this sprite inside [cut], given in world units. */
    fun clip(cut: Rectangle) {
        if (!clipped) {
            clipped = true
            parts.clear()
            parts.add().set(x, y, width, height)
        }
        spare.clear()
        for (i in 0 until parts.size) keepOutside(
            whole = parts[i],
            cut = cut
        )
        parts = spare.also { spare = parts }
    }

    override fun draw(drawer: Batch) {
        if (!clipped) {
            super.draw(drawer)
            return
        }
        if (hidden || texture == null) return
        val uPerUnit = (u2 - u) / width
        val vPerUnit = (v2 - v) / height
        for (i in 0 until parts.size) {
            val part = parts[i]
            piece.set(this)
            piece.setBounds(part.x, part.y, part.width, part.height)
            // TODO: a flipped sprite needs u and v mirrored here, when a caller flips a clipped sprite
            piece.setRegion(
                u + (part.x - x) * uPerUnit,
                v2 - (part.y + part.height - y) * vPerUnit,
                u + (part.x + part.width - x) * uPerUnit,
                v2 - (part.y - y) * vPerUnit
            )
            piece.draw(drawer)
        }
    }

    private fun keepOutside(whole: Rectangle, cut: Rectangle) {
        if (!whole.overlaps(cut)) {
            spare.add().set(whole)
            return
        }
        val right = whole.x + whole.width
        val top = whole.y + whole.height
        val cutRight = cut.x + cut.width
        val cutTop = cut.y + cut.height
        if (cut.y > whole.y) spare.add().set(whole.x, whole.y, whole.width, cut.y - whole.y)
        if (cutTop < top) spare.add().set(whole.x, cutTop, whole.width, top - cutTop)

        val bandBottom = max(whole.y, cut.y)
        val bandHeight = min(top, cutTop) - bandBottom
        if (cut.x > whole.x) spare.add().set(whole.x, bandBottom, cut.x - whole.x, bandHeight)
        if (cutRight < right) spare.add().set(cutRight, bandBottom, right - cutRight, bandHeight)
    }
}
