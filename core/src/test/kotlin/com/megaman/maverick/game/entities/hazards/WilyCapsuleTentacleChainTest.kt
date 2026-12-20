package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val POINTS = 4

/** Where point [index] sits on the line from the anchor (0) to the tip (1): evenly spaced. */
private fun fraction(index: Int) = index.toFloat() / (POINTS - 1)

/** The point at [index] in tiles. */
private fun WilyCapsuleTentacleChain.tiles(index: Int) = point(index, Vector2()).scl(1f / T)

/** How far (tiles) [point] is from the line through [from] and [to], signed: left of the line is positive. */
private fun sideOfLine(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    return (dx * (point.y - from.y) - dy * (point.x - from.x)) / length
}

private fun WilyCapsuleTentacleChain.step(anchor: Vector2, tip: Vector2, slither: Float = 0f) =
    update(delta = STEP, anchor = anchor, tip = tip, slither = slither)

/** The largest difference (tiles) of a link's length from the mean link, along the anchor-to-tip line. */
private fun WilyCapsuleTentacleChain.spacingError(): Float {
    val anchor = tiles(0)
    val direction = tiles(POINTS - 1).sub(anchor)
    val length = direction.len()
    direction.scl(1f / length)
    var worst = 0f
    for (i in 1 until POINTS) {
        val link = tiles(i).sub(anchor).dot(direction) - tiles(i - 1).sub(anchor).dot(direction)
        worst = maxOf(worst, abs(link - length / (POINTS - 1)))
    }
    return worst
}

class WilyCapsuleTentacleChainTest : DescribeSpec({

    describe("no spring and no crack (owner, 2026-12-20, round 4)") {
        it("keeps each joint at its even place on the line in the frame the tip moves: no trail, no swing past a stop") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -2f * T)
            chain.reset(anchor, tip)
            var farthest = 0f
            repeat(90) { tick ->
                if (tick < 30) tip.add(18f * T * STEP, -6f * T * STEP)
                chain.step(anchor = anchor, tip = tip)
                for (i in 1..2) farthest = maxOf(
                    farthest,
                    chain.tiles(i).dst(Vector2(anchor).lerp(tip, fraction(i)).scl(1f / T))
                )
            }
            farthest shouldBeLessThan 0.001f
        }
    }

    describe("slither") {
        it("waves a moving claw's joints to the side of the line, at most the amplitude, slowly, from the anchor to the tip") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(3f * T, -6f * T)
            chain.reset(anchor, tip)
            val anchorTiles = Vector2()
            val tipTiles = tip.cpy().scl(1f / T)
            val last = FloatArray(3)
            val peak = FloatArray(3)
            val peakTick = IntArray(3)
            var fastest = 0f
            var signChanges = 0
            var lastSign = 0
            val seconds = 3f * WilyCapsuleTentacleChain.SLITHER_PERIOD
            val ticks = (seconds / STEP).toInt()
            for (tick in 0 until ticks) {
                chain.step(anchor = anchor, tip = tip, slither = 1f)
                for (i in 1..2) {
                    val side = sideOfLine(chain.tiles(i), anchorTiles, tipTiles)
                    if (tick > 0) fastest = maxOf(fastest, abs(side - last[i]) / STEP)
                    if (i == 1 && side != 0f) {
                        val sign = if (side > 0f) 1 else -1
                        if (lastSign != 0 && sign != lastSign) signChanges++
                        lastSign = sign
                    }
                    if (tick < WilyCapsuleTentacleChain.SLITHER_PERIOD / STEP && side > peak[i]) {
                        peak[i] = side
                        peakTick[i] = tick
                    }
                    last[i] = side
                }
            }
            for (i in 1..2) {
                peak[i] shouldBeGreaterThan 0.75f * WilyCapsuleTentacleChain.SLITHER_AMPLITUDE
                peak[i] shouldBeLessThan WilyCapsuleTentacleChain.SLITHER_AMPLITUDE + 0.001f
            }
            signChanges shouldBeInRange 5..7
            peakTick[1] shouldBeLessThan peakTick[2]
            val topSpeed = MathUtils.PI2 * WilyCapsuleTentacleChain.SLITHER_AMPLITUDE / WilyCapsuleTentacleChain.SLITHER_PERIOD
            fastest shouldBeLessThan topSpeed + 0.01f
            WilyCapsuleTentacleChain.SLITHER_AMPLITUDE shouldBe (0.125f plusOrMinus 0.0001f)
            WilyCapsuleTentacleChain.SLITHER_PERIOD shouldBe (2f plusOrMinus 0.0001f)
        }

        it("keeps a claw with no slither on the straight line") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -6f * T)
            chain.reset(anchor, tip)
            var farthest = 0f
            repeat(240) {
                chain.step(anchor = anchor, tip = tip)
                for (i in 1..2) farthest = maxOf(farthest, abs(chain.tiles(i).x))
            }
            farthest shouldBeLessThan 0.001f
        }
    }

    describe("even spacing (owner, 2026-12-20, round 5)") {
        it("gives every link the same length along the line, at any claw length and with the slither on") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            var worst = 0f
            for (length in listOf(12f, 9f, 5f, 2f)) {
                val tip = Vector2(length * 0.6f * T, -length * 0.8f * T)
                chain.reset(anchor, tip)
                repeat(120) {
                    chain.step(anchor = anchor, tip = tip, slither = 1f)
                    worst = maxOf(worst, chain.spacingError())
                }
            }
            worst shouldBeLessThan 0.001f
        }
    }

    describe("speed cap") {
        it("moves the drawn tip at most the cap when the tip jumps, keeps the joints evenly spaced on the way, and reaches the tip") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -4f * T)
            chain.reset(anchor, tip)
            tip.set(3f * T, -4f * T)
            val before = chain.tiles(POINTS - 1)
            chain.step(anchor = anchor, tip = tip)
            chain.tiles(POINTS - 1).dst(before) shouldBe (WilyCapsuleTentacleChain.JOINT_MAX_SPEED * STEP plusOrMinus 0.001f)
            var worst = chain.spacingError()
            repeat(30) {
                chain.step(anchor = anchor, tip = tip)
                worst = maxOf(worst, chain.spacingError())
            }
            worst shouldBeLessThan 0.001f
            chain.tiles(POINTS - 1).dst(Vector2(tip).scl(1f / T)) shouldBeLessThan 0.001f
            chain.tiles(2).dst(Vector2(anchor).lerp(tip, fraction(2)).scl(1f / T)) shouldBeLessThan 0.001f
        }
    }
})
