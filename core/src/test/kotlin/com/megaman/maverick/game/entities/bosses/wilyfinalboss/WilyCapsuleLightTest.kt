package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.drawables.backgrounds.HangarLights
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.hypot

class WilyCapsuleLightTest : DescribeSpec({

    fun radii(step: Int) = (0 until WilyCapsuleLight.CIRCLES).map {
        WilyCapsuleLight.radius(
            circle = it,
            step = step
        )
    }

    fun reach(circle: Int, step: Int) =
        hypot(WilyCapsuleLight.x(circle).toFloat(), WilyCapsuleLight.y(circle).toFloat()).toInt() +
            WilyCapsuleLight.radius(
                circle = circle,
                step = step
            )

    describe("capsule light") {
        it("fits in the lights of the hangar") {
            WilyCapsuleLight.CIRCLES shouldBeLessThanOrEqual HangarLights.CAPACITY
        }

        it("changes at every step, also where its loop starts again") {
            for (step in 0 until WilyCapsuleLight.STEPS) radii(step) shouldNotBe radii(step + 1)
            radii(WilyCapsuleLight.STEPS) shouldBe radii(0)
        }

        it("reaches unevenly far around the capsule, and never goes out or floods the room") {
            for (step in 0 until WilyCapsuleLight.STEPS) {
                val reaches = (1 until WilyCapsuleLight.CIRCLES).map {
                    reach(
                        circle = it,
                        step = step
                    )
                }
                (reaches.max() - reaches.min() >= 4) shouldBe true
                reaches.max() shouldBeInRange 56..80
            }
        }

        it("holds each step for its duration") {
            WilyCapsuleLight.step(0f) shouldBe 0
            WilyCapsuleLight.step(WilyCapsuleLight.STEP_DUR * 2.5f) shouldBe 2
        }
    }
})
