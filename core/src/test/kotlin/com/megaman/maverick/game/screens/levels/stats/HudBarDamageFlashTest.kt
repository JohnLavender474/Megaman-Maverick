package com.megaman.maverick.game.screens.levels.stats

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 60f

class HudBarDamageFlashTest : DescribeSpec({

    fun HudBarDamageFlash.run(seconds: Float, count: Int) {
        var time = 0f
        while (time < seconds - STEP / 2f) {
            update(
                delta = STEP,
                count = count
            )
            time += STEP
        }
    }

    fun HudBarDamageFlash.step(count: Int) = update(
        delta = STEP,
        count = count
    )

    describe("HudBarDamageFlash") {
        it("does not flash on the first count") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.active shouldBe false
        }

        it("marks the deducted bits when the count drops") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.step(count = 16)
            flash.active shouldBe true
            flash.deductedBitsEnd shouldBe 20
        }

        it("ends the flash after the flash time") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.step(count = 16)
            flash.run(
                seconds = HudBarDamageFlash.FLASH_TIME - 0.05f,
                count = 16
            )
            flash.active shouldBe true
            flash.run(
                seconds = 0.1f,
                count = 16
            )
            flash.active shouldBe false
            flash.deductedBitsEnd shouldBe 0
        }

        it("keeps the top of the deducted bits and restarts the time on a second hit during the flash") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.step(count = 16)
            flash.run(
                seconds = HudBarDamageFlash.FLASH_TIME - 0.1f,
                count = 16
            )
            flash.step(count = 12)
            flash.deductedBitsEnd shouldBe 20
            flash.run(
                seconds = HudBarDamageFlash.FLASH_TIME - 0.1f,
                count = 12
            )
            flash.active shouldBe true
        }

        it("does not flash when the count rises") {
            val flash = HudBarDamageFlash()
            flash.step(count = 10)
            flash.step(count = 14)
            flash.active shouldBe false
        }

        it("ends the flash when the count rises over the deducted bits") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.step(count = 16)
            flash.step(count = 22)
            flash.active shouldBe false
            flash.deductedBitsEnd shouldBe 0
        }

        it("does not flash on the first count after a reset") {
            val flash = HudBarDamageFlash()
            flash.step(count = 30)
            flash.reset()
            flash.step(count = 14)
            flash.active shouldBe false
            flash.deductedBitsEnd shouldBe 0
        }

        it("blinks the deducted bits: shown, hidden after one blink time, shown again after two") {
            val flash = HudBarDamageFlash()
            flash.step(count = 20)
            flash.step(count = 16)
            flash.deductedBitsShown shouldBe true
            flash.run(
                seconds = HudBarDamageFlash.BLINK_TIME,
                count = 16
            )
            flash.deductedBitsShown shouldBe false
            flash.run(
                seconds = HudBarDamageFlash.BLINK_TIME,
                count = 16
            )
            flash.deductedBitsShown shouldBe true
        }
    }
})
