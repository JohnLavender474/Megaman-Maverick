package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ReactorManMovePoolTest : DescribeSpec({

    describe("the phase 2 move pool") {
        it("never picks the same move twice in a row") {
            val random = SeededRandom(7L)
            var last: ReactorManPhase2Move? = null
            repeat(3000) {
                val move = ReactorManMovePool.pick(random, last)
                move shouldNotBe last
                last = move
            }
        }

        it("picks by weight when no move was picked before") {
            val random = SeededRandom(11L)
            val counts = mutableMapOf<ReactorManPhase2Move, Int>()
            val n = 20000
            repeat(n) {
                val move = ReactorManMovePool.pick(random, null)
                counts[move] = (counts[move] ?: 0) + 1
            }
            val total = ReactorManPhase2Move.entries.sumOf { it.weight.toDouble() }
            ReactorManPhase2Move.entries.forEach { move ->
                withClue("$move counts=$counts") {
                    (counts[move] ?: 0).toDouble() / n shouldBe (move.weight / total plusOrMinus 0.02)
                }
            }
        }

        it("splits the weight of the other moves after a pick") {
            val random = SeededRandom(13L)
            val counts = mutableMapOf<ReactorManPhase2Move, Int>()
            val n = 20000
            repeat(n) {
                val move = ReactorManMovePool.pick(random, ReactorManPhase2Move.CHAIN_THROW)
                counts[move] = (counts[move] ?: 0) + 1
            }
            withClue("counts=$counts") {
                (counts[ReactorManPhase2Move.CORE_ORBIT] ?: 0).toDouble() / n shouldBe (0.5 plusOrMinus 0.02)
                (counts[ReactorManPhase2Move.MELTDOWN_SLAM] ?: 0).toDouble() / n shouldBe (0.5 plusOrMinus 0.02)
            }
        }
    }

    describe("Reactor Man in phase 2") {
        lateinit var rig: ReactorManRig

        beforeEach { rig = ReactorManRig() }

        afterEach { rig.dispose() }

        it("plays the picked moves from his stands") {
            rig.startFight()
            rig.toPhase2()
            val frames = rig.record(30f) { frames ->
                ReactorManRig.runs(frames).count { it.first == "orbit_charge" } >= 2
            }
            val all = ReactorManRig.runs(frames).map { it.first }
            withClue("keys=$all") {
                all.filter { it == "charge" || it == "orbit_charge" || it == "slam_charge" } shouldBe
                    listOf("charge", "orbit_charge", "charge", "orbit_charge")
                all.count { it == "stand_throw_two" } shouldBe 0
            }
        }

        it("keeps the giga attack") {
            rig.random.roll = 0f
            rig.startFight()
            rig.toPhase2()
            val frames = rig.record(30f) { frames -> ReactorManRig.runs(frames).any { it.first == "giga_stand" } }
            ReactorManRig.runs(frames).any { it.first == "giga_stand" } shouldBe true
        }
    }
})
