package com.megaman.maverick.game.weather

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val TOLERANCE = 0.0001f

class StormLookTimeTest : DescribeSpec({

    fun look(gustSeen: Boolean = false) = StormLookTime().apply {
        if (gustSeen) update(StormPhase.GUST, 0f, 1.5f, 2.5f)
    }

    describe("the default durations (telegraph 1.5 s, gust 2.5 s)") {

        it("give the art time from the telegraph start") {
            val time = look()
            time.update(StormPhase.TELEGRAPH, 0.7f, 1.5f, 2.5f)
            time.frontTime shouldBe (0.7f plusOrMinus TOLERANCE)
            time.motionTime shouldBe (0.7f plusOrMinus TOLERANCE)
            time.visible.shouldBeTrue()
            time.update(StormPhase.GUST, 1f, 1.5f, 2.5f)
            time.frontTime shouldBe (2.5f plusOrMinus TOLERANCE)
            time.tailTime shouldBe (-1.5f plusOrMinus TOLERANCE)
            time.update(StormPhase.CALM, 0.55f, 1.5f, 2.5f)
            time.frontTime shouldBe (4.55f plusOrMinus TOLERANCE)
            time.tailTime shouldBe (0.55f plusOrMinus TOLERANCE)
        }

        it("show nothing at the telegraph start and in calm once the tail has cleared") {
            val time = look(gustSeen = true)
            time.update(StormPhase.CALM, StormLookTime.TAIL_DURATION - 0.01f, 1.5f, 2.5f)
            time.visible.shouldBeTrue()
            time.update(StormPhase.CALM, StormLookTime.TAIL_DURATION, 1.5f, 2.5f)
            time.visible.shouldBeFalse()
            time.update(StormPhase.TELEGRAPH, 0f, 1.5f, 2.5f)
            time.visible.shouldBeFalse()
        }

        it("show nothing in a calm with no gust before it") {
            val time = look()
            time.update(StormPhase.CALM, 0f, 1.5f, 2.5f)
            time.visible.shouldBeFalse()
        }

        it("show nothing in calm after a reset") {
            val time = look(gustSeen = true)
            time.reset()
            time.update(StormPhase.CALM, 0.1f, 1.5f, 2.5f)
            time.visible.shouldBeFalse()
        }
    }

    describe("other durations") {

        it("start the front of a long telegraph 1.5 s before the gust") {
            val time = look()
            time.update(StormPhase.TELEGRAPH, 1.4f, 3f, 2.5f)
            time.visible.shouldBeFalse()
            time.update(StormPhase.TELEGRAPH, 2.25f, 3f, 2.5f)
            time.frontTime shouldBe (0.75f plusOrMinus TOLERANCE)
        }

        it("speed up the front of a short telegraph so that it arrives with the gust") {
            val time = look()
            time.update(StormPhase.TELEGRAPH, 0.375f, 0.75f, 2.5f)
            time.frontTime shouldBe (0.75f plusOrMinus TOLERANCE)
            time.update(StormPhase.TELEGRAPH, 0.75f, 0.75f, 2.5f)
            time.frontTime shouldBe (StormLookTime.ART_TELEGRAPH plusOrMinus TOLERANCE)
        }

        it("start the tail at the end of a long gust") {
            val time = look()
            time.update(StormPhase.GUST, 3.9f, 1.5f, 4f)
            time.tailTime shouldBe (-0.1f plusOrMinus TOLERANCE)
            time.update(StormPhase.CALM, 0.2f, 1.5f, 4f)
            time.tailTime shouldBe (0.2f plusOrMinus TOLERANCE)
            time.frontTime shouldBe (5.7f plusOrMinus TOLERANCE)
        }
    }

    describe("the sky step") {

        it("is step 1 in the first half of the telegraph, step 2 to the gust end, step 1 for 0.5 s, then calm") {
            val time = look()
            time.update(StormPhase.CALM, 1f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.CALM
            time.update(StormPhase.TELEGRAPH, 0f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_1
            time.update(StormPhase.TELEGRAPH, 0.74f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_1
            time.update(StormPhase.TELEGRAPH, 0.76f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_2
            time.update(StormPhase.GUST, 2.49f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_2
            time.update(StormPhase.CALM, 0.49f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_1
            time.update(StormPhase.CALM, 0.51f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.CALM
        }

        it("stays calm in a long telegraph until the veil shows, then splits the visible part at its middle") {
            val time = look()
            time.update(StormPhase.TELEGRAPH, 1.4f, 3f, 2.5f)
            time.skyStep shouldBe StormSkyStep.CALM
            time.update(StormPhase.TELEGRAPH, 1.6f, 3f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_1
            time.update(StormPhase.TELEGRAPH, 2.2f, 3f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_1
            time.update(StormPhase.TELEGRAPH, 2.3f, 3f, 2.5f)
            time.skyStep shouldBe StormSkyStep.STORM_2
        }

        it("is calm after a reset, also in the first 0.5 s of a calm") {
            val time = look()
            time.update(StormPhase.GUST, 1f, 1.5f, 2.5f)
            time.reset()
            time.skyStep shouldBe StormSkyStep.CALM
            time.update(StormPhase.CALM, 0.1f, 1.5f, 2.5f)
            time.skyStep shouldBe StormSkyStep.CALM
        }
    }
})
