package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import java.util.Random
import kotlin.math.sqrt

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val MOUTH_LEFT = 10f * PPM
private const val MOUTH_RIGHT = 13f * PPM
private const val MOUTH_BOTTOM = 5f * PPM
private const val MOUTH_TOP = 6.2f * PPM
private val MOUTH = floatArrayOf(
    MOUTH_LEFT, MOUTH_BOTTOM,
    11f * PPM, 5.25f * PPM,
    11.5f * PPM, 6f * PPM,
    MOUTH_RIGHT, MOUTH_TOP
)

private fun distanceToMouth(x: Float, y: Float): Float {
    var nearest = Float.MAX_VALUE
    for (i in 0 until MOUTH.size / 2 - 1) {
        val ax = MOUTH[i * 2]
        val ay = MOUTH[i * 2 + 1]
        val dx = MOUTH[i * 2 + 2] - ax
        val dy = MOUTH[i * 2 + 3] - ay
        val along = (((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
        val offX = x - ax - along * dx
        val offY = y - ay - along * dy
        val distance = sqrt(offX * offX + offY * offY)
        if (distance < nearest) nearest = distance
    }
    return nearest
}

class RiftSandGrainsTest : DescribeSpec({

    val violent = RiftStormLevel.of(RiftStormLevel.MAX).grains!!
    val reach = violent.maxSpeedX * RiftSandGrains.BURST_SPEED_SCALE * RiftSandGrains.LIFE

    fun grainsIn(wind: Facing): RiftSandGrains {
        val grains = RiftSandGrains(SeededRandom(Random(11L)))
        grains.reset(
            wind = wind,
            mouth = MOUTH,
            tuning = violent
        )
        return grains
    }

    it("starts each grain at most one NES px off the mouth, all along it") {
        val grains = grainsIn(Facing.LEFT)
        var leftmost = Float.MAX_VALUE
        var rightmost = -Float.MAX_VALUE
        repeat(2000) {
            grains.reset(
                wind = Facing.LEFT,
                mouth = MOUTH,
                tuning = violent
            )
            grains.update(0f)
            val pieces = grains.grains
            pieces.count shouldBe 1
            withClue("grain at ${pieces.x[0]}, ${pieces.y[0]}") {
                distanceToMouth(pieces.x[0], pieces.y[0]) shouldBeLessThan RiftSandGrains.MOUTH_SPREAD + 0.01f
            }
            if (pieces.x[0] < leftmost) leftmost = pieces.x[0]
            if (pieces.x[0] > rightmost) rightmost = pieces.x[0]
        }
        leftmost shouldBeLessThan MOUTH_LEFT + 0.1f * PPM
        rightmost shouldBeGreaterThan MOUTH_RIGHT - 0.1f * PPM
    }

    it("refuses a mouth with one vertex, or with no length") {
        val grains = RiftSandGrains(SeededRandom(Random(11L)))
        shouldThrow<IllegalArgumentException> {
            grains.reset(
                wind = Facing.LEFT,
                mouth = floatArrayOf(1f, 2f),
                tuning = violent
            )
        }
        shouldThrow<IllegalArgumentException> {
            grains.reset(
                wind = Facing.LEFT,
                mouth = floatArrayOf(1f, 2f, 1f, 2f),
                tuning = violent
            )
        }
    }

    it("blows grains out of the opening downwind, a short way, and keeps each one shorter than its life") {
        listOf(Facing.LEFT, Facing.RIGHT).forEach { wind ->
            val grains = grainsIn(wind)
            var seen = 0
            repeat(Math.round(5f / STEP)) {
                grains.update(STEP)
                val pieces = grains.grains
                seen = maxOf(seen, pieces.count)
                for (i in 0 until pieces.count) withClue("$wind grain $i") {
                    (pieces.velocityX[i] * wind.value) shouldBeGreaterThan 0f
                    pieces.time[i] shouldBeLessThan RiftSandGrains.LIFE
                    if (wind == Facing.LEFT) {
                        pieces.x[i] shouldBeGreaterThan MOUTH_LEFT - reach
                        pieces.x[i] shouldBeLessThan MOUTH_RIGHT + RiftSandGrains.MOUTH_SPREAD
                    } else {
                        pieces.x[i] shouldBeGreaterThan MOUTH_LEFT - RiftSandGrains.MOUTH_SPREAD
                        pieces.x[i] shouldBeLessThan MOUTH_RIGHT + reach
                    }
                    pieces.y[i] shouldBeGreaterThan MOUTH_BOTTOM - PPM
                    pieces.y[i] shouldBeLessThan MOUTH_TOP + PPM
                }
            }
            seen shouldBeGreaterThan 0
            seen shouldBeLessThanOrEqual RiftSandGrains.CAPACITY
        }
    }

    it("fades each grain out in steps, and builds nothing: the count stays within its buffer over a long run") {
        val grains = grainsIn(Facing.LEFT)
        val counts = ArrayList<Int>()
        repeat(Math.round(20f / STEP)) {
            grains.update(STEP)
            counts.add(grains.grains.count)
            for (i in 0 until grains.grains.count) {
                val alpha = grains.alphaOf(i)
                (alpha * RiftSandGrains.FADE_STEPS) shouldBe Math.round(alpha * RiftSandGrains.FADE_STEPS).toFloat()
                alpha shouldBeGreaterThan 0f
            }
        }
        counts.max() shouldBeLessThanOrEqual RiftSandGrains.CAPACITY
        counts.subList(counts.size / 2, counts.size).min() shouldBeGreaterThan 0
    }

    it("blows in bursts of dense, faster grains and lulls of a few, in its own rhythm") {
        val grains = grainsIn(Facing.LEFT)
        val seconds = 60f
        val frames = Math.round(seconds / STEP)
        var denseFrames = 0
        var sparseFrames = 0
        var bursts = 0
        var inDenseRun = false
        var fastest = 0f
        repeat(frames) {
            grains.update(STEP)
            val pieces = grains.grains
            val count = pieces.count
            if (count >= 12) denseFrames++
            if (count <= 6) sparseFrames++
            if (!inDenseRun && count >= 12) {
                inDenseRun = true
                bursts++
            } else if (inDenseRun && count <= 6) inDenseRun = false
            for (i in 0 until count) {
                val speed = Math.abs(pieces.velocityX[i])
                speed shouldBeGreaterThan violent.minSpeedX - 0.01f
                speed shouldBeLessThan violent.maxSpeedX * RiftSandGrains.BURST_SPEED_SCALE + 0.01f
                if (speed > fastest) fastest = speed
            }
        }
        withClue("bursts in $seconds s") {
            val longestCycle = RiftSandGrains.MAX_BURST_TIME + RiftSandGrains.MAX_LULL_TIME
            val shortestCycle = RiftSandGrains.MIN_BURST_TIME + RiftSandGrains.MIN_LULL_TIME
            bursts shouldBeGreaterThanOrEqual (seconds / longestCycle * 0.7f).toInt()
            bursts shouldBeLessThanOrEqual (seconds / shortestCycle).toInt() + 1
        }
        withClue("dense frames $denseFrames, sparse frames $sparseFrames of $frames") {
            denseFrames shouldBeGreaterThan frames / 7
            denseFrames shouldBeLessThan frames * 11 / 20
            sparseFrames shouldBeGreaterThan frames * 7 / 20
        }
        fastest shouldBeGreaterThan violent.maxSpeedX
    }

    it("draws each grain as a streak of 1 to 3 NES px, longer when faster, trailing upwind of the grain") {
        listOf(Facing.LEFT, Facing.RIGHT).forEach { wind ->
            val grains = grainsIn(wind)
            val lengths = HashSet<Int>()
            repeat(Math.round(10f / STEP)) {
                grains.update(STEP)
                val pieces = grains.grains
                for (i in 0 until pieces.count) withClue("$wind grain $i") {
                    val length = grains.streakNesPxOf(i)
                    val flown = Math.abs(pieces.velocityX[i]) * RiftSandGrains.STREAK_TIME / SandGrainArt.SIZE
                    length shouldBe Math.round(flown).coerceIn(
                        minimumValue = 1,
                        maximumValue = violent.maxStreakNesPx
                    )
                    lengths.add(length)
                    val left = grains.streakLeftOf(i)
                    val right = left + length * SandGrainArt.SIZE
                    val half = SandGrainArt.SIZE / 2f
                    if (wind == Facing.LEFT) left shouldBe pieces.x[i] - half
                    else right shouldBe pieces.x[i] + half
                }
            }
            lengths shouldBe setOf(2, 3)
        }
    }

    it("ends each grain that enters a stop rect, until its next reset") {
        val stop = GameRectangle(MOUTH_LEFT - 2f * PPM, MOUTH_BOTTOM - 2f * PPM, PPM, 5f * PPM)
        fun grainsInAndPastStop(grains: RiftSandGrains): Int {
            var inOrPast = 0
            repeat(Math.round(5f / STEP)) {
                grains.update(STEP)
                val pieces = grains.grains
                for (i in 0 until pieces.count) {
                    if (pieces.x[i] < stop.getMaxX() && pieces.y[i] >= stop.getY() && pieces.y[i] <= stop.getMaxY())
                        inOrPast++
                }
            }
            return inOrPast
        }

        val grains = grainsIn(Facing.LEFT)
        grains.addStop(stop)
        grainsInAndPastStop(grains) shouldBe 0
        grains.reset(
            wind = Facing.LEFT,
            mouth = MOUTH,
            tuning = violent
        )
        grainsInAndPastStop(grains) shouldBeGreaterThan 0
    }

    it("blows slower grains in shorter streaks at storm level 3") {
        val tuning = RiftStormLevel.of(3).grains!!
        val grains = RiftSandGrains(SeededRandom(Random(11L)))
        grains.reset(
            wind = Facing.LEFT,
            mouth = MOUTH,
            tuning = tuning
        )
        var seen = 0
        var fastest = 0f
        repeat(Math.round(10f / STEP)) {
            grains.update(STEP)
            val pieces = grains.grains
            for (i in 0 until pieces.count) {
                val speed = Math.abs(pieces.velocityX[i])
                speed shouldBeGreaterThan tuning.minSpeedX - 0.01f
                speed shouldBeLessThan tuning.maxSpeedX * RiftSandGrains.BURST_SPEED_SCALE + 0.01f
                grains.streakNesPxOf(i) shouldBeLessThanOrEqual 2
                if (speed > fastest) fastest = speed
                seen++
            }
        }
        seen shouldBeGreaterThan 0
        fastest shouldBeLessThan violent.maxSpeedX
    }

    it("draws its grains only in the lightest shades") {
        val grains = grainsIn(Facing.LEFT)
        var seen = 0
        repeat(Math.round(5f / STEP)) {
            grains.update(STEP)
            val pieces = grains.grains
            for (i in 0 until pieces.count) {
                pieces.variant[i].toInt() shouldBeGreaterThanOrEqual SandGrainArt.COLORS - RiftSandGrains.LIGHT_SHADES
                pieces.variant[i].toInt() shouldBeLessThanOrEqual SandGrainArt.COLORS - 1
                seen++
            }
        }
        seen shouldBeGreaterThan 0
    }
})
