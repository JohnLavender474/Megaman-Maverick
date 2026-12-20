package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyMechAttackPatternTest : DescribeSpec({

    fun deal(pattern: WilyMechAttackPattern, count: Int, bothFistsPresent: Boolean = true) =
        List(count) {
            pattern.next(
                bothFistsPresent = bothFistsPresent,
                riderOnRestingFist = false
            )
        }

    describe("next") {
        it("deals the stage's round in order and starts it again") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 6) shouldBe listOf(
                WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_PLATE,
                WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_PLATE
            )
        }

        it("deals a plain punch for punch -> plate while a fist is missing, and keeps the plate next") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 2)
            deal(pattern, 3, bothFistsPresent = false) shouldBe
                listOf(WilyMechCard.PUNCH, WilyMechCard.PUNCH, WilyMechCard.PUNCH)
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH_PLATE
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH
        }

        it("deals a slam for the slam + punch while a fist is missing, and moves on") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_2)
            deal(pattern, 2)
            pattern.next(
                bothFistsPresent = false,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.SLAM
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH_PLATE
        }
    }

    describe("next in stage 3") {
        it("deals a plain punch for the double punch while a fist is missing, and moves on") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_3)
            pattern.next(
                bothFistsPresent = false,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.SLAM
        }

        it("deals a plain punch for punch -> sortie while a fist is missing, and keeps the sortie next") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_3)
            deal(pattern, 2)
            deal(pattern, 2, bothFistsPresent = false) shouldBe listOf(WilyMechCard.PUNCH, WilyMechCard.PUNCH)
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH_SORTIE
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.DOUBLE_PUNCH
        }
    }

    describe("next while Mega Man rides a resting fist") {
        it("deals the punch over the ridden fist and keeps the round's card next") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 2)
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = true
            ) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = true
            ) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            deal(pattern, 1) shouldBe listOf(WilyMechCard.PUNCH_PLATE)
        }

        it("deals the round's card with one fist: that fist carries the rider") {
            val pattern = WilyMechAttackPattern()
            pattern.next(
                bothFistsPresent = false,
                riderOnRestingFist = true
            ) shouldBe WilyMechCard.PUNCH
            deal(pattern, 1) shouldBe listOf(WilyMechCard.SLAM)
        }
    }

    describe("startStage") {
        it("starts a new stage's round from its first card, and keeps the place in the same stage") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 2)
            pattern.startStage(WilyMechHealthStage.STAGE_1)
            pattern.next(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) shouldBe WilyMechCard.PUNCH_PLATE
            deal(pattern, 1)
            pattern.startStage(WilyMechHealthStage.STAGE_2)
            deal(pattern, 4) shouldBe WilyMechHealthStage.STAGE_2.round.toList()
        }
    }
})
