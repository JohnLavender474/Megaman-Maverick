package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldNotBe
import java.util.Random

class WilyCapsuleAttackDeckTest : DescribeSpec({

    describe("draw") {
        it("deals each card once per round of the deck, the rest card included") {
            for (seed in 1L..5L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                repeat(10) { round ->
                    val dealt = List(WilyCapsuleCard.entries.size) { deck.draw(random) }
                    withClue("seed $seed, round $round") {
                        dealt shouldContainExactlyInAnyOrder WilyCapsuleCard.entries
                    }
                }
            }
        }

        it("never deals the same card twice in a row, also across rounds") {
            for (seed in 1L..20L) {
                val random = SeededRandom(Random(seed))
                val deck = WilyCapsuleAttackDeck()
                var last = deck.draw(random)
                repeat(300) { draw ->
                    val card = deck.draw(random)
                    withClue("seed $seed, draw $draw") { card shouldNotBe last }
                    last = card
                }
            }
        }

        it("starts a new round after a reset") {
            val random = SeededRandom(Random(3L))
            val deck = WilyCapsuleAttackDeck()
            repeat(4) { deck.draw(random) }
            deck.reset()
            val dealt = List(WilyCapsuleCard.entries.size) { deck.draw(random) }
            dealt shouldContainExactlyInAnyOrder WilyCapsuleCard.entries
        }
    }
})
