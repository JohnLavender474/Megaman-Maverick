package com.maverick.game.engine.drawables.fonts

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Position
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

private class LayoutCountingFont : BitmapFont(BitmapFontData(), Array.with(TextureRegion()), false) {

    var layouts = 0
    val colorAtLastLayout = Color()

    override fun getColor(): Color {
        val color = super.getColor()
        layouts++
        colorAtLastLayout.set(color)
        return color
    }
}

class BitmapFontHandleTest : DescribeSpec({

    describe("BitmapFontHandle.draw") {
        val batch = mockk<Batch>(relaxed = true)

        fun handle(font: BitmapFont, text: () -> String) = BitmapFontHandle(
            textSupplier = text,
            positionX = 0f,
            positionY = 0f,
            attachment = Position.BOTTOM_LEFT,
            font = font,
            drawingColor = Color(1f, 1f, 1f, 1f)
        )

        it("lays out once while the text and the colour stay the same") {
            val font = LayoutCountingFont()
            val handle = handle(font) { StringBuilder("POINTS: ").append(5).toString() }
            repeat(3) { handle.draw(batch) }
            font.layouts shouldBe 1
        }

        it("lays out again when the text changes") {
            val font = LayoutCountingFont()
            var points = 5
            val handle = handle(font) { "POINTS: $points" }
            handle.draw(batch)
            points = 6
            handle.draw(batch)
            font.layouts shouldBe 2
        }

        it("lays out again in the new colour when the colour or the alpha changes") {
            val font = LayoutCountingFont()
            val handle = handle(font) { "READY" }
            handle.draw(batch)
            handle.drawingColor.set(1f, 0f, 0f, 1f)
            handle.draw(batch)
            font.layouts shouldBe 2
            font.colorAtLastLayout shouldBe Color(1f, 0f, 0f, 1f)
            handle.alpha = 0.5f
            handle.draw(batch)
            font.layouts shouldBe 3
            font.colorAtLastLayout shouldBe Color(1f, 0f, 0f, 0.5f)
        }
    }
})
