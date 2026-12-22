package com.maverick.game.engine.drawables.pixels

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class PixelBufferTest : DescribeSpec({

    describe("a pixel buffer") {

        it("holds one RGBA int per pixel and makes no GL object before the first upload") {
            val buffer = PixelBuffer(256, 224)
            buffer.rgbaPixels.size shouldBe 256 * 224
            shouldThrow<IllegalStateException> { buffer.region }
        }

        it("needs a size above 0") {
            shouldThrow<IllegalArgumentException> { PixelBuffer(0, 4) }
        }

        it("takes only a source with one int per pixel") {
            shouldThrow<IllegalArgumentException> { PixelBuffer(4, 4).upload(IntArray(15)) }
        }

        it("can be disposed before the first upload") {
            PixelBuffer(4, 4).dispose()
        }
    }
})
