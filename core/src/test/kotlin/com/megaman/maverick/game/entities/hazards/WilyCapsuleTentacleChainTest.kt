package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array as GdxArray
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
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

    describe("slow writhe") {
        it("moves a still claw's joints sideways at most 2 tiles per second at full writhe, so their paths read") {
            val chain = WilyCapsuleTentacleChain(FRACTIONS)
            val anchor = Vector2(0f, 0f)
            val tip = Vector2(0f, -6f * T)
            chain.reset(anchor, tip)
            val last = FloatArray(4)
            var fastest = 0f
            repeat(240) { tick ->
                chain.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = tip,
                    writhe = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
                for (i in 1..2) {
                    val x = chain.tiles(i).x
                    if (tick > 60) fastest = maxOf(fastest, abs(x - last[i]) / STEP)
                    last[i] = x
                }
            }
            fastest shouldBeGreaterThan 0.3f
            fastest shouldBeLessThan 2f
        }
    }

    describe("prediction") {
        it("predicts the points that the chain reaches when the tip moves to its goal, and leaves the live chain") {
            val anchor = Vector2(0f, 0f)
            val start = Vector2(-2f * T, -4f * T)
            val goal = Vector2(4f * T, -5f * T)
            val speed = 11f * T
            val live = WilyCapsuleTentacleChain(FRACTIONS)
            live.reset(anchor, start)
            live.crack(1f)
            repeat(10) {
                live.update(
                    delta = STEP,
                    anchor = anchor,
                    tip = start,
                    writhe = 1f,
                    minLinkLength = 0f,
                    bowSide = 1f,
                    droop = 1f
                )
            }
            val before = Vector2()
            live.point(2, before)
            val leads = floatArrayOf(5 * STEP, 10 * STEP, 20 * STEP)
            val out = GdxArray<Vector2>().also { repeat(leads.size * FRACTIONS.size) { _ -> it.add(Vector2()) } }
            live.predict(
                leads = leads,
                anchor = anchor,
                tipStart = start,
                tipGoal = goal,
                tipSpeed = speed,
                writhe = 1f,
                minLinkLength = 0f,
                bowSide = 1f,
                droop = 1f,
                out = out
            )
            live.point(2, Vector2()) shouldBe before

            val tip = Vector2(start)
            var tick = 0
            for (k in leads.indices) {
                while (tick < Math.round(leads[k] / STEP)) {
                    tick++
                    val travel = minOf(speed * tick * STEP, start.dst(goal))
                    tip.set(start).lerp(goal, travel / start.dst(goal))
                    live.update(
                        delta = STEP,
                        anchor = anchor,
                        tip = tip,
                        writhe = 1f,
                        minLinkLength = 0f,
                        bowSide = 1f,
                        droop = 1f
                    )
                }
                for (i in 1..2) out[k * FRACTIONS.size + i].dst(live.point(i, Vector2())) shouldBeLessThan 0.5f
            }
            out[2 * FRACTIONS.size + 2].dst(before) shouldBeGreaterThan T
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
