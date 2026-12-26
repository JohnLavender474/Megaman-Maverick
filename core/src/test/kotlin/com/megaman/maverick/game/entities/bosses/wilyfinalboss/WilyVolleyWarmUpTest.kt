package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class WilyVolleyWarmUpTest : DescribeSpec({

    describe("volley warm-up") {
        it("starts ${WilyVolleyWarmUp.LEAD} s before the shot") {
            WilyVolleyWarmUp.beforeShot(WilyVolleyWarmUp.LEAD + 0.01f) shouldBe WilyVolleyWarmUp.NONE
            WilyVolleyWarmUp.beforeShot(WilyVolleyWarmUp.LEAD) shouldBe 0f
            WilyVolleyWarmUp.beforeShot(0.1f) shouldBe (0.3f plusOrMinus 1e-5f)
            WilyVolleyWarmUp.beforeShot(0f) shouldBe WilyVolleyWarmUp.LEAD
        }

        it("ends when the jaw has closed, ${WilyVolleyWarmUp.JAW_DUR} s after its start") {
            WilyVolleyWarmUp.afterShot(0f) shouldBe WilyVolleyWarmUp.LEAD
            WilyVolleyWarmUp.afterShot(0.19f) shouldBe (0.59f plusOrMinus 1e-5f)
            WilyVolleyWarmUp.afterShot(WilyVolleyWarmUp.JAW_DUR - WilyVolleyWarmUp.LEAD) shouldBe
                WilyVolleyWarmUp.NONE
        }

        it("shows the shot frame at the shot, and each frame for ${WilyVolleyWarmUp.GLOW_FRAME_DUR} s") {
            WilyVolleyWarmUp.glowFrame(0f) shouldBe 0
            WilyVolleyWarmUp.glowFrame(WilyVolleyWarmUp.LEAD) shouldBe WilyVolleyWarmUp.SHOT_FRAME
            WilyVolleyWarmUp.glowFrame(WilyVolleyWarmUp.beforeShot(0f)) shouldBe WilyVolleyWarmUp.SHOT_FRAME
            WilyVolleyWarmUp.glowFrame(0.149f) shouldBe 2
            WilyVolleyWarmUp.glowFrame(0.499f) shouldBe WilyVolleyWarmUp.GLOW_FRAMES - 1
        }

        it("hides the glow after its last frame") {
            WilyVolleyWarmUp.glowShown(WilyVolleyWarmUp.NONE) shouldBe false
            WilyVolleyWarmUp.glowShown(0f) shouldBe true
            WilyVolleyWarmUp.glowShown(0.499f) shouldBe true
            WilyVolleyWarmUp.glowShown(0.5f) shouldBe false
        }
    }

    describe("the ship's warm-up") {
        it("starts ${WilyVolleyWarmUp.SHIP_LEAD} s before the shot and shows the shot frame at the shot") {
            WilyVolleyWarmUp.beforeShipShot(WilyVolleyWarmUp.SHIP_LEAD + 0.01f) shouldBe WilyVolleyWarmUp.NONE
            WilyVolleyWarmUp.beforeShipShot(WilyVolleyWarmUp.SHIP_LEAD) shouldBe 0f
            WilyVolleyWarmUp.shipGlowFrame(0f) shouldBe 0
            WilyVolleyWarmUp.shipGlowFrame(WilyVolleyWarmUp.beforeShipShot(0f)) shouldBe WilyVolleyWarmUp.SHOT_FRAME
            WilyVolleyWarmUp.shipGlowFrame(WilyVolleyWarmUp.afterShipShot(0f)) shouldBe WilyVolleyWarmUp.SHOT_FRAME
        }

        it("changes its glow frame each ${WilyVolleyWarmUp.GLOW_FRAME_DUR} s up to the shot") {
            val steps = (WilyVolleyWarmUp.SHIP_LEAD / WilyVolleyWarmUp.GLOW_FRAME_DUR).toInt()
            (0..steps).map { WilyVolleyWarmUp.shipGlowFrame(it * WilyVolleyWarmUp.GLOW_FRAME_DUR) }
                .zipWithNext { before, after -> before shouldNotBe after }
        }

        it("keeps the jaw open past the glow and ends as the jaw has closed") {
            val afterShot = WilyVolleyWarmUp.SHIP_JAW_DUR - WilyVolleyWarmUp.SHIP_LEAD
            val closing = WilyVolleyWarmUp.afterShipShot(afterShot - 0.01f)
            WilyVolleyWarmUp.shipJawShown(closing) shouldBe true
            WilyVolleyWarmUp.shipGlowShown(closing) shouldBe false
            WilyVolleyWarmUp.afterShipShot(afterShot + 0.01f) shouldBe WilyVolleyWarmUp.NONE
            WilyVolleyWarmUp.shipJawShown(WilyVolleyWarmUp.NONE) shouldBe false
            WilyVolleyWarmUp.shipGlowShown(WilyVolleyWarmUp.NONE) shouldBe false
        }
    }
})
