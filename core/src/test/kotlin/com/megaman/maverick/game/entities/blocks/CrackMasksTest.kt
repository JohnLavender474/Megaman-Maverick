package com.megaman.maverick.game.entities.blocks

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.io.File
import javax.imageio.ImageIO

private const val CRACK_FRAMES_DIR = "../assets/sprites/frames/Platforms1/CrackableBlock"
private const val OPEN_ARGB = 0xFF000000.toInt()

class CrackMasksTest : DescribeSpec({

    describe("CrackMasks") {
        for (stage in 1..WallCracks.MAX_STAGE) {
            it("is open exactly on the opaque black pixels of crack_grow_$stage.png") {
                val strip = ImageIO.read(File("$CRACK_FRAMES_DIR/crack_grow_$stage.png"))
                strip.width shouldBe CrackMasks.SIZE
                strip.height shouldBe CrackMasks.SIZE * WallCrack.GROWTH_FRAMES
                var open = 0
                for (frame in 0 until WallCrack.GROWTH_FRAMES) for (row in 0 until CrackMasks.SIZE)
                    for (depth in 0 until CrackMasks.SIZE) {
                        val pixelOpen = strip.getRGB(depth, frame * CrackMasks.SIZE + row) == OPEN_ARGB
                        if (pixelOpen) open++
                        withClue("stage $stage frame $frame row $row depth $depth") {
                            CrackMasks.isOpen(stage, frame, row, depth) shouldBe pixelOpen
                        }
                    }
                open shouldBeGreaterThan 0
            }
        }

        it("is closed outside the 16 x 16 decal") {
            for (row in -1..CrackMasks.SIZE) {
                CrackMasks.isOpen(3, 4, row, -1).shouldBeFalse()
                CrackMasks.isOpen(3, 4, row, CrackMasks.SIZE).shouldBeFalse()
            }
            for (depth in 0 until CrackMasks.SIZE) {
                CrackMasks.isOpen(3, 4, -1, depth).shouldBeFalse()
                CrackMasks.isOpen(3, 4, CrackMasks.SIZE, depth).shouldBeFalse()
            }
        }
    }
})
