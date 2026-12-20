package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private val FRACTIONS = floatArrayOf(0f, 0.3f, 0.6f, 1f)

/** The point at [index] in tiles. */
private fun WilyCapsuleTentacleChain.tiles(index: Int) = point(index, Vector2()).scl(1f / T)

/** How far (tiles) [point] is from the line through [from] and [to]. */
private fun distanceFromLine(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 0.0001f) return point.dst(from)
    return abs((point.x - from.x) * dy - (point.y - from.y) * dx) / length
}

/**
 * Runs a claw through the moves of a lunge: a stab from the hang down and out at 11 tiles per second
 * with a crack, a 1 s stop, and a 6-tile sweep at 9 tiles per second with a crack, then a 0.5 s stop. Returns the
 * farthest (tiles) that a joint gets from the line from the anchor to the tip.
 */
private fun farthestFromTipLine(): Float {
    val chain = WilyCapsuleTentacleChain(FRACTIONS)
    val anchor = Vector2(0f, 0f)
    val tip = Vector2(0f, -2f * T)
    chain.reset(anchor, tip)
    var farthest = 0f
    fun step() {
        chain.update(
            delta = STEP,
            anchor = anchor,
            tip = tip,
            sway = 0f,
            stiffness = 1f,
            minLinkLength = 0f,
            bowSide = 1f,
            droop = 1f
        )
        for (i in 1..2) farthest = maxOf(farthest, distanceFromLine(chain.tiles(i), Vector2(), tip.cpy().scl(1f / T)))
    }
    fun moveTip(toX: Float, toY: Float, speed: Float) {
        val goal = Vector2(toX * T, toY * T)
        while (!tip.epsilonEquals(goal, 0.01f)) {
            val left = tip.dst(goal)
            val stepLength = speed * T * STEP
            if (left <= stepLength) tip.set(goal) else tip.add((goal.x - tip.x) / left * stepLength, (goal.y - tip.y) / left * stepLength)
            step()
        }
    }
    chain.crack(1f)
    moveTip(toX = 5f, toY = -8f, speed = 11f)
    repeat(60) { step() }
    chain.crack(-1f)
    moveTip(toX = -1f, toY = -8f, speed = 9f)
    repeat(30) { step() }
    return farthest
}

class WilyCapsuleTentacleChainTest : DescribeSpec({

    describe("lag and overshoot") {
        it("trails a fast tip with the joint next to it, and swings past the tip's line when the tip stops") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -2f * T)
            chain.reset(anchor, tip)
            var largestLag = 0f
            repeat(30) {
                tip.x += 11f * T * STEP
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 0f,
                    stiffness = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                largestLag = maxOf(largestLag, tip.x / T * FRACTIONS[2] - chain.tiles(2).x)
            }
            largestLag shouldBeGreaterThan 0.2f
            var largestOvershoot = 0f
            repeat(60) {
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 0f,
                    stiffness = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                largestOvershoot = maxOf(largestOvershoot, chain.tiles(2).x - tip.x / T * FRACTIONS[2])
            }
            largestOvershoot shouldBeGreaterThan 0.02f
        }
    }

    describe("no writhe") {
        it("keeps a still claw's joints on the straight line from the anchor to the tip") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -6f * T)
            chain.reset(anchor, tip)
            var farthest = 0f
            repeat(240) {
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 0f,
                    stiffness = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                for (i in 1..2) farthest = maxOf(farthest, abs(chain.tiles(i).x))
            }
            farthest shouldBeLessThan 0.001f
        }
    }

    describe("sway") {
        it("swings a still claw's joints left and right together, at most the sway amplitude, slowly") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(3f * T, -6f * T)
            chain.reset(anchor, tip)
            val restX = FloatArray(4) { i -> tip.x / T * FRACTIONS[i] }
            val lastX = FloatArray(4)
            var peak = 0f
            var fastest = 0f
            var apart = 0
            repeat(300) { tick ->
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 1f,
                    stiffness = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                val offsets = FloatArray(4) { i -> chain.tiles(i).x - restX[i] }
                for (i in 1..2) {
                    peak = maxOf(peak, abs(offsets[i]))
                    if (tick > 0) fastest = maxOf(fastest, abs(chain.tiles(i).x - lastX[i]) / STEP)
                    lastX[i] = chain.tiles(i).x
                }
                if (abs(offsets[1]) > 0.03f && abs(offsets[2]) > 0.03f && offsets[1] * offsets[2] < 0f) apart++
            }
            peak shouldBeGreaterThan 0.18f
            peak shouldBeLessThan WilyCapsuleTentacleChain.SWAY_AMPLITUDE + 0.02f
            fastest shouldBeLessThan 1.6f
            apart shouldBe 0
        }
    }

    describe("calm body") {
        it("keeps the joints near the line from the anchor to the tip through a stab, a stop and a sweep (0.88 tiles before)") {
            farthestFromTipLine() shouldBeLessThan 0.45f
        }
    }

    describe("whip crack") {
        it("runs a sideways bump from the joint next to the anchor to the joint next to the tip") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -6f * T)
            chain.reset(anchor, tip)
            chain.crack(1f)
            val peakTick = IntArray(3)
            val peak = FloatArray(3)
            for (tick in 0 until 90) {
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 0f,
                    stiffness = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                for (i in 1..2) {
                    val side = abs(chain.tiles(i).x)
                    if (side > peak[i]) {
                        peak[i] = side
                        peakTick[i] = tick
                    }
                }
            }
            peak[1] shouldBeGreaterThan 0.15f
            peak[2] shouldBeGreaterThan 0.15f
            peakTick[1] shouldBeLessThan peakTick[2]
        }
    }

    describe("link floor") {
        it("keeps each link at least the floor long, also while the tip sweeps fast under the anchor") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(-3f * T, -6f * T)
            chain.reset(anchor, tip)
            val floor = 2.75f * T
            repeat(60) {
                tip.x += 11f * T * STEP
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    sway = 0f,
                    stiffness = 1f,
                    minLinkLength = floor,
                    bowSide = -1f,
                    droop = 1f
                )
                for (i in 1 until chain.pointCount)
                    chain.tiles(i).dst(chain.tiles(i - 1)) shouldBeGreaterThanOrEqual 2.75f * 0.99f
            }
        }
    }
})
