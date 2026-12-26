package com.megaman.maverick.game

import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.drawables.fonts.BitmapFontHandle
import io.mockk.every
import io.mockk.mockkObject

/** Gives each font handle a real font with no glyphs: `loadFont` needs the FreeType natives. */
fun mockFontLoading() {
    val pages = Array<TextureRegion>()
    pages.add(TextureRegion(testTexture(), 0, 0, 1, 1))
    val font = BitmapFont(BitmapFontData(), pages, true)
    mockkObject(BitmapFontHandle.Companion)
    every {
        BitmapFontHandle.loadFont(
            fontSource = any(),
            fontSize = any()
        )
    } returns font
}
