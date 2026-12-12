package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.utils.FloatArray
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 60f
private const val ONE_STEP_DOWN = 1f - (1f - HudBarFade.FADED_ALPHA) / HudBarFade.FADE_STEPS

class HudBarFadeTest : DescribeSpec({

    fun HudBarFade.run(seconds: Float, covered: Boolean, playerNear: Boolean = false, alphas: FloatArray? = null) {
        var time = 0f
        while (time < seconds - STEP / 2f) {
            update(
                delta = STEP,
                covered = covered,
                playerNear = playerNear
            )
            if (alphas != null && !alphas.contains(alpha)) alphas.add(alpha)
            time += STEP
        }
    }

    fun fadedOut() = HudBarFade().also {
        it.run(
            seconds = 1f,
            covered = true
        )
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

        it("fades out in steps, not smoothly") {
            val alphas = FloatArray()
            HudBarFade().run(
                seconds = 1f,
                covered = true,
                alphas = alphas
            )
            alphas.size shouldBe HudBarFade.FADE_STEPS + 1
        }

        it("is one step down at half the fade-out time") {
            val fade = HudBarFade()
            fade.run(
                seconds = HudBarFade.FADE_OUT_TIME / 2f,
                covered = true
            )
            fade.alpha shouldBe (ONE_STEP_DOWN plusOrMinus 0.001f)
        }

        it("reaches the faded alpha just after the fade-out time and stays there while covered") {
            val fade = HudBarFade()
            fade.run(
                seconds = HudBarFade.FADE_OUT_TIME + 2f * STEP,
                covered = true
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
            fade.run(
                seconds = 1f,
                covered = true
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
        }

        it("after a long cover, holds the faded alpha for the max hold time once nothing covers the bar") {
            val fade = fadedOut()
            fade.run(
                seconds = HudBarFade.MAX_HOLD_TIME - 0.05f,
                covered = false
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
        }

        it("after a short cover, holds for the min hold time, then fades in") {
            val fade = HudBarFade()
            fade.run(
                seconds = 0.05f,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.MIN_HOLD_TIME - 0.05f,
                covered = false
            )
            val heldAlpha = fade.alpha
            heldAlpha shouldBeLessThan 1f
            fade.run(
                seconds = 0.1f + HudBarFade.FADE_IN_TIME,
                covered = false
            )
            fade.alpha shouldBe 1f
        }

        it("holds for as long as the bar was covered, between the min and the max hold time") {
            val coverTime = 0.5f
            val fade = HudBarFade()
            fade.run(
                seconds = coverTime,
                covered = true
            )
            fade.run(
                seconds = coverTime - 0.05f,
                covered = false
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
            fade.run(
                seconds = 0.05f + HudBarFade.FADE_IN_TIME / 2f,
                covered = false
            )
            fade.alpha shouldBeGreaterThan HudBarFade.FADED_ALPHA + 0.001f
        }

        it("adds a cover during the hold to the cover time") {
            val fade = HudBarFade()
            fade.run(
                seconds = 0.3f,
                covered = true
            )
            fade.run(
                seconds = 0.2f,
                covered = false
            )
            fade.run(
                seconds = 0.2f,
                covered = true
            )
            fade.run(
                seconds = 0.45f,
                covered = false
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
        }

        it("starts the hold again when the bar is covered during it") {
            val fade = fadedOut()
            fade.run(
                seconds = HudBarFade.MAX_HOLD_TIME - 0.05f,
                covered = false
            )
            fade.run(
                seconds = STEP,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.MAX_HOLD_TIME - 0.05f,
                covered = false
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
        }

        it("fades back in, in steps, to opaque in the fade-in time after the hold") {
            val fade = fadedOut()
            val alphas = FloatArray()
            fade.run(
                seconds = HudBarFade.MAX_HOLD_TIME + HudBarFade.FADE_IN_TIME + 2f * STEP,
                covered = false,
                alphas = alphas
            )
            fade.alpha shouldBe 1f
            alphas.size shouldBe HudBarFade.FADE_STEPS + 1
            fade.run(
                seconds = 1f,
                covered = false
            )
            fade.alpha shouldBe 1f
        }

        it("stays faded past the hold while a player is near") {
            val fade = HudBarFade()
            fade.run(
                seconds = STEP,
                covered = true
            )
            fade.run(
                seconds = HudBarFade.MAX_HOLD_TIME + 1f,
                covered = false,
                playerNear = true
            )
            fade.alpha shouldBe (HudBarFade.FADED_ALPHA plusOrMinus 0.001f)
        }

        it("stays opaque while a player is near and nothing covers the bar") {
            val fade = HudBarFade()
            fade.run(
                seconds = 1f,
                covered = false,
                playerNear = true
            )
            fade.alpha shouldBe 1f
        }
    }
})
