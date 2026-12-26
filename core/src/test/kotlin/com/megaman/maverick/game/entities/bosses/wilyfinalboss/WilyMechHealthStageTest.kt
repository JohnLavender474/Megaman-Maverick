package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private fun roundOf(stage: WilyMechHealthStage) = List(stage.round.size) { stage.round[it] }

class WilyMechHealthStageTest : DescribeSpec({

    describe("of") {
        it("is stage 1 from 30 to 21, stage 2 from 20 to 11 and stage 3 from 10 down") {
            for (health in 21..30) withClue(health) {
                WilyMechHealthStage.of(health) shouldBe WilyMechHealthStage.STAGE_1
            }
            for (health in 11..20) withClue(health) {
                WilyMechHealthStage.of(health) shouldBe WilyMechHealthStage.STAGE_2
            }
            for (health in 0..10) withClue(health) {
                WilyMechHealthStage.of(health) shouldBe WilyMechHealthStage.STAGE_3
            }
        }
    }

    describe("rounds") {
        it("leave at most two attacks in a row that open no plate, the end of the round into its start included") {
            val opensPlate = setOf(
                WilyMechCard.TAUNT,
                WilyMechCard.PUNCH_PLATE,
                WilyMechCard.PUNCH_SORTIE,
                WilyMechCard.MOUTH_ORBS,
                WilyMechCard.ELECTRIC_ORBS
            )
            for (stage in WilyMechHealthStage.entries) withClue(stage) {
                val twoRounds = roundOf(stage) + roundOf(stage)
                twoRounds.windowed(3).none { cards -> cards.none { it in opensPlate } } shouldBe true
            }
        }

        it("have the palm eye, the only way to hurt a fist, twice in each stage") {
            for (stage in WilyMechHealthStage.entries) withClue(stage) {
                roundOf(stage).count { it == WilyMechCard.PALM_EYE } shouldBe 2
            }
        }

        it("have the sortie in stage 3 only (Q5)") {
            WilyMechHealthStage.entries.filter { WilyMechCard.PUNCH_SORTIE in roundOf(it) } shouldBe
                listOf(WilyMechHealthStage.STAGE_3)
        }
    }

    describe("mouth patterns") {
        it("alternate lobs and pellets in each stage, lobs first") {
            val lobs = setOf(
                WilyMechMouthPattern.LOB_PAIR,
                WilyMechMouthPattern.LOB_WALK,
                WilyMechMouthPattern.LOB_SPLITTER
            )
            for (stage in WilyMechHealthStage.entries) withClue(stage) {
                val patterns = List(stage.mouthPatterns.size) { stage.mouthPatterns[it] }
                patterns.map { it in lobs } shouldBe List(patterns.size) { it % 2 == 0 }
            }
        }
    }

    describe("damage levels") {
        it("are clean, 1 and 2 by stage") {
            WilyMechHealthStage.entries.map { it.damageLevel } shouldBe listOf(0, 1, 2)
        }
    }
})
