package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.enemies.starkner.STARKNER_DIRECTIONS
import com.megaman.maverick.game.entities.enemies.starkner.STARKNER_DIRECTION_DEGREES
import com.megaman.maverick.game.entities.enemies.starkner.StarknerTurnFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerDirectionIndex
import com.megaman.maverick.game.entities.enemies.starkner.starknerTurnFrame
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private val FRAME_ANGLES = floatArrayOf(0f, 22.5f, 45f)

class StarknerTurnTest : DescribeSpec({

    describe("starknerTurnFrame") {
        it("draws each of the 16 directions from one of the 3 angle frames, a flip and a 90° step") {
            val out = StarknerTurnFrame()
            for (direction in 0 until STARKNER_DIRECTIONS) {
                starknerTurnFrame(direction, out)

                (out.frame in 0..2) shouldBe true
                (out.rotation % 90f) shouldBe 0f
                val frameAngle = if (out.flipX) -FRAME_ANGLES[out.frame] else FRAME_ANGLES[out.frame]
                val drawnTenths = Math.floorMod(Math.round((out.rotation + frameAngle) * 10f), 3600)
                drawnTenths shouldBe Math.round(direction * STARKNER_DIRECTION_DEGREES * 10f)
            }
        }

        it("wraps any direction index into the 16 directions") {
            val a = starknerTurnFrame(-1, StarknerTurnFrame())
            val b = starknerTurnFrame(15, StarknerTurnFrame())

            a.frame shouldBe b.frame
            a.flipX shouldBe b.flipX
            a.rotation shouldBe b.rotation
        }
    }

    describe("starknerDirectionIndex") {
        it("steps every 22.5 degrees, clockwise below 0") {
            starknerDirectionIndex(0f) shouldBe 0
            starknerDirectionIndex(22.4f) shouldBe 0
            starknerDirectionIndex(22.6f) shouldBe 1
            starknerDirectionIndex(-1f) shouldBe 15
            starknerDirectionIndex(360f + 45f) shouldBe 2
        }
    }

    describe("NesPixelGrid.snap") {
        it("snaps to whole NES px of 2 game px") {
            NesPixelGrid.snap(3.3f) shouldBe 4f
            NesPixelGrid.snap(2.9f) shouldBe 2f
            NesPixelGrid.snap(-0.9f) shouldBe 0f
            NesPixelGrid.snap(Vector2(7.1f, -5.2f)) shouldBe Vector2(8f, -6f)
        }
    }
})
