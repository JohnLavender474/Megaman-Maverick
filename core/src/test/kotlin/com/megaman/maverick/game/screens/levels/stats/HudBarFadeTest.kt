package com.megaman.maverick.game.screens.levels.stats

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 60f

class HudBarFadeTest : DescribeSpec({

    fun HudBarFade.run(seconds: Float, covered: Boolean) {
        var time = 0f
        while (time < seconds - STEP / 2f) {
            update(
                delta = STEP,
                covered = covered
            )
            time += STEP
        }
    }

    describe("HudBarFade") {
        it("starts opaque and stays opaque while nothing covers the bar") {
            val fade = HudBarFade()
            fade.alpha shouldBe 1f
            fade.run(
                seconds = 1f,
                covered = false
            )
            fade.alpha shouldBe 1f
        }

        it("fades out halfway in half the fade-out time") {
            val fade = HudBarFade()
            fade.run(
                seconds = HudBarFade.FADE_OUT_TIME / 2f,
                covered = true
            )
            fade.alpha shouldBe ((1f + HudBarFade.FADED_ALPHA) / 2f plusOrMinus 0.05f)
        }

        it("reaches the faded alpha in the fade-out time and stays there while covered") {
            val fade = HudBarFade()
            fade.run(
                seconds = HudBarFade.FADE_OUT_TIME,
                covered = true
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
            fade.run(
                seconds = 1f,
                covered = true
            )
            fade.alpha shouldBe HudBarFade.FADED_ALPHA
        }

        it("holds the faded alpha for the hold time once nothing covers the bar") {
            val fade = HudBarFade()
            fade.run(
                seconds = 1f,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.HOLD_TIME - 0.05f,
                covered = false
            )
            fade.alpha shouldBe HudBarFade.FADED_ALPHA
        }

        it("starts the hold again when the bar is covered during it") {
            val fade = HudBarFade()
            fade.run(
                seconds = 1f,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.HOLD_TIME - 0.05f,
                covered = false
            )
            fade.run(
                seconds = STEP,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.HOLD_TIME - 0.05f,
                covered = false
            )
            fade.alpha shouldBe HudBarFade.FADED_ALPHA
        }

        it("fades back to opaque in the fade-in time after the hold") {
            val fade = HudBarFade()
            fade.run(
                seconds = 1f,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.HOLD_TIME + HudBarFade.FADE_IN_TIME / 2f,
                covered = false
            )
            fade.alpha shouldBe ((1f + HudBarFade.FADED_ALPHA) / 2f plusOrMinus 0.05f)
            fade.run(
                seconds = HudBarFade.FADE_IN_TIME / 2f + 2f * STEP,
                covered = false
            )
            fade.alpha shouldBe (1f plusOrMinus 0.001f)
            fade.run(
                seconds = 1f,
                covered = false
            )
            fade.alpha shouldBe 1f
        }
    }
})
