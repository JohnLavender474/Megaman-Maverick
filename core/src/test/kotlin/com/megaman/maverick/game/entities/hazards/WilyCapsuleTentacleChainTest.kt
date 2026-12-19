package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import kotlin.math.abs

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private val FRACTIONS = floatArrayOf(0f, 0.3f, 0.6f, 1f)

/** The point at [index] in tiles. */
private fun WilyCapsuleTentacleChain.tiles(index: Int) = point(index, Vector2()).scl(1f / T)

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
                    writhe = 0f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                largestLag = maxOf(largestLag, tip.x / T * FRACTIONS[2] - chain.tiles(2).x)
            }
            largestLag shouldBeGreaterThan 0.5f
            var largestOvershoot = 0f
            repeat(60) {
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    writhe = 0f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                largestOvershoot = maxOf(largestOvershoot, chain.tiles(2).x - tip.x / T * FRACTIONS[2])
            }
            largestOvershoot shouldBeGreaterThan 0.1f
        }
    }

    describe("writhe") {
        it("keeps a still claw's body off the straight line while it writhes, and on it when it does not") {
            for (writhe in floatArrayOf(0f, 1f)) {
                val chain = WilyCapsuleTentacleChain(FRACTIONS)
                val anchor = Vector2(0f, 0f)
                val tip = Vector2(0f, -6f * T)
                chain.reset(anchor, tip)
                var farthest = 0f
                repeat(120) {
                    chain.update(
                        delta = STEP,
                        anchor = anchor,
                        tip = tip,
                        writhe = writhe,
                        minLinkLength = 0f,
                        bowSide = 1f,
                    droop = 1f
                    )
                    for (i in 1..2) farthest = maxOf(farthest, abs(chain.tiles(i).x))
                }
                if (writhe == 0f) farthest shouldBeLessThan 0.01f else farthest shouldBeGreaterThan 0.3f
            }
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
                    writhe = 0f,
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
            peak[1] shouldBeGreaterThan 0.4f
            peak[2] shouldBeGreaterThan 0.4f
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
                    writhe = 1f,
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
