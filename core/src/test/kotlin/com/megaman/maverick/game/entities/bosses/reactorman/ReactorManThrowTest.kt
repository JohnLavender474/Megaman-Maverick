package com.megaman.maverick.game.entities.bosses.reactorman

import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.runs
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.ticksOf
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val SPEED = ReactorManTuning.PROJ_SPEED * T
private const val GRAVITY_OF_ONE_STEP = 0.5f * T

class ReactorManThrowTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach {
        rig = ReactorManRig()
        rig.startFight()
    }

    afterEach { rig.dispose() }

    describe("the ground throw") {
        it("shows stand_down, then charge, wind_up and throw, and holds one ball until STAND_THROW_TIME") {
            val frames = rig.record(5f) { it.size > 0 && it.peek().key == "jump_charge" }
            val runs = runs(frames)
            withClue("runs=$runs") {
                runs.map { it.first } shouldBe listOf("stand_down", "charge", "wind_up", "throw", "jump_charge")
                runs[1].second.toFloat() shouldBe (ticksOf(ReactorManTuning.CHARGE_DUR) plusOrMinus 1f)
                runs[2].second.toFloat() shouldBe (ticksOf(ReactorManTuning.WIND_UP_DUR) plusOrMinus 1f)
                runs[3].second.toFloat() shouldBe (ticksOf(ReactorManTuning.THROW_DUR) plusOrMinus 1f)
            }

            val chargeStart = frames.indexOfFirst { it.key == "charge" }
            withClue("no ball during the delay") {
                (0 until chargeStart).forEach { frames[it].balls shouldBe 0 }
            }
            withClue("the ball spawns when the charge starts") {
                frames[chargeStart].balls shouldBe 1
            }
            withClue("exactly one ball until the jump") {
                (chargeStart until frames.size - 1).forEach { frames[it].balls shouldBe 1 }
            }

            val firstMoving = frames.indexOfFirst { it.ballSpeeds.isNotEmpty() && it.ballSpeeds[0] > 0f }
            withClue("the ball gets its velocity at STAND_THROW_TIME, in the first throw frame") {
                frames[firstMoving].key shouldBe "throw"
                frames[firstMoving - 1].key shouldBe "wind_up"
                (firstMoving - chargeStart).toFloat() shouldBe
                    (ticksOf(ReactorManTuning.STAND_THROW_TIME) plusOrMinus 1f)
                (chargeStart until firstMoving).forEach { (frames[it].ballSpeeds.firstOrNull() ?: 0f) shouldBe 0f }
                frames[firstMoving].ballSpeeds[0] shouldBe (SPEED plusOrMinus GRAVITY_OF_ONE_STEP)
            }
        }
    }

    describe("the single jump throw") {
        it("spawns a ball at the jump start, shows jump_charge while rising and jump_throw_short at the apex") {
            val frames = rig.record(8f) { recorded ->
                val keys = runs(recorded).map { it.first }
                val throwIndex = keys.indexOf("jump_throw_short")
                throwIndex >= 0 && keys.last() == "stand_down" && keys.size > throwIndex + 1
            }
            val start = frames.indexOfFirst { it.key == "jump_charge" }
            val jump = (start until frames.size).map { frames[it] }
            val runs = runs(frames).dropWhile { it.first != "jump_charge" }
            withClue("runs=$runs") {
                runs.map { it.first } shouldBe listOf("jump_charge", "jump_throw_short", "jump", "stand_down")
                runs[1].second.toFloat() shouldBe (ticksOf(ReactorManTuning.JUMP_THROW_DUR) plusOrMinus 1f)
            }

            withClue("the jump ball spawns at the jump start and waits") {
                frames[start - 1].balls shouldBe 1
                jump.forEach { it.balls shouldBe 2 }
                jump.first().ballSpeeds[1] shouldBe 0f
            }

            val rising = jump.takeWhile { it.key == "jump_charge" }
            withClue("rising while jump_charge") {
                rising.forEach { it.bossVelocityY shouldBeGreaterThanOrEqual 0f }
            }

            val apex = jump.drop(rising.size).takeWhile { it.key == "jump_throw_short" }
            withClue("the apex") {
                apex.first().bossVelocityY shouldBeLessThan 0f
                apex.drop(1).forEach { it.bossVelocityY shouldBe 0f }
            }

            val firstMoving = apex.indexOfFirst { it.ballSpeeds[1] > 0f }
            withClue("the jump ball is thrown at JUMP_THROW_TIME") {
                firstMoving.toFloat() shouldBe (ticksOf(ReactorManTuning.JUMP_THROW_TIME) plusOrMinus 1f)
                apex.take(firstMoving).forEach { it.ballSpeeds[1] shouldBe 0f }
                apex[firstMoving].ballSpeeds[1] shouldBe (SPEED plusOrMinus GRAVITY_OF_ONE_STEP)
            }
        }
    }
})
