package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class WilyCapsuleCannonsTest : DescribeSpec({

    describe("the charge-up") {
        it("climbs 6 stages over the last fifth of the phase 2 clock") {
            WilyCapsuleCannons.phase2ChargeUpProgress(0.8f) shouldBe (0f plusOrMinus 0.0001f)
            WilyCapsuleCannons.phase2ChargeUpProgress(0.9f) shouldBe (0.5f plusOrMinus 0.0001f)
            WilyCapsuleCannons.chargeUpFrame(
                progress = 0f,
                artClock = 0f
            ) shouldBe 0
            WilyCapsuleCannons.chargeUpFrame(
                progress = 0.5f,
                artClock = 0f
            ) shouldBe 6
            WilyCapsuleCannons.chargeUpFrame(
                progress = 1f,
                artClock = 0f
            ) shouldBe 10
        }

        it("flickers between the 2 frames of a stage on the art clock, also while the cannon clock holds") {
            WilyCapsuleCannons.chargeUpFrame(
                progress = 0.2f,
                artClock = 0.01f
            ) shouldBe 2
            WilyCapsuleCannons.chargeUpFrame(
                progress = 0.2f,
                artClock = 0.06f
            ) shouldBe 3
            WilyCapsuleCannons.chargeUpFrame(
                progress = 0.2f,
                artClock = 0.11f
            ) shouldBe 2
        }
    }

    describe("the launch muzzle") {
        it("plays its 7 frames once and holds the last") {
            WilyCapsuleCannons.launchMuzzleFrame(0f) shouldBe 0
            WilyCapsuleCannons.launchMuzzleFrame(0.16f) shouldBe 3
            WilyCapsuleCannons.launchMuzzleFrame(1f) shouldBe WilyCapsuleCannonStrip.LAUNCH_MUZZLE.frames - 1
        }
    }

    describe("the idle smolder") {
        it("loops its 4 frames") {
            WilyCapsuleCannons.idleFrame(0.1f) shouldBe 0
            WilyCapsuleCannons.idleFrame(0.7f) shouldBe 3
            WilyCapsuleCannons.idleFrame(0.9f) shouldBe 0
        }
    }
})
