package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyShipFlightFxTest : DescribeSpec({

    fun WilyShipFlightFx.shown() = (0 until afterimages.size).map { afterimages[it] }.filter { visible(it) }

    var x = 0f

    fun WilyShipFlightFx.fly(ticks: Int, flying: Boolean = true) = repeat(ticks) {
        update(
            delta = STEP,
            flying = flying,
            x = ++x,
            y = 50f,
            flipX = true,
            inTiltPose = false
        )
    }

    describe("afterimages") {
        it("keeps at most 2 alive in fast flight and leaves each where it spawned") {
            val fx = WilyShipFlightFx()
            repeat(10) {
                fx.fly(3)
                (fx.shown().size <= 2) shouldBe true
            }
            fx.shown().map { it.x }.distinct().size shouldBe fx.shown().size
            fx.shown().isNotEmpty() shouldBe true
        }

        it("are gone 0.1 s after the flight ends") {
            val fx = WilyShipFlightFx()
            fx.fly(12)
            fx.fly(
                ticks = 7,
                flying = false
            )
            fx.shown().size shouldBe 0
        }
    }

    describe("launch boom") {
        it("plays once for 0.3 s") {
            val fx = WilyShipFlightFx()
            fx.boomVisible shouldBe false
            fx.launch(
                x = 1f,
                y = 2f,
                flipX = false
            )
            fx.boomVisible shouldBe true
            fx.fly(
                ticks = 20,
                flying = false
            )
            fx.boomVisible shouldBe false
        }
    }

    describe("pull-back") {
        it("grows against the travel in whole NES px") {
            WilyShipFlightFx.pullBack(
                delayRatio = 0.5f,
                movingRight = true
            ) shouldBe -4f
            WilyShipFlightFx.pullBack(
                delayRatio = 0.99f,
                movingRight = false
            ) shouldBe 7f
            WilyShipFlightFx.pullBack(
                delayRatio = 0f,
                movingRight = true
            ) shouldBe 0f
        }
    }
})
