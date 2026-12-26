package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val NO_PULL = Vector2()

private fun WilyCapsuleHullMotion.center() = hullCenter(Vector2())

private fun WilyCapsuleHullMotion.step(bobOn: Boolean, pullGoal: Vector2 = NO_PULL) {
    updateHop(STEP)
    updateBobAndPull(
        delta = STEP,
        bobOn = bobOn,
        pullGoal = pullGoal
    )
}

class WilyCapsuleHullMotionTest : DescribeSpec({

    describe("hop") {
        it("reaches the station at the hop duration, slow at both ends and fast in the middle") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            motion.startHop(
                to = Vector2(6f * T, 0f),
                duration = 0.5f
            )
            val steps = ArrayList<Float>()
            var last = motion.center().x
            while (motion.hopping && steps.size < 40) {
                motion.step(bobOn = false)
                val x = motion.center().x
                steps.add(x - last)
                last = x
            }
            steps.size shouldBeInRange 30..31
            motion.center().x shouldBe (6f * T plusOrMinus 0.01f)
            val fastest = steps.max()
            steps.first() shouldBeLessThan fastest / 3f
            steps.last() shouldBeLessThan fastest / 3f
            steps[steps.size / 2] shouldBe (fastest plusOrMinus fastest * 0.1f)
        }

        it("does not bob while it hops, even with the bob on") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            motion.startHop(
                to = Vector2(4f * T, 0f),
                duration = 0.5f
            )
            repeat(29) {
                motion.step(bobOn = true)
                motion.center().y shouldBe 0f
            }
        }

        it("leans a short way toward the station first, then hops there; the lean counts as hopping") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            motion.startHop(
                to = Vector2(-6f * T, 0f),
                duration = 0.5f,
                leanDuration = 0.2f,
                leanDistance = 0.5f * T
            )
            val leanTicks = Math.round(0.2f / STEP)
            var furthest = 0f
            repeat(leanTicks) {
                motion.step(bobOn = true)
                withClue("lean tick $it") {
                    motion.hopping shouldBe true
                    motion.center().x shouldBeLessThanOrEqual 0f
                    motion.center().x shouldBeGreaterThan -0.5f * T - 0.01f
                    motion.center().y shouldBe 0f
                }
                furthest = minOf(furthest, motion.center().x)
            }
            furthest shouldBe (-0.5f * T plusOrMinus 0.01f)
            var ticks = 0
            while (motion.hopping && ticks < 60) {
                motion.step(bobOn = false)
                ticks++
            }
            ticks shouldBeInRange 29..31
            motion.center().x shouldBe (-6f * T plusOrMinus 0.01f)
        }

        it("does not lean when the station is where the hull is, but still waits the lean time") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(T, T))
            motion.startHop(
                to = Vector2(T, T),
                duration = 0.5f,
                leanDuration = 0.2f,
                leanDistance = 0.5f * T
            )
            repeat(Math.round(0.2f / STEP) + 2) {
                motion.step(bobOn = false)
                motion.center() shouldBe Vector2(T, T)
                motion.hopping shouldBe true
            }
        }

        it("holds still while its hop is not updated") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            motion.startHop(
                to = Vector2(4f * T, 0f),
                duration = 0.5f
            )
            repeat(10) { motion.step(bobOn = false) }
            val held = motion.center()
            repeat(60) {
                motion.updateBobAndPull(
                    delta = STEP,
                    bobOn = false,
                    pullGoal = NO_PULL
                )
            }
            motion.center() shouldBe held
            motion.hopping shouldBe true
        }
    }

    describe("bob") {
        it("is small, eases in with no pop, and reaches its amplitude once settled") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            var last = 0f
            var highest = 0f
            repeat(240) {
                motion.step(bobOn = true)
                val y = motion.center().y
                abs(y) shouldBeLessThanOrEqual WilyCapsuleHullMotion.BOB_AMPLITUDE + 0.001f
                abs(y - last) shouldBeLessThan WilyCapsuleHullMotion.BOB_AMPLITUDE / 4f
                highest = maxOf(highest, abs(y))
                last = y
            }
            highest shouldBeGreaterThan WilyCapsuleHullMotion.BOB_AMPLITUDE * 0.9f
        }

        it("eases out to 0 when turned off") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 0f))
            repeat(80) { motion.step(bobOn = true) }
            repeat((WilyCapsuleHullMotion.BOB_EASE_DUR / STEP).toInt() + 2) { motion.step(bobOn = false) }
            motion.center().y shouldBe 0f
        }
    }

    describe("pull") {
        it("moves the hull toward the pull goal no faster than the pull speed, and back when released") {
            val motion = WilyCapsuleHullMotion()
            motion.reset(Vector2(0f, 10f * T))
            val goal = Vector2(T, -2f * T)
            var last = motion.center()
            repeat(30) {
                motion.step(
                    bobOn = false,
                    pullGoal = goal
                )
                val now = motion.center()
                withClue("step $it") {
                    now.dst(last) shouldBeLessThanOrEqual WilyCapsuleHullMotion.PULL_SPEED * STEP + 0.01f
                }
                last = now
            }
            motion.center() shouldBe Vector2(T, 8f * T)
            repeat(60) { motion.step(bobOn = false) }
            motion.center() shouldBe Vector2(0f, 10f * T)
        }
    }
})
