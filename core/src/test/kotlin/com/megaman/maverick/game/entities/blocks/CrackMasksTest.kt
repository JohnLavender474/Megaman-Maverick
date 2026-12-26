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
                strip.width shouldBe CrackMasks.ART_SIZE
                strip.height shouldBe CrackMasks.ART_SIZE * WallCrack.GROWTH_FRAMES
                var open = 0
                for (frame in 0 until WallCrack.GROWTH_FRAMES) for (row in 0 until CrackMasks.ART_SIZE)
                    for (depth in 0 until CrackMasks.ART_SIZE) {
                        val pixelOpen = strip.getRGB(depth, frame * CrackMasks.ART_SIZE + row) == OPEN_ARGB
                        if (pixelOpen) open++
                        withClue("stage $stage frame $frame row $row depth $depth") {
                            CrackMasks.isOpen(
                                stage = stage,
                                frame = frame,
                                row = row,
                                depth = depth
                            ) shouldBe pixelOpen
                        }
                    }
                open shouldBeGreaterThan 0
            }
        }

        it("is closed outside the 16 x 16 decal") {
            for (row in -1..CrackMasks.ART_SIZE) {
                CrackMasks.isOpen(
                    stage = 3,
                    frame = 4,
                    row = row,
                    depth = -1
                ).shouldBeFalse()
                CrackMasks.isOpen(
                    stage = 3,
                    frame = 4,
                    row = row,
                    depth = CrackMasks.ART_SIZE
                ).shouldBeFalse()
            }
            for (depth in 0 until CrackMasks.ART_SIZE) {
                CrackMasks.isOpen(
                    stage = 3,
                    frame = 4,
                    row = -1,
                    depth = depth
                ).shouldBeFalse()
                CrackMasks.isOpen(
                    stage = 3,
                    frame = 4,
                    row = CrackMasks.ART_SIZE,
                    depth = depth
                ).shouldBeFalse()
            }
        }
    }
})
