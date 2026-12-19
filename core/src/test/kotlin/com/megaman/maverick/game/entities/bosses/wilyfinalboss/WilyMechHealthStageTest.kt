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
        it("deal punch, slam, punch -> plate in stage 1 and add the slam + punch in stage 2") {
            roundOf(WilyMechHealthStage.STAGE_1) shouldBe
                listOf(WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_PLATE)
            roundOf(WilyMechHealthStage.STAGE_2) shouldBe
                listOf(WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.SLAM_PUNCH, WilyMechCard.PUNCH_PLATE)
        }

        it("deal double punch, slam, punch -> sortie in stage 3 (Q5: the sortie only there)") {
            roundOf(WilyMechHealthStage.STAGE_3) shouldBe
                listOf(WilyMechCard.DOUBLE_PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_SORTIE)
            WilyMechHealthStage.entries.filter { WilyMechCard.PUNCH_SORTIE in roundOf(it) } shouldBe
                listOf(WilyMechHealthStage.STAGE_3)
        }

        it("end each round with the one card that opens the head") {
            val opensHead = setOf(WilyMechCard.PUNCH_PLATE, WilyMechCard.PUNCH_SORTIE)
            for (stage in WilyMechHealthStage.entries) withClue(stage) {
                val round = roundOf(stage)
                (round.last() in opensHead) shouldBe true
                round.count { it in opensHead } shouldBe 1
            }
        }
    }

    describe("damage levels") {
        it("are clean, 1 and 2 by stage") {
            WilyMechHealthStage.entries.map { it.damageLevel } shouldBe listOf(0, 1, 2)
        }
    }
})
