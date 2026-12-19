package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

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

        it("hides the glow after its last frame and the jaw after it closes") {
            WilyVolleyWarmUp.glowShown(WilyVolleyWarmUp.NONE) shouldBe false
            WilyVolleyWarmUp.glowShown(0f) shouldBe true
            WilyVolleyWarmUp.glowShown(0.499f) shouldBe true
            WilyVolleyWarmUp.glowShown(0.5f) shouldBe false
            WilyVolleyWarmUp.jawShown(0.5f) shouldBe true
            WilyVolleyWarmUp.jawShown(WilyVolleyWarmUp.JAW_DUR) shouldBe false
            WilyVolleyWarmUp.jawShown(WilyVolleyWarmUp.NONE) shouldBe false
        }
    }
})
