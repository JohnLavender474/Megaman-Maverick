package com.maverick.game.engine.drawables.pixels

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class PixelBufferTest : DescribeSpec({

    describe("a pixel buffer") {

        it("holds one int per pixel in RGBA8888 and makes no GL object before the first upload") {
            val buffer = PixelBuffer(256, 224, PixelBufferFormat.RGBA8888)
            buffer.rgbaPixels.size shouldBe 256 * 224
            shouldThrow<IllegalStateException> { buffer.alphaPixels }
            shouldThrow<IllegalStateException> { buffer.region }
        }

        it("holds one byte per pixel in ALPHA") {
            val buffer = PixelBuffer(40, 36, PixelBufferFormat.ALPHA)
            buffer.alphaPixels.size shouldBe 40 * 36
            shouldThrow<IllegalStateException> { buffer.rgbaPixels }
        }

        it("needs a size above 0") {
            shouldThrow<IllegalArgumentException> { PixelBuffer(0, 4, PixelBufferFormat.ALPHA) }
        }

        it("can be disposed before the first upload") {
            PixelBuffer(4, 4, PixelBufferFormat.RGBA8888).dispose()
        }
    }
})
