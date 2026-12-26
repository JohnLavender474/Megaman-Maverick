package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.Array
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class StormCycleTest : DescribeSpec({

    lateinit var cycle: StormCycle
    lateinit var changes: Array<StormPhase>
    val record: (StormPhase) -> Unit = { changes.add(it) }

    beforeEach {
        cycle = StormCycle()
        changes = Array()
    }

    fun advanceTo(time: Float, from: Float) = cycle.update(
        delta = time - from,
        holdAtCalmEnd = false,
        onPhaseChange = record
    )

    describe("the phase times") {

        it("goes calm, telegraph at 3 s, gust at 4.5 s and calm at 7 s with the default durations") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            cycle.phase shouldBe StormPhase.CALM

            advanceTo(2.9f, from = 0f)
            cycle.phase shouldBe StormPhase.CALM
            advanceTo(3.1f, from = 2.9f)
            cycle.phase shouldBe StormPhase.TELEGRAPH
            advanceTo(4.4f, from = 3.1f)
            cycle.phase shouldBe StormPhase.TELEGRAPH
            advanceTo(4.6f, from = 4.4f)
            cycle.phase shouldBe StormPhase.GUST
            advanceTo(6.9f, from = 4.6f)
            cycle.phase shouldBe StormPhase.GUST
            advanceTo(7.1f, from = 6.9f)
            cycle.phase shouldBe StormPhase.CALM

            changes.toList() shouldBe listOf(StormPhase.TELEGRAPH, StormPhase.GUST, StormPhase.CALM)
        }

        it("uses custom durations") {
            cycle.reset(calm = 1f, telegraph = 0.5f, gust = 2f, offset = 0f)

            advanceTo(1.1f, from = 0f)
            cycle.phase shouldBe StormPhase.TELEGRAPH
            advanceTo(1.6f, from = 1.1f)
            cycle.phase shouldBe StormPhase.GUST
            advanceTo(3.4f, from = 1.6f)
            cycle.phase shouldBe StormPhase.GUST
            advanceTo(3.6f, from = 3.4f)
            cycle.phase shouldBe StormPhase.CALM
        }

        it("gives the time in the current phase") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            cycle.update(
                delta = 4.75f,
                holdAtCalmEnd = false,
                onPhaseChange = record
            )

            cycle.phase shouldBe StormPhase.GUST
            cycle.timeInPhase shouldBe (0.25f plusOrMinus 0.0001f)
        }
    }

    describe("the phase offset") {

        it("starts the cycle that many seconds in, with no phase change reported") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 4f)

            cycle.phase shouldBe StormPhase.TELEGRAPH
            cycle.timeInPhase shouldBe (1f plusOrMinus 0.0001f)
            changes.size shouldBe 0

            cycle.update(
                delta = 0.6f,
                holdAtCalmEnd = false,
                onPhaseChange = record
            )
            cycle.phase shouldBe StormPhase.GUST
        }

        it("wraps an offset longer than one cycle") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 12f)

            cycle.phase shouldBe StormPhase.GUST
            cycle.timeInPhase shouldBe (0.5f plusOrMinus 0.0001f)
        }
    }

    describe("a reset") {

        it("restarts at calm") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            cycle.update(
                delta = 5f,
                holdAtCalmEnd = false,
                onPhaseChange = record
            )
            cycle.phase shouldBe StormPhase.GUST

            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)

            cycle.phase shouldBe StormPhase.CALM
            cycle.timeInPhase shouldBe 0f
        }
    }

    describe("a delta that crosses several phase boundaries") {

        it("ends in the right phase and reports each change in order") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)

            cycle.update(
                delta = 7.5f,
                holdAtCalmEnd = false,
                onPhaseChange = record
            )

            cycle.phase shouldBe StormPhase.CALM
            cycle.timeInPhase shouldBe (0.5f plusOrMinus 0.0001f)
            changes.toList() shouldBe listOf(StormPhase.TELEGRAPH, StormPhase.GUST, StormPhase.CALM)
        }

        it("reports a phase with no duration and goes on to the next one") {
            cycle.reset(calm = 1f, telegraph = 0f, gust = 1f, offset = 0f)

            cycle.update(
                delta = 1.5f,
                holdAtCalmEnd = false,
                onPhaseChange = record
            )

            cycle.phase shouldBe StormPhase.GUST
            changes.toList() shouldBe listOf(StormPhase.TELEGRAPH, StormPhase.GUST)
        }
    }

    describe("the next gust") {

        it("lasts the length set in the telegraph, and the cycle keeps its calm and telegraph") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            advanceTo(3.5f, from = 0f)
            cycle.phase shouldBe StormPhase.TELEGRAPH

            cycle.setGust(1f)

            advanceTo(5.4f, from = 3.5f)
            cycle.phase shouldBe StormPhase.GUST
            advanceTo(5.6f, from = 5.4f)
            cycle.phase shouldBe StormPhase.CALM
            advanceTo(8.6f, from = 5.6f)
            cycle.phase shouldBe StormPhase.TELEGRAPH
        }

        it("throws during a gust and for a negative length") {
            cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            shouldThrow<IllegalArgumentException> { cycle.setGust(-1f) }

            advanceTo(5f, from = 0f)
            cycle.phase shouldBe StormPhase.GUST
            shouldThrow<IllegalArgumentException> { cycle.setGust(1f) }
        }
    }

    describe("bad durations") {

        it("throws for a negative duration") {
            shouldThrow<IllegalArgumentException> {
                cycle.reset(calm = -1f, telegraph = 1.5f, gust = 2.5f, offset = 0f)
            }
        }

        it("throws for a cycle with no duration") {
            shouldThrow<IllegalArgumentException> {
                cycle.reset(calm = 0f, telegraph = 0f, gust = 0f, offset = 0f)
            }
        }

        it("throws for a negative offset") {
            shouldThrow<IllegalArgumentException> {
                cycle.reset(calm = 3f, telegraph = 1.5f, gust = 2.5f, offset = -1f)
            }
        }
    }
})
