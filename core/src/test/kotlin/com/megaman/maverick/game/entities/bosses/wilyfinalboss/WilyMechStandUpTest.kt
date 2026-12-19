package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val TICK = 1f / 60f

class WilyMechStandUpTest : DescribeSpec({

    fun samples(seconds: Float = WilyMechStandUp.END): List<Float> {
        val times = ArrayList<Float>()
        var t = 0f
        while (t < seconds) {
            times.add(t)
            t += TICK
        }
        return times
    }

    describe("the stand-up timeline") {
        it("drifts, rises, docks, links the veins, lights up, smashes and closes the plate, in that order") {
            val beats = listOf(
                WilyMechStandUp.RISE_START,
                WilyMechStandUp.DRIFT_DUR,
                WilyMechStandUp.DOCK_TIME,
                WilyMechStandUp.LINK_END,
                WilyMechStandUp.LIT_TIME,
                WilyMechStandUp.SMASH_START,
                WilyMechStandUp.SMASH_HIT_TIME,
                WilyMechStandUp.PLATE_CLOSE_TIME,
                WilyMechStandUp.END
            )
            beats shouldBe beats.sorted()
            WilyMechStandUp.DOCK_TIME shouldBe WilyMechStandUp.RISE_END
            WilyMechStandUp.LINK_START shouldBe WilyMechStandUp.DOCK_TIME
        }

        it("eases the drift from 0 to 1 over its duration") {
            WilyMechStandUp.driftRatio(0f) shouldBe 0f
            WilyMechStandUp.driftRatio(WilyMechStandUp.DRIFT_DUR / 2f) shouldBe (0.5f plusOrMinus 1e-4f)
            WilyMechStandUp.driftRatio(WilyMechStandUp.DRIFT_DUR) shouldBe 1f
            WilyMechStandUp.driftRatio(WilyMechStandUp.END) shouldBe 1f
        }

        it("lifts the mech from lying to standing in whole art px, never down, a third in each heave") {
            val drops = samples().map { WilyMechStandUp.dropY(it) }
            drops.first() shouldBe WilyMechPose.LYING_OFFSET_Y
            drops.last() shouldBe 0
            drops.zipWithNext().forEach { (a, b) -> b shouldBeLessThanOrEqual a }
            for (heave in 0..WilyMechStandUp.HEAVES) {
                val time = WilyMechStandUp.heaveStart(heave)
                WilyMechStandUp.dropY(time) shouldBe
                    WilyMechPose.LYING_OFFSET_Y - heave * WilyMechPose.LYING_OFFSET_Y / WilyMechStandUp.HEAVES
            }
        }

        it("steps the light up 0, 1, 2, 3, 4 and is lit at the flash") {
            samples().map { WilyMechStandUp.lightFrame(it) }.distinct() shouldBe listOf(0, 1, 2, 3, 4)
            WilyMechStandUp.lightFrame(WilyMechStandUp.LIT_TIME) shouldBe WilyMechPose.LIT_FRAME
            WilyMechStandUp.flashAlpha(WilyMechStandUp.LIT_TIME) shouldBe 1f
        }

        it("flashes once, for about a quarter second, and not before the lit level") {
            val shown = samples().map { WilyMechStandUp.flashAlpha(it) > 0f }
            val starts = shown.zipWithNext().count { (a, b) -> !a && b }
            starts shouldBe 1
            (shown.count { it } * TICK) shouldBe (0.26f plusOrMinus 0.06f)
            samples().filter { WilyMechStandUp.flashAlpha(it) > 0f }
                .all { WilyMechStandUp.lightFrame(it) == WilyMechPose.LIT_FRAME } shouldBe true
        }

        it("grows the vein joints from the head out over the link window") {
            val maxStep = 10
            val times = (0..maxStep).map { WilyMechStandUp.jointLinkTime(it, maxStep) }
            times.first() shouldBe WilyMechStandUp.LINK_START
            times shouldBe times.sorted()
            (times.last() < WilyMechStandUp.LINK_END) shouldBe true
        }

        it("runs the vein pulse once, right after the link") {
            WilyMechStandUp.pulseTime(WilyMechStandUp.LINK_END - TICK) shouldBe -1f
            WilyMechStandUp.pulseTime(WilyMechStandUp.LINK_END) shouldBe 0f
            WilyMechStandUp.pulseTime(WilyMechStandUp.LINK_END + WilyMechVeins.PULSE_DUR + TICK) shouldBe -1f
        }

        it("smashes a fist down onto the hit point at the hit time and brings it back to rest, side pose") {
            val out = Vector2()
            fun smash(time: Float) = WilyMechStandUp.smashFist(
                time = time,
                restX = 34f,
                restY = 150.5f,
                hitX = 80f,
                hitY = 100f,
                out = out
            )
            smash(WilyMechStandUp.SMASH_START - TICK) shouldBe WilyMechFistPose.SIDE
            out shouldBe Vector2(34f, 150.5f)
            smash(WilyMechStandUp.SMASH_START + WilyMechStandUp.SMASH_RISE_DUR) shouldBe WilyMechFistPose.DOWN
            out.x shouldBe (80f plusOrMinus 1e-3f)
            out.y shouldBe (100f - WilyMechStandUp.SMASH_HOVER plusOrMinus 1e-3f)
            smash(WilyMechStandUp.SMASH_HIT_TIME) shouldBe WilyMechFistPose.SIDE
            out shouldBe Vector2(80f, 100f)
            smash(WilyMechStandUp.SMASH_END) shouldBe WilyMechFistPose.SIDE
            out shouldBe Vector2(34f, 150.5f)
        }
    }
})
