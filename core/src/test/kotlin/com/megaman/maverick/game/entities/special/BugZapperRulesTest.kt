package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val DELTA = 1f / 60f

private fun ZapClock.secondsToZap(random: SeededRandom): Float {
    var time = 0f
    do time += DELTA while (!update(DELTA, random))
    return time
}

class BugZapperRulesTest : DescribeSpec({

    describe("the zap clock") {

        it("waits the first gap, then random gaps") {
            val random = SeededRandom(1L)
            val clock = ZapClock(
                firstMin = 1f,
                firstMax = 2f,
                min = 3f,
                max = 5f
            )
            repeat(10) {
                clock.reset(random)
                clock.secondsToZap(random) shouldBe (1.5f plusOrMinus 0.55f)
                val gaps = List(5) { clock.secondsToZap(random) }
                gaps.forEach { gap -> gap shouldBe (4f plusOrMinus 1.05f) }
                gaps.max() - gaps.min() shouldBeGreaterThan 0.1f
            }
        }
    }

    describe("the mosquitoes that return") {

        it("brings back one for each zapped mosquito, after its delay") {
            val random = SeededRandom(1L)
            val returns = MosquitoReturns(
                minDelay = 2f,
                maxDelay = 3f
            )
            returns.addZapped(random)
            returns.addZapped(random)
            returns.update(1.9f) shouldBe 0
            returns.update(1.2f) shouldBe 2
            returns.update(10f) shouldBe 0
        }

        it("brings back none after a clear") {
            val returns = MosquitoReturns(
                minDelay = 2f,
                maxDelay = 3f
            )
            returns.addZapped(SeededRandom(1L))
            returns.clear()
            returns.update(10f) shouldBe 0
        }
    }
})
