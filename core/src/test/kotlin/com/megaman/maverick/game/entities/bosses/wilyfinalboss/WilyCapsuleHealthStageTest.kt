package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private val OLD_BODY = listOf(WilyCapsuleCard.DIVE, WilyCapsuleCard.CHARGE, WilyCapsuleCard.SLINGSHOT)
private val CLAW_ATTACKS = listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN)

private fun bodyCardsOf(stage: WilyCapsuleHealthStage) = List(stage.bodyCards.size) { stage.bodyCards[it] }

class WilyCapsuleHealthStageTest : DescribeSpec({

    describe("of") {
        it("is the probe from 30 to 21, the brawl from 20 to 11 and the frenzy from 10 down") {
            for (health in 21..30) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.PROBE }
            for (health in 11..20) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.BRAWL }
            for (health in 0..10) withClue(health) { WilyCapsuleHealthStage.of(health) shouldBe WilyCapsuleHealthStage.FRENZY }
        }
    }

    describe("rounds") {
        it("opens each round with a claw attack, alternates claw and body slots, and closes with one card") {
            for (stage in WilyCapsuleHealthStage.entries) withClue(stage) {
                val round = List(stage.round.size) { stage.round[it] }
                round.first() shouldBe WilyCapsuleSlot.CLAW
                round.last() shouldBe WilyCapsuleSlot.CLOSE
                round.count { it == WilyCapsuleSlot.CLOSE } shouldBe 1
                for (i in 0 until round.size - 1) round[i] shouldBe
                    if (i % 2 == 0) WilyCapsuleSlot.CLAW else WilyCapsuleSlot.BODY
            }
            WilyCapsuleHealthStage.PROBE.round.size shouldBeLessThan WilyCapsuleHealthStage.BRAWL.round.size
        }

        it("keeps every old body attack in every stage, and adds the walk from the brawl on") {
            for (stage in WilyCapsuleHealthStage.entries) withClue(stage) { bodyCardsOf(stage) shouldContainAll OLD_BODY }
            bodyCardsOf(WilyCapsuleHealthStage.PROBE) shouldNotContain WilyCapsuleCard.WALK
            bodyCardsOf(WilyCapsuleHealthStage.BRAWL) shouldContain WilyCapsuleCard.WALK
            bodyCardsOf(WilyCapsuleHealthStage.FRENZY) shouldContain WilyCapsuleCard.WALK
            for (stage in WilyCapsuleHealthStage.entries) for (claw in CLAW_ATTACKS)
                bodyCardsOf(stage) shouldNotContain claw
        }

        it("rests at the end of a round in the probe and the brawl, and collapses in the frenzy") {
            WilyCapsuleHealthStage.PROBE.closingCard shouldBe WilyCapsuleCard.REST
            WilyCapsuleHealthStage.BRAWL.closingCard shouldBe WilyCapsuleCard.REST
            WilyCapsuleHealthStage.FRENZY.closingCard shouldBe WilyCapsuleCard.COLLAPSE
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
        it("never chains in the probe and the brawl; chains in the frenzy, more often in hard mode") {
            for (stage in listOf(WilyCapsuleHealthStage.PROBE, WilyCapsuleHealthStage.BRAWL))
                for (hardMode in listOf(false, true)) stage.chainChance(hardMode) shouldBe 0f
            WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = false) shouldBeGreaterThan 0f
            WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = true) shouldBeGreaterThan
                WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = false)
            WilyCapsuleHealthStage.FRENZY.chainChance(hardMode = true) shouldBeLessThan 1f
        }
    }
})
