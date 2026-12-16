package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private val OLD_ATTACKS = listOf(
    WilyCapsuleCard.LUNGE,
    WilyCapsuleCard.PIN,
    WilyCapsuleCard.DIVE,
    WilyCapsuleCard.CHARGE,
    WilyCapsuleCard.LOW_SWAY
)
private val CLAW_ATTACKS = listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN)

private fun cardsOf(stage: WilyCapsuleHealthStage) = List(stage.cards.size) { stage.cards[it] }

class WilyCapsuleHealthStageTest : DescribeSpec({

    describe("of") {
        it("is the probe from 30 to 21, the brawl from 20 to 11 and the frenzy from 10 down") {
            for (health in 21..30) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.PROBE }
            for (health in 11..20) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.BRAWL }
            for (health in 0..10) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.FRENZY }
        }
    }

    describe("cards") {
        it("keeps every old attack in every stage") {
            for (stage in WilyCapsuleHealthStage.entries) withClue(stage) { cardsOf(stage) shouldContainAll OLD_ATTACKS }
        }

        it("adds the walk from the brawl on") {
            cardsOf(WilyCapsuleHealthStage.PROBE) shouldNotContain WilyCapsuleCard.WALK
            cardsOf(WilyCapsuleHealthStage.BRAWL) shouldContain WilyCapsuleCard.WALK
            cardsOf(WilyCapsuleHealthStage.FRENZY) shouldContain WilyCapsuleCard.WALK
        }

        it("rests in the probe and the brawl, and collapses in the frenzy in place of the rest") {
            cardsOf(WilyCapsuleHealthStage.PROBE) shouldContain WilyCapsuleCard.REST
            cardsOf(WilyCapsuleHealthStage.BRAWL) shouldContain WilyCapsuleCard.REST
            cardsOf(WilyCapsuleHealthStage.FRENZY) shouldNotContain WilyCapsuleCard.REST
            cardsOf(WilyCapsuleHealthStage.FRENZY) shouldContain WilyCapsuleCard.COLLAPSE
            cardsOf(WilyCapsuleHealthStage.PROBE) shouldNotContain WilyCapsuleCard.COLLAPSE
            cardsOf(WilyCapsuleHealthStage.BRAWL) shouldNotContain WilyCapsuleCard.COLLAPSE
        }

        it("deals each card once per round") {
            for (stage in WilyCapsuleHealthStage.entries) withClue(stage) {
                cardsOf(stage).toSet().size shouldBe stage.cards.size
            }
        }
    }

    describe("rests") {
        it("rests shorter in hard mode, and no longer in the brawl than in the probe") {
            for (stage in listOf(WilyCapsuleHealthStage.PROBE, WilyCapsuleHealthStage.BRAWL)) withClue(stage) {
                stage.restDuration(hardMode = true) shouldBeLessThan stage.restDuration(hardMode = false)
                stage.restDuration(hardMode = true) shouldBeGreaterThan 0f
            }
            WilyCapsuleHealthStage.BRAWL.restDuration(hardMode = false) shouldBeLessThanOrEqual
                WilyCapsuleHealthStage.PROBE.restDuration(hardMode = false)
        }
    }

    describe("claws") {
        it("acts with one claw at a time in the probe, and with both from the brawl on") {
            WilyCapsuleHealthStage.PROBE.bothClawsAct shouldBe false
            WilyCapsuleHealthStage.BRAWL.bothClawsAct shouldBe true
            WilyCapsuleHealthStage.FRENZY.bothClawsAct shouldBe true
        }
    }

    describe("chains") {
        fun pairs() = WilyCapsuleCard.entries.flatMap { first -> WilyCapsuleCard.entries.map { first to it } }

        it("never chains in the probe") {
            for ((first, next) in pairs()) for (hardMode in listOf(false, true)) {
                WilyCapsuleHealthStage.PROBE.chains(first = first, next = next, hardMode = hardMode) shouldBe false
            }
        }

        it("chains two claw attacks in the brawl in hard mode only") {
            for ((first, next) in pairs()) withClue("$first $next") {
                WilyCapsuleHealthStage.BRAWL.chains(first = first, next = next, hardMode = false) shouldBe false
                WilyCapsuleHealthStage.BRAWL.chains(first = first, next = next, hardMode = true) shouldBe
                    (first in CLAW_ATTACKS && next in CLAW_ATTACKS)
            }
        }

        it("chains any two old attacks in the frenzy, in both modes; never the walk, a rest or the collapse") {
            for ((first, next) in pairs()) for (hardMode in listOf(false, true)) withClue("$first $next $hardMode") {
                WilyCapsuleHealthStage.FRENZY.chains(first = first, next = next, hardMode = hardMode) shouldBe
                    (first in OLD_ATTACKS && next in OLD_ATTACKS)
            }
        }
    }
})
