package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyMechAttackPatternTest : DescribeSpec({

    fun WilyMechAttackPattern.next(
        bothFistsPresent: Boolean = true,
        riderOnRestingFist: Boolean = false
    ) = deal(
        bothFistsPresent = bothFistsPresent,
        riderOnRestingFist = riderOnRestingFist
    ) { true }

    fun deal(pattern: WilyMechAttackPattern, count: Int, bothFistsPresent: Boolean = true) =
        List(count) { pattern.next(bothFistsPresent = bothFistsPresent) }

    describe("deal") {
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
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
            pattern.next() shouldBe WilyMechCard.PUNCH
        }

        it("deals a slam for the slam + punch while a fist is missing, and moves on") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_2)
            deal(pattern, 2)
            pattern.next(bothFistsPresent = false) shouldBe WilyMechCard.SLAM
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
        }

        it("keeps a card that cannot start next, and returns null for it") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 2)
            val offered = ArrayList<WilyMechCard>()
            pattern.deal(
                bothFistsPresent = true,
                riderOnRestingFist = false
            ) {
                offered.add(it)
                false
            } shouldBe null
            offered shouldBe listOf(WilyMechCard.PUNCH_PLATE)
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
        }
    }

    describe("deal in stage 3") {
        it("deals a plain punch for the double punch while a fist is missing, and moves on") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_3)
            pattern.next(bothFistsPresent = false) shouldBe WilyMechCard.PUNCH
            pattern.next() shouldBe WilyMechCard.SLAM
        }

        it("deals a plain punch for punch -> sortie while a fist is missing, and keeps the sortie next") {
            val pattern = WilyMechAttackPattern()
            pattern.startStage(WilyMechHealthStage.STAGE_3)
            deal(pattern, 2)
            deal(pattern, 2, bothFistsPresent = false) shouldBe listOf(WilyMechCard.PUNCH, WilyMechCard.PUNCH)
            pattern.next() shouldBe WilyMechCard.PUNCH_SORTIE
            pattern.next() shouldBe WilyMechCard.DOUBLE_PUNCH
        }
    }

    describe("deal while Mega Man rides a resting fist") {
        it("deals the punch over the ridden fist and keeps the round's card next") {
            val pattern = WilyMechAttackPattern()
            deal(pattern, 1)
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            deal(pattern, 1) shouldBe listOf(WilyMechCard.SLAM)
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            deal(pattern, 1) shouldBe listOf(WilyMechCard.PUNCH_PLATE)
        }

        for (stage in WilyMechHealthStage.entries) {
            it("goes on to the head card after 2 ride responses in a row, with the rider still on ($stage)") {
                val pattern = WilyMechAttackPattern()
                pattern.startStage(stage)
                val head = if (stage == WilyMechHealthStage.STAGE_3) WilyMechCard.PUNCH_SORTIE
                else WilyMechCard.PUNCH_PLATE
                List(3) { pattern.next(riderOnRestingFist = true) } shouldBe listOf(
                    WilyMechCard.PUNCH_OVER_RIDDEN_FIST, WilyMechCard.PUNCH_OVER_RIDDEN_FIST, head
                )
                withClue("the round starts again after its head card, and the count of ride responses too") {
                    pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
                    pattern.next() shouldBe stage.round[0]
                }
            }
        }

        it("counts only ride responses that started") {
            val pattern = WilyMechAttackPattern()
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            pattern.deal(
                bothFistsPresent = true,
                riderOnRestingFist = true
            ) { false } shouldBe null
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_OVER_RIDDEN_FIST
            pattern.next(riderOnRestingFist = true) shouldBe WilyMechCard.PUNCH_PLATE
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
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
            deal(pattern, 1)
            pattern.startStage(WilyMechHealthStage.STAGE_2)
            deal(pattern, 4) shouldBe WilyMechHealthStage.STAGE_2.round.toList()
        }
    }
})
