package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.Random

private val CLAW_CARDS = listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN)

private fun bodyCardsOf(stage: WilyCapsuleHealthStage) = List(stage.bodyCards.size) { stage.bodyCards[it] }

private fun slotOf(card: WilyCapsuleCard) = when (card) {
    WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN -> WilyCapsuleSlot.CLAW
    WilyCapsuleCard.REST, WilyCapsuleCard.COLLAPSE -> WilyCapsuleSlot.CLOSE
    else -> WilyCapsuleSlot.BODY
}

private fun pattern(stage: WilyCapsuleHealthStage) = WilyCapsuleAttackPattern().also { it.reset(stage) }

class WilyCapsuleAttackPatternTest : DescribeSpec({

    describe("rounds") {
        it("deals the slots of the stage's round in order, round after round") {
            for (stage in WilyCapsuleHealthStage.entries) for (seed in 1L..5L) {
                val random = SeededRandom(Random(seed))
                val pattern = pattern(stage)
                repeat(6) { round ->
                    for (i in 0 until stage.round.size) withClue("$stage seed $seed round $round slot $i") {
                        pattern.nextSlot() shouldBe stage.round[i]
                        slotOf(pattern.deal(random) { true }) shouldBe stage.round[i]
                    }
                }
            }
        }

        it("closes each round with the stage's closing card") {
            for (stage in WilyCapsuleHealthStage.entries) {
                val random = SeededRandom(Random(3L))
                val pattern = pattern(stage)
                repeat(4) {
                    val dealt = List(stage.round.size) { pattern.deal(random) { true } }
                    dealt.last() shouldBe stage.closingCard
                }
            }
        }

        it("starts a new round of the new stage at a stage change") {
            val random = SeededRandom(Random(1L))
            val pattern = pattern(WilyCapsuleHealthStage.PROBE)
            pattern.deal(random) { true }
            pattern.setStage(WilyCapsuleHealthStage.FRENZY)
            for (i in 0 until WilyCapsuleHealthStage.FRENZY.round.size)
                slotOf(pattern.deal(random) { true }) shouldBe WilyCapsuleHealthStage.FRENZY.round[i]
        }
    }

    describe("claw slots") {
        it("alternate a lunge and a pin, starting with a lunge, also across rounds and stages") {
            val random = SeededRandom(Random(2L))
            val pattern = pattern(WilyCapsuleHealthStage.PROBE)
            val claws = ArrayList<WilyCapsuleCard>()
            repeat(30) {
                if (it == 15) pattern.setStage(WilyCapsuleHealthStage.BRAWL)
                val card = pattern.deal(random) { true }
                if (card in CLAW_CARDS) claws.add(card)
            }
            claws[0] shouldBe WilyCapsuleCard.LUNGE
            for (i in 1 until claws.size) withClue(i) { claws[i] shouldNotBe claws[i - 1] }
        }
    }

    describe("body slots") {
        it("deals only the stage's body cards, never the same one twice in a row, and each of them in time") {
            for (stage in WilyCapsuleHealthStage.entries) for (seed in 1L..10L) {
                val random = SeededRandom(Random(seed))
                val pattern = pattern(stage)
                val bodies = ArrayList<WilyCapsuleCard>()
                repeat(200) {
                    val card = pattern.deal(random) { true }
                    if (slotOf(card) == WilyCapsuleSlot.BODY) bodies.add(card)
                }
                withClue("$stage seed $seed") {
                    for (card in bodies) card shouldBeIn bodyCardsOf(stage)
                    for (i in 1 until bodies.size) bodies[i] shouldNotBe bodies[i - 1]
                    bodies shouldContainAll bodyCardsOf(stage)
                    for (card in bodyCardsOf(stage)) {
                        var gap = 0
                        var longest = 0
                        for (dealt in bodies) {
                            gap = if (dealt == card) 0 else gap + 1
                            longest = maxOf(longest, gap)
                        }
                        withClue("longest wait of $card") { longest shouldBeLessThanOrEqual 3 * stage.bodyCards.size }
                    }
                }
            }
        }

        it("deals only a body card that fits, and repeats the last one when no other fits") {
            val random = SeededRandom(Random(4L))
            val pattern = pattern(WilyCapsuleHealthStage.BRAWL)
            repeat(100) {
                val card = pattern.deal(random) { it != WilyCapsuleCard.DIVE && it != WilyCapsuleCard.WALK }
                card shouldNotBe WilyCapsuleCard.DIVE
                card shouldNotBe WilyCapsuleCard.WALK
            }
            val only = pattern(WilyCapsuleHealthStage.PROBE)
            repeat(30) {
                val card = only.deal(random) { it == WilyCapsuleCard.SLINGSHOT || it in CLAW_CARDS }
                if (slotOf(card) == WilyCapsuleSlot.BODY) card shouldBe WilyCapsuleCard.SLINGSHOT
            }
        }

        it("fails fast when no body card fits") {
            val pattern = pattern(WilyCapsuleHealthStage.PROBE)
            val random = SeededRandom(Random(1L))
            pattern.deal(random) { false }
            shouldThrow<IllegalStateException> { pattern.deal(random) { false } }
        }
    }

    describe("chains") {
        it("chains a claw attack into the body slot that follows it, in the frenzy only, more often in hard mode") {
            for (stage in WilyCapsuleHealthStage.entries) for (hardMode in listOf(false, true)) {
                val random = SeededRandom(Random(9L))
                var chained = 0
                var tries = 0
                val pattern = pattern(stage)
                repeat(400) {
                    val next = pattern.nextSlot()
                    val card = pattern.deal(random) { true }
                    if (slotOf(card) != WilyCapsuleSlot.CLAW) {
                        pattern.chainsAfter(
                            finished = card,
                            random = random,
                            hardMode = hardMode
                        ) shouldBe false
                        return@repeat
                    }
                    next shouldBe WilyCapsuleSlot.CLAW
                    if (pattern.nextSlot() != WilyCapsuleSlot.BODY) return@repeat
                    tries++
                    if (pattern.chainsAfter(
                        finished = card,
                        random = random,
                        hardMode = hardMode
                    )) chained++
                }
                val share = chained.toFloat() / tries
                withClue("$stage hard $hardMode: $chained of $tries") {
                    if (stage == WilyCapsuleHealthStage.FRENZY) {
                        share shouldBe (stage.chainChance(hardMode) plusOrMinus 0.1f)
                    } else chained shouldBe 0
                }
            }
            WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = true) shouldBeGreaterThan
                WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = false)
        }
    }
})
