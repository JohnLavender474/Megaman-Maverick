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
        it("shuts the plate, docks, mends the barrels, lights up, smashes and powers the fists on, in that order") {
            val beats = listOf(
                WilyMechStandUp.RISE_START,
                WilyMechStandUp.PLATE_SHUT_TIME,
                WilyMechStandUp.DRIFT_DUR,
                WilyMechStandUp.DOCK_TIME,
                WilyMechStandUp.BARRELS_MENDED_TIME,
                WilyMechStandUp.LIT_TIME,
                WilyMechStandUp.SMASH_START,
                WilyMechStandUp.PLATFORM_HIT_TIME,
                WilyMechStandUp.FLOOR_HIT_TIME,
                WilyMechStandUp.WALL_STEP_HIT_TIME,
                WilyMechStandUp.SMASH_END,
                WilyMechStandUp.END
            )
            beats shouldBe beats.sorted()
            WilyMechStandUp.DOCK_TIME shouldBe WilyMechStandUp.RISE_END
        }

        it("drifts to the middle of the room before it goes up or down to the dock, and eases both in and out") {
            WilyMechStandUp.driftXRatio(0f) shouldBe 0f
            WilyMechStandUp.driftXRatio(WilyMechStandUp.DRIFT_X_DUR) shouldBe 1f
            WilyMechStandUp.driftYRatio(WilyMechStandUp.DRIFT_Y_START) shouldBe 0f
            WilyMechStandUp.driftYRatio(WilyMechStandUp.DRIFT_DUR) shouldBe 1f
            samples().all { WilyMechStandUp.driftXRatio(it) >= WilyMechStandUp.driftYRatio(it) } shouldBe true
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

        it("smashes the left fist down at the platform and then at the wall, and brings it back to rest, side pose") {
            val rest = Vector2(WilyMechFistMotion.REST_X, 150.5f)
            val out = Vector2()
            fun smash(time: Float) = WilyMechStandUp.smashFist(
                time = time,
                restY = rest.y,
                out = out
            )
            smash(WilyMechStandUp.SMASH_START - TICK) shouldBe WilyMechFistPose.SIDE
            out shouldBe rest
            smash(WilyMechStandUp.FLOOR_HIT_TIME) shouldBe WilyMechFistPose.DOWN
            out shouldBe Vector2(WilyMechStandUp.SMASH_X, WilyMechStandUp.SMASH_FLOOR_Y)
            smash(WilyMechStandUp.WALL_STEP_HIT_TIME) shouldBe WilyMechFistPose.DOWN
            out shouldBe Vector2(WilyMechStandUp.SMASH_WALL_X, WilyMechStandUp.SMASH_FLOOR_Y)
            smash(WilyMechStandUp.SMASH_END) shouldBe WilyMechFistPose.SIDE
            out shouldBe rest
        }
    }
})
