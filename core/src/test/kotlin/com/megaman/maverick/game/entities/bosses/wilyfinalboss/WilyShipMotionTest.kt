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
        update(STEP, bobOn)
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
            motion.runFor(3f, bobOn = true) { offset ->
                withClue("offset $offset") { offset.isWholeNesPx() shouldBe true }
                abs(offset) shouldBeLessThanOrEqual BOB_MAX
                seen.add(offset)
            }
            seen shouldContain BOB_MAX
            seen shouldContain -BOB_MAX
        }

        it("eases out to 0 within the ease time when turned off, one NES px per step at most") {
            val motion = WilyShipMotion()
            motion.runFor(1.7f, bobOn = true)
            var last = motion.offsetY
            var elapsed = 0f
            motion.runFor(1.5f, bobOn = false) { offset ->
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
            motion.runFor(0.6f, bobOn = false) { it shouldBe 0f }
            var last = motion.offsetY
            motion.runFor(1f, bobOn = true) { offset ->
                abs(offset - last) shouldBeLessThanOrEqual NES_PX
                last = offset
            }
        }

        it("keeps its clock across a toggle: once eased back in, it matches a bob that never stopped") {
            val always = WilyShipMotion()
            val toggled = WilyShipMotion()
            for (i in 0 until 60) {
                always.update(STEP, bobOn = true)
                toggled.update(STEP, bobOn = true)
            }
            for (i in 0 until 40) {
                always.update(STEP, bobOn = true)
                toggled.update(STEP, bobOn = false)
            }
            for (i in 0 until 20) {
                always.update(STEP, bobOn = true)
                toggled.update(STEP, bobOn = true)
            }
            for (i in 0 until 90) {
                always.update(STEP, bobOn = true)
                toggled.update(STEP, bobOn = true)
                withClue("step $i after the ease") { toggled.offsetY shouldBe always.offsetY }
            }
        }

        it("starts from 0 after a reset") {
            val motion = WilyShipMotion()
            motion.runFor(0.5f, bobOn = true)
            motion.kick(2)
            motion.reset()
            motion.offsetY shouldBe 0f
            motion.update(STEP, bobOn = false)
            motion.offsetY shouldBe 0f
        }
    }

    describe("recoil") {
        it("shows from the next update, steps 2 -> 1 -> 0 NES px up, and ends after the recoil time") {
            val motion = WilyShipMotion()
            motion.update(STEP, bobOn = false)
            motion.kick(2)
            withClue("not in the frame of the kick") { motion.offsetY shouldBe 0f }
            val offsets = mutableListOf<Float>()
            motion.runFor(0.3f, bobOn = false) { offsets.add(it) }
            offsets.first() shouldBe 2f * NES_PX
            offsets.forEach { it.isWholeNesPx() shouldBe true }
            offsets.zipWithNext().forEach { (a, b) -> (b <= a) shouldBe true }
            offsets shouldContain 1f * NES_PX
            val lastNonZero = offsets.indexOfLast { it != 0f }
            withClue("the kick lasts ${WilyShipMotion.RECOIL_DUR} s") {
                abs((lastNonZero + 1) * STEP - WilyShipMotion.RECOIL_DUR) shouldBeLessThanOrEqual STEP
            }
        }

        it("goes down for a negative kick") {
            val motion = WilyShipMotion()
            motion.kick(-2)
            motion.update(STEP, bobOn = false)
            motion.offsetY shouldBe -2f * NES_PX
        }

        it("holds a small kick of 1 NES px for the whole recoil time") {
            val motion = WilyShipMotion()
            motion.kick(1)
            val offsets = mutableListOf<Float>()
            motion.runFor(0.3f, bobOn = false) { offsets.add(it) }
            offsets.filter { it != 0f }.toSet() shouldBe setOf(NES_PX)
        }

        it("adds to the bob and keeps whole NES px") {
            val motion = WilyShipMotion()
            motion.runFor(2f, bobOn = true)
            val bobOnly = WilyShipMotion()
            bobOnly.runFor(2f, bobOn = true)
            motion.kick(2)
            motion.update(STEP, bobOn = true)
            bobOnly.update(STEP, bobOn = true)
            motion.offsetY shouldBe bobOnly.offsetY + 2f * NES_PX
            motion.offsetY.isWholeNesPx() shouldBe true
        }
    }
})
