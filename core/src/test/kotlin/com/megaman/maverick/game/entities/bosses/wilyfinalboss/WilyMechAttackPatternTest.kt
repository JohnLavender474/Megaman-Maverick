package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private val NEEDS_NO_FIST = setOf(
    WilyMechCard.CUBES,
    WilyMechCard.MOUTH_ORBS,
    WilyMechCard.ELECTRIC_ORBS,
    WilyMechCard.TAUNT
)

private fun roundOf(stage: WilyMechHealthStage) = List(stage.round.size) { stage.round[it] }

private fun WilyMechAttackPattern.next(fists: Int = 2) = deal(
    bothFistsPresent = fists == 2,
    anyFistPresent = fists > 0
) { true }

private fun WilyMechAttackPattern.deals(count: Int, fists: Int = 2) = List(count) { next(fists) }

/** A pattern in [stage] whose next card of the round is the first [card]. */
private fun patternAt(stage: WilyMechHealthStage, card: WilyMechCard): WilyMechAttackPattern {
    val pattern = WilyMechAttackPattern()
    pattern.startStage(stage)
    pattern.deals(roundOf(stage).indexOf(card))
    return pattern
}

class WilyMechAttackPatternTest : DescribeSpec({

    describe("deal") {
        for (stage in WilyMechHealthStage.entries) {
            it("deals the round of $stage in order and starts it again") {
                val pattern = WilyMechAttackPattern()
                pattern.startStage(stage)
                pattern.deals(2 * stage.round.size) shouldBe roundOf(stage) + roundOf(stage)
            }

            for (fists in 0..2) it("never deals one card twice in a row in $stage with $fists fists") {
                val pattern = WilyMechAttackPattern()
                pattern.startStage(stage)
                pattern.deals(
                    count = 60,
                    fists = fists
                ).zipWithNext { before, after ->
                    withClue("$before, then $after") { (before == after) shouldBe false }
                }
            }

            it("deals only cards that need no fist in $stage while both fists are gone") {
                val pattern = WilyMechAttackPattern()
                pattern.startStage(stage)
                val dealt = pattern.deals(
                    count = 30,
                    fists = 0
                )
                (dealt.toSet() - NEEDS_NO_FIST) shouldBe emptySet()
            }
        }

        it("keeps a chained head card next while a fist is missing, and fills in with cubes and punches in turn") {
            for ((stage, card) in listOf(
                WilyMechHealthStage.STAGE_2 to WilyMechCard.PUNCH_PLATE,
                WilyMechHealthStage.STAGE_3 to WilyMechCard.PUNCH_SORTIE
            )) withClue(card) {
                val pattern = patternAt(
                    stage = stage,
                    card = card
                )
                pattern.deals(
                    count = 4,
                    fists = 1
                ) shouldBe listOf(
                    WilyMechCard.CUBES,
                    WilyMechCard.PUNCH,
                    WilyMechCard.CUBES,
                    WilyMechCard.PUNCH
                )
                pattern.next() shouldBe card
            }
        }

        it("deals the one-fist card for a card of two fists while one is missing, and moves on") {
            for ((stage, card, oneFistCard) in listOf(
                Triple(WilyMechHealthStage.STAGE_2, WilyMechCard.SLAM_PUNCH, WilyMechCard.SLAM),
                Triple(WilyMechHealthStage.STAGE_3, WilyMechCard.DOUBLE_PUNCH, WilyMechCard.PUNCH)
            )) withClue(card) {
                val pattern = patternAt(
                    stage = stage,
                    card = card
                )
                pattern.next(fists = 1) shouldBe oneFistCard
                pattern.next() shouldBe roundOf(stage)[roundOf(stage).indexOf(card) + 1]
            }
        }

        it("keeps a card that cannot start next, and returns null for it") {
            val pattern = patternAt(
                stage = WilyMechHealthStage.STAGE_1,
                card = WilyMechCard.PALM_EYE
            )
            val offered = ArrayList<WilyMechCard>()
            pattern.deal(
                bothFistsPresent = true,
                anyFistPresent = true
            ) {
                offered.add(it)
                false
            } shouldBe null
            offered shouldBe listOf(WilyMechCard.PALM_EYE)
            pattern.next() shouldBe WilyMechCard.PALM_EYE
        }
    }

    describe("a hit on Mega Man") {
        it("puts one taunt before the round's next card") {
            val pattern = patternAt(
                stage = WilyMechHealthStage.STAGE_1,
                card = WilyMechCard.PUNCH_PLATE
            )
            pattern.gloatNext()
            pattern.next() shouldBe WilyMechCard.TAUNT
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
        }

        it("adds no taunt to one that the round deals next") {
            val pattern = patternAt(
                stage = WilyMechHealthStage.STAGE_1,
                card = WilyMechCard.TAUNT
            )
            pattern.gloatNext()
            pattern.deals(2) shouldBe listOf(WilyMechCard.TAUNT, WilyMechCard.PALM_EYE)
        }

        it("waits a card with its taunt after a taunt") {
            val pattern = patternAt(
                stage = WilyMechHealthStage.STAGE_1,
                card = WilyMechCard.CUBES
            )
            pattern.gloatNext()
            pattern.deals(3) shouldBe listOf(WilyMechCard.CUBES, WilyMechCard.TAUNT, WilyMechCard.PUNCH_PLATE)
        }
    }

    describe("takeTaunt") {
        it("takes the round's next taunt into the card that runs, once") {
            val pattern = WilyMechAttackPattern()
            pattern.next() shouldBe WilyMechCard.PUNCH
            pattern.takeTaunt() shouldBe true
            pattern.takeTaunt() shouldBe false
            pattern.next() shouldBe WilyMechCard.PALM_EYE
        }

        it("takes the taunt of a hit and leaves the round where it was") {
            val pattern = patternAt(
                stage = WilyMechHealthStage.STAGE_1,
                card = WilyMechCard.PUNCH_PLATE
            )
            pattern.takeTaunt() shouldBe false
            pattern.gloatNext()
            pattern.takeTaunt() shouldBe true
            pattern.next() shouldBe WilyMechCard.PUNCH_PLATE
        }
    }

    describe("startStage") {
        it("starts a new stage's round from its first card, and keeps the place in the same stage") {
            val pattern = WilyMechAttackPattern()
            pattern.deals(2)
            pattern.startStage(WilyMechHealthStage.STAGE_1)
            pattern.next() shouldBe WilyMechCard.PALM_EYE
            pattern.startStage(WilyMechHealthStage.STAGE_2)
            pattern.deals(WilyMechHealthStage.STAGE_2.round.size) shouldBe roundOf(WilyMechHealthStage.STAGE_2)
        }
    }
})
