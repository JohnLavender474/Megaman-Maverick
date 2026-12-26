package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val NES_PX = ConstVals.GAME_PX_PER_NES_PX
private const val BOB_MAX = WilyShipMotion.BOB_AMPLITUDE_NES_PX * NES_PX

private fun WilyShipMotion.runFor(seconds: Float, bobOn: Boolean, each: (Float) -> Unit = {}) {
    var elapsed = 0f
    while (elapsed < seconds - STEP / 2f) {
        update(
            delta = STEP,
            bobOn = bobOn
        )
        each(offsetY)
        elapsed += STEP
    }
}

private fun Float.isWholeNesPx() = abs(this / NES_PX - Math.round(this / NES_PX)) < 0.0001f

class WilyShipMotionTest : DescribeSpec({

    describe("bob") {
        it("gives whole NES px within the amplitude, and reaches both ends") {
            val motion = WilyShipMotion()
            val seen = mutableSetOf<Float>()
            motion.runFor(
                seconds = 3f,
                bobOn = true
            ) { offset ->
                withClue("offset $offset") { offset.isWholeNesPx() shouldBe true }
                abs(offset) shouldBeLessThanOrEqual BOB_MAX
                seen.add(offset)
            }
            seen shouldContain BOB_MAX
            seen shouldContain -BOB_MAX
        }

        it("eases out to 0 within the ease time when turned off, one NES px per step at most") {
            val motion = WilyShipMotion()
            motion.runFor(
                seconds = 1.7f,
                bobOn = true
            )
            var last = motion.offsetY
            var elapsed = 0f
            motion.runFor(
                seconds = 1.5f,
                bobOn = false
            ) { offset ->
                elapsed += STEP
                withClue("no pop at $elapsed s") { abs(offset - last) shouldBeLessThanOrEqual NES_PX }
                if (elapsed >= WilyShipMotion.BOB_EASE_DUR + STEP / 2f) withClue("off at $elapsed s") {
                    offset shouldBe 0f
                }
                last = offset
            }
        }

        it("eases in with no pop when turned on") {
            val motion = WilyShipMotion()
            motion.runFor(
                seconds = 0.6f,
                bobOn = false
            ) { it shouldBe 0f }
            var last = motion.offsetY
            motion.runFor(
                seconds = 1f,
                bobOn = true
            ) { offset ->
                abs(offset - last) shouldBeLessThanOrEqual NES_PX
                last = offset
            }
        }

        it("keeps its clock across a toggle: once eased back in, it matches a bob that never stopped") {
            val always = WilyShipMotion()
            val toggled = WilyShipMotion()
            for (i in 0 until 60) {
                always.update(
                    delta = STEP,
                    bobOn = true
                )
                toggled.update(
                    delta = STEP,
                    bobOn = true
                )
            }
            for (i in 0 until 40) {
                always.update(
                    delta = STEP,
                    bobOn = true
                )
                toggled.update(
                    delta = STEP,
                    bobOn = false
                )
            }
            for (i in 0 until 20) {
                always.update(
                    delta = STEP,
                    bobOn = true
                )
                toggled.update(
                    delta = STEP,
                    bobOn = true
                )
            }
            for (i in 0 until 90) {
                always.update(
                    delta = STEP,
                    bobOn = true
                )
                toggled.update(
                    delta = STEP,
                    bobOn = true
                )
                withClue("step $i after the ease") { toggled.offsetY shouldBe always.offsetY }
            }
        }

        it("starts from 0 after a reset") {
            val motion = WilyShipMotion()
            motion.runFor(
                seconds = 0.5f,
                bobOn = true
            )
            motion.reset()
            motion.offsetY shouldBe 0f
            motion.update(
                delta = STEP,
                bobOn = false
            )
            motion.offsetY shouldBe 0f
        }
    }
})
