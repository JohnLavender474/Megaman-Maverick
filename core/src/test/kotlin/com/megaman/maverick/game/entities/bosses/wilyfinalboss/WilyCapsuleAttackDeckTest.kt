package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.Random

private fun cardsOf(stage: WilyCapsuleHealthStage) = List(stage.cards.size) { stage.cards[it] }

class WilyCapsuleAttackDeckTest : DescribeSpec({

    describe("draw") {
        it("deals each card of the stage once per round of the deck, the rest card included") {
            for (stage in WilyCapsuleHealthStage.entries) for (seed in 1L..5L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                deck.setCards(stage.cards)
                repeat(10) { round ->
                    val dealt = List(stage.cards.size) { deck.draw(random) }
                    withClue("$stage, seed $seed, round $round") { dealt shouldContainExactlyInAnyOrder cardsOf(stage) }
                }
            }
        }

        it("never deals the same card twice in a row, also across rounds and stage changes") {
            for (seed in 1L..20L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                deck.setCards(WilyCapsuleHealthStage.PROBE.cards)
                var last = deck.draw(random)
                repeat(300) { draw ->
                    if (draw == 100) deck.setCards(WilyCapsuleHealthStage.BRAWL.cards)
                    if (draw == 200) deck.setCards(WilyCapsuleHealthStage.FRENZY.cards)
                    val card = deck.draw(random)
                    withClue("seed $seed, draw $draw") { card shouldNotBe last }
                    last = card
                }
            }
        }

        it("deals the collapse card last in each round") {
            val stage = WilyCapsuleHealthStage.FRENZY
            for (seed in 1L..20L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                deck.setCards(stage.cards)
                repeat(5) { round ->
                    val dealt = List(stage.cards.size) { deck.draw(random) }
                    withClue("seed $seed, round $round: $dealt") { dealt.last() shouldBe WilyCapsuleCard.COLLAPSE }
                }
            }
        }

        it("starts a new round of the new stage's cards at a stage change") {
            val random = SeededRandom(Random(3L))
            val deck = WilyCapsuleAttackDeck()
            deck.setCards(WilyCapsuleHealthStage.PROBE.cards)
            repeat(4) { deck.draw(random) }
            deck.setCards(WilyCapsuleHealthStage.BRAWL.cards)
            val dealt = List(WilyCapsuleHealthStage.BRAWL.cards.size) { deck.draw(random) }
            dealt shouldContainExactlyInAnyOrder cardsOf(WilyCapsuleHealthStage.BRAWL)
        }

        it("starts a new round after a reset") {
            val random = SeededRandom(Random(3L))
            val deck = WilyCapsuleAttackDeck()
            deck.setCards(WilyCapsuleHealthStage.PROBE.cards)
            repeat(4) { deck.draw(random) }
            deck.reset()
            val dealt = List(WilyCapsuleHealthStage.PROBE.cards.size) { deck.draw(random) }
            dealt shouldContainExactlyInAnyOrder cardsOf(WilyCapsuleHealthStage.PROBE)
        }
    }

    describe("peek") {
        it("shows the card that the next draw deals") {
            for (seed in 1L..5L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                deck.setCards(WilyCapsuleHealthStage.FRENZY.cards)
                repeat(30) { draw ->
                    val next = deck.peek(random)
                    withClue("seed $seed, draw $draw") { deck.draw(random) shouldBe next }
                }
            }
        }
    }
})
