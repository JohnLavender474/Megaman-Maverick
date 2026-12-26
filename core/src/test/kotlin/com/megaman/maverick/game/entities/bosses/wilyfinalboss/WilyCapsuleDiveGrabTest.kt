package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val ROOM = GameRectangle(
    x = 0f,
    y = 0f,
    width = 16f * T,
    height = 14f * T
)

/** The grab x (tiles) of the claw on the [leftClaw] side, NaN for none. */
private fun grab(leftClaw: Boolean, hullX: Float, megamanX: Float) = WilyCapsuleDiveGrab.grabX(
    leftClaw = leftClaw,
    hullX = hullX * T,
    megamanX = megamanX * T,
    room = ROOM
) / T

class WilyCapsuleDiveGrabTest : DescribeSpec({

    it("grabs 4 tiles out on each side when Mega Man is clear of the spot") {
        grab(
            leftClaw = true,
            hullX = 8f,
            megamanX = 8f
        ) shouldBe (4f plusOrMinus 0.001f)
        grab(
            leftClaw = false,
            hullX = 8f,
            megamanX = 8f
        ) shouldBe (12f plusOrMinus 0.001f)
    }

    it("moves a grab to the nearest spot 2 tiles from Mega Man when he stands on the preferred spot") {
        grab(
            leftClaw = true,
            hullX = 8f,
            megamanX = 4.5f
        ) shouldBe (2.5f plusOrMinus 0.001f)
        grab(
            leftClaw = false,
            hullX = 8f,
            megamanX = 11.5f
        ) shouldBe (13.5f plusOrMinus 0.001f)
    }

    it("gives no grab when no spot on that side is clear of Mega Man") {
        grab(
            leftClaw = true,
            hullX = 5.5f,
            megamanX = 3f
        ).isNaN() shouldBe true
        grab(
            leftClaw = false,
            hullX = 5.5f,
            megamanX = 3f
        ) shouldBe (9.5f plusOrMinus 0.001f)
    }

    it("never grabs within 2 tiles of Mega Man, off its side of the hull or into the wall margins") {
        var grabs = 0
        var hullX = 4f
        while (hullX <= 12f) {
            var megamanX = 1f
            while (megamanX <= 15f) {
                for (leftClaw in listOf(true, false)) {
                    val x = grab(
                        leftClaw = leftClaw,
                        hullX = hullX,
                        megamanX = megamanX
                    )
                    if (x.isNaN()) continue
                    grabs++
                    withClue("hull $hullX, Mega Man $megamanX, left $leftClaw: grab $x") {
                        abs(x - megamanX) shouldBeGreaterThanOrEqual WilyCapsuleDiveGrab.CLEARANCE - 0.001f
                        val out = if (leftClaw) hullX - x else x - hullX
                        out shouldBeGreaterThanOrEqual WilyCapsuleDiveGrab.MIN_OFFSET - 0.001f
                        x shouldBeGreaterThanOrEqual WilyCapsuleDiveGrab.WALL_MARGIN - 0.001f
                        x shouldBeLessThanOrEqual 16f - WilyCapsuleDiveGrab.WALL_MARGIN + 0.001f
                    }
                }
                megamanX += 0.25f
            }
            hullX += 0.5f
        }
        grabs shouldBeGreaterThan 500
    }
})
