package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.SeededRandom
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import kotlin.math.abs

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

/** The drift of a claw that rolled with [seed], in tiles, every frame for [seconds]. */
private fun driftTrack(seed: Long, seconds: Float = 120f): List<Vector2> {
    val drift = WilyCapsuleClawDrift()
    drift.roll(SeededRandom(seed))
    return (0 until (seconds / STEP).toInt()).map {
        drift.offset(
            time = it * STEP,
            out = Vector2()
        ).scl(1f / T)
    }
}

class WilyCapsuleClawDriftTest : DescribeSpec({

    it("wanders within 1.15 tiles in x and 0.85 in y of the pose, and uses most of that room") {
        for (seed in 1L..8L) {
            val track = driftTrack(seed)
            track.maxOf { abs(it.x) } shouldBeLessThan 1.151f
            track.maxOf { abs(it.y) } shouldBeLessThan 0.851f
            track.maxOf { abs(it.x) } shouldBeGreaterThan 0.7f
            track.maxOf { abs(it.y) } shouldBeGreaterThan 0.5f
        }
    }

    it("is unhurried and smooth: at most about 1.3 tiles per second, about 0.45 on average, no lunge") {
        for (seed in 1L..8L) {
            val track = driftTrack(seed)
            val speeds = (1 until track.size).map { track[it].dst(track[it - 1]) / STEP }
            val accelerations = (1 until speeds.size).map { abs(speeds[it] - speeds[it - 1]) / STEP }
            withClue("seed $seed: fastest (tiles per second)") { speeds.max() shouldBeLessThan 1.4f }
            withClue("seed $seed: mean (tiles per second)") { speeds.average().toFloat() shouldBeLessThan 0.6f }
            withClue("seed $seed: sharpest speed change (tiles per second squared)") {
                accelerations.max() shouldBeLessThan 2.5f
            }
        }
    }

    it("drifts the two claws out of sync: claws that roll apart are seldom near the same offset") {
        val left = driftTrack(seed = 11L)
        val right = driftTrack(seed = 12L)
        val apart = left.indices.map { left[it].dst(right[it]) }
        withClue("mean distance between the two drifts (tiles)") { apart.average().toFloat() shouldBeGreaterThan 0.4f }
    }
})
