package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.entities.enemies.starkner.StarknerBlueTelegraphPose
import com.megaman.maverick.game.entities.enemies.starkner.starknerBlueTelegraphLean
import com.megaman.maverick.game.entities.enemies.starkner.starknerBlueTelegraphPose
import com.megaman.maverick.game.entities.enemies.starkner.starknerFadeBlinkOn
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedFlashPeriod
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedRingFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedTelegraphFlashing
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedTelegraphVibration
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowGlintDistance
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowGlintFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowTelegraphFlashing
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val FRAME = 1f / 60f

private fun <T> samples(duration: Float, value: (Float) -> T): List<T> {
    val out = ArrayList<T>()
    var i = 0
    while (i * FRAME < duration) {
        out.add(value(i * FRAME))
        i++
    }
    return out
}

private fun <T> runs(values: List<T>): List<Pair<T, Int>> {
    val out = ArrayList<Pair<T, Int>>()
    for (value in values) {
        if (out.isNotEmpty() && out.last().first == value) out[out.size - 1] = value to out.last().second + 1
        else out.add(value to 1)
    }
    return out
}

class StarknerTelegraphTest : DescribeSpec({

    describe("the blue wind-up") {
        it("squashes, rests, stretches, flashes for 4 frames, and stretches to the end") {
            val poses = runs(samples(Starkner.BLUE_TELEGRAPH_DUR) { starknerBlueTelegraphPose(it) })

            poses.map { it.first } shouldContainExactly listOf(
                StarknerBlueTelegraphPose.SQUASH,
                StarknerBlueTelegraphPose.REST,
                StarknerBlueTelegraphPose.STRETCH,
                StarknerBlueTelegraphPose.FLASH,
                StarknerBlueTelegraphPose.STRETCH
            )
            poses[3].second shouldBe 4
        }

        it("leans away from the target in the squash and toward it in the stretch, in whole NES px") {
            samples(Starkner.BLUE_SQUASH_END) { starknerBlueTelegraphLean(it) }.all { it < 0 } shouldBe true
            samples(Starkner.BLUE_TELEGRAPH_DUR) { it }
                .filter { it >= Starkner.BLUE_REST_END }
                .all { starknerBlueTelegraphLean(it) > 0 } shouldBe true
        }
    }

    describe("the yellow wind-up") {
        it("blinks to the flash frame twice") {
            val blinks = runs(samples(Starkner.YELLOW_TELEGRAPH_DUR) { starknerYellowTelegraphFlashing(it) })

            blinks.map { it.first } shouldContainExactly listOf(false, true, false, true, false)
        }

        it("pops the glints out, growing then shrinking through the 3 glint frames") {
            val distances = samples(Starkner.YELLOW_TELEGRAPH_DUR) { starknerYellowGlintDistance(it) }
            val frames = runs(samples(Starkner.YELLOW_TELEGRAPH_DUR) { starknerYellowGlintFrame(it) })

            distances.zipWithNext().all { (a, b) -> b >= a } shouldBe true
            distances.first() shouldBe Starkner.YELLOW_GLINT_NEAR
            distances.last() shouldBe Starkner.YELLOW_GLINT_NEAR + Starkner.YELLOW_GLINT_SPREAD
            frames.map { it.first } shouldContainExactly listOf(0, 1, 2, 1, 0)
        }
    }

    describe("the red wind-up") {
        it("grows the ring through its 4 frames in order") {
            val frames = runs(samples(Starkner.RED_TELEGRAPH_DUR) { starknerRedRingFrame(it) })

            frames.map { it.first } shouldContainExactly listOf(0, 1, 2, 3)
        }

        it("shakes 1 NES px from side to side") {
            val shakes = runs(samples(Starkner.RED_TELEGRAPH_DUR) { starknerRedTelegraphVibration(it) })

            shakes.map { it.first }.toSet() shouldBe setOf(1, -1)
            shakes.size shouldBeGreaterThan 8
        }

        it("flashes every 8, then 4, then 2 frames of the mock-up's 30 fps, on for half of each") {
            val periods = runs(samples(Starkner.RED_TELEGRAPH_DUR) { starknerRedFlashPeriod(it) })
            fun flashRuns(from: Float, to: Float) =
                runs(samples(Starkner.RED_TELEGRAPH_DUR) { it }.filter { it >= from && it < to }
                    .map { starknerRedTelegraphFlashing(it) }).filter { it.first }.map { it.second }

            periods.map { it.first } shouldContainExactly listOf(8f / 30f, 4f / 30f, 2f / 30f)
            flashRuns(0f, Starkner.RED_FLASH_SLOW_END).first() shouldBeInRange 7..9
            flashRuns(Starkner.RED_FLASH_FAST_END, Starkner.RED_TELEGRAPH_DUR).let { fastest ->
                fastest.size shouldBeGreaterThan 2
                fastest.all { it <= 3 } shouldBe true
            }
        }
    }

    describe("the fade blink") {
        it("stays on, then blinks on, off, on, off for 4 frames each before the effect is gone") {
            val duration = Starkner.RED_TELEGRAPH_DUR
            val beats = runs(samples(duration) { starknerFadeBlinkOn(it, duration) })

            beats.map { it.first } shouldContainExactly listOf(true, false, true, false)
            beats.drop(1).map { it.second }.all { it in 3..5 } shouldBe true
        }
    }
})
