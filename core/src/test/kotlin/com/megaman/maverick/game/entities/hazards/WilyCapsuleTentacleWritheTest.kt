package com.megaman.maverick.game.entities.hazards

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private const val STEP = 1f / 60f

private fun WilyCapsuleTentacleWrithe.run(seconds: Float, acting: Boolean = false, limp: Boolean = false) {
    var elapsed = 0f
    while (elapsed < seconds - STEP / 2f) {
        update(
            delta = STEP,
            acting = acting,
            limp = limp
        )
        elapsed += STEP
    }
}

class WilyCapsuleTentacleWritheTest : DescribeSpec({

    describe("ramp") {
        it("eases from the hang level to full over the ramp, inside the shortest tell (hard mode)") {
            WilyCapsuleTentacleWrithe.RAMP_UP_TIME shouldBeLessThanOrEqual Phase2ConstVals.PREPARE_DURATION_HARD
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.run(1f)
            writhe.level shouldBe WilyCapsuleTentacleWrithe.IDLE
            writhe.warn()
            writhe.run(STEP)
            writhe.level shouldBeLessThan WilyCapsuleTentacleWrithe.IDLE + 0.05f
            writhe.run(WilyCapsuleTentacleWrithe.RAMP_UP_TIME / 2f - STEP)
            writhe.level shouldBe ((WilyCapsuleTentacleWrithe.IDLE + WilyCapsuleTentacleWrithe.BUSY) / 2f plusOrMinus 0.03f)
            writhe.run(WilyCapsuleTentacleWrithe.RAMP_UP_TIME / 2f)
            writhe.level shouldBe (WilyCapsuleTentacleWrithe.BUSY plusOrMinus 0.001f)
        }

        it("never jumps to full when the claw acts unwarned, and eases back down when it hangs again") {
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.run(STEP, acting = true)
            writhe.level shouldBeLessThan WilyCapsuleTentacleWrithe.IDLE + 0.05f
            writhe.run(1f, acting = true)
            writhe.level shouldBe WilyCapsuleTentacleWrithe.BUSY
            writhe.run(STEP)
            writhe.level shouldBeGreaterThan WilyCapsuleTentacleWrithe.BUSY - 0.05f
            writhe.run(1f)
            writhe.level shouldBe WilyCapsuleTentacleWrithe.IDLE
        }

        it("stills a limp claw at once, unless it is warned") {
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.run(STEP, limp = true)
            writhe.level shouldBe 0f
            writhe.warn()
            writhe.run(0.2f, limp = true)
            writhe.level shouldBeGreaterThan 0f
        }
    }

    describe("warn") {
        it("ends when the claw starts to act, and holds for a claw that already acts until its next start") {
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.warn()
            writhe.run(0.5f)
            writhe.warned shouldBe true
            writhe.run(STEP, acting = true)
            writhe.warned shouldBe false

            writhe.warn()
            writhe.run(0.5f, acting = true)
            writhe.warned shouldBe true
            writhe.run(0.2f)
            writhe.warned shouldBe true
            writhe.run(STEP, acting = true)
            writhe.warned shouldBe false
        }

        it("ends by itself after the hold") {
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.warn()
            writhe.run(WilyCapsuleTentacleWrithe.WARN_HOLD - 0.1f)
            writhe.warned shouldBe true
            writhe.run(0.2f)
            writhe.warned shouldBe false
        }
    }

    describe("shiver") {
        it("steps neighbouring parts opposite ways by whole NES px at the warn, and stops after the shiver") {
            val writhe = WilyCapsuleTentacleWrithe()
            writhe.shiverOffsetX(1) shouldBe 0f
            writhe.warn()
            writhe.run(STEP)
            val first = writhe.shiverOffsetX(1)
            first shouldNotBe 0f
            (abs(first) % ConstVals.GAME_PX_PER_NES_PX) shouldBe 0f
            writhe.shiverOffsetX(2) shouldBe -first
            writhe.run(WilyCapsuleTentacleWrithe.SHIVER_STEP_TIME)
            writhe.shiverOffsetX(1) shouldBe -first
            writhe.run(WilyCapsuleTentacleWrithe.SHIVER_TIME)
            abs(writhe.shiverOffsetX(1)) shouldBe 0f
        }
    }
})
