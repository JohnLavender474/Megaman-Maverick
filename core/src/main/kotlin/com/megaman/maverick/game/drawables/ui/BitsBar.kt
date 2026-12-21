package com.megaman.maverick.game.drawables.ui

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.IDrawable
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.TextureAsset
import kotlin.math.min

class BitsBar(
    private val assMan: AssetManager,
    private val bitRegion: String,
    private val x: Float,
    private val y: Float,
    private val countSupplier: () -> Int,
    private val maxSupplier: () -> Int = { ConstVals.STANDARD_MAX_STAT_BITS },
) : Initializable, IDrawable<Batch> {

    private lateinit var blackBackground: GameSprite
    private val bitSprites = Array<GameSprite>()

    companion object {
        val DEDUCTED_BIT_COLOR: Color = Color(1f, 0.15f, 0.15f, 1f)
    }

    /** Set before draw(): the alpha of the whole bar. */
    var alpha = 1f

    /** Set before draw(): the bits from the current count up to this exclusive index draw red, as just deducted. */
    var deductedBitsEnd = 0

    /** Set before draw(): false in the off phases of the blink; the deducted bits then draw nothing. */
    var deductedBitsShown = true

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return

        try {
            for (i in 0 until ConstVals.STANDARD_MAX_STAT_BITS) {
                val bit = GameSprite(assMan.getTextureRegion(TextureAsset.BITS.source, bitRegion))
                bit.setSize(ConstVals.STAT_BIT_WIDTH * ConstVals.PPM, ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM)
                bit.setPosition(x, y + i * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM)
                bitSprites.add(bit)
            }

            blackBackground = GameSprite(assMan.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.BLACK))
            blackBackground.setPosition(x, y)

            initialized = true
        } catch (e: Exception) {
            throw Exception("Failed to create bits bar for bitRegion=$bitRegion", e)
        }
    }

    fun getUiBounds(out: GameRectangle): GameRectangle = out.set(
        x = x,
        y = y,
        width = ConstVals.STAT_BIT_WIDTH * ConstVals.PPM,
        height = maxSupplier() * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM
    )

    override fun draw(drawer: Batch) {
        blackBackground.setSize(
            ConstVals.STAT_BIT_WIDTH * ConstVals.PPM,
            maxSupplier() * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM
        )
        blackBackground.setAlpha(alpha)
        blackBackground.draw(drawer)

        val count = min(countSupplier(), maxSupplier())
        for (i in 0 until count) {
            val bit = bitSprites[i]
            bit.setColor(1f, 1f, 1f, alpha)
            bit.draw(drawer)
        }
        if (deductedBitsShown) for (i in count until min(deductedBitsEnd, maxSupplier())) {
            val bit = bitSprites[i]
            bit.color = DEDUCTED_BIT_COLOR
            bit.draw(drawer)
        }
    }
}
