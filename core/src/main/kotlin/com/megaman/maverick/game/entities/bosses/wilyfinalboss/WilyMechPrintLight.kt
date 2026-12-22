package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.megaman.maverick.game.ConstVals

/** The light of the cube printer: whole art px in the colors of the cube art, no alpha. */
object WilyMechPrintLight {

    val RED = Color.toFloatBits(248, 56, 0, 255)
    val ORANGE = Color.toFloatBits(252, 160, 68, 255)
    val YELLOW = Color.toFloatBits(248, 184, 0, 255)
    val WHITE = Color.toFloatBits(248, 248, 248, 255)

    private const val FRAMES_PER_SECOND = 60f

    /** The whole frame of a clock of [time] seconds, for the flicker. */
    fun frame(time: Float) = (time * FRAMES_PER_SECOND).toInt()

    /**
     * Fills [width] x [height] art px whose top left is ([x], [y]) art px from the game point ([left], [top]), y down.
     * It leaves the batch in [color].
     */
    fun fill(
        drawer: Batch,
        white: TextureRegion,
        color: Float,
        left: Float,
        top: Float,
        x: Int,
        y: Int,
        width: Int,
        height: Int
    ) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        drawer.packedColor = color
        drawer.draw(white, left + x * px, top - (y + height) * px, width * px, height * px)
    }
}
