package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyPlasmaPellet
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()
private const val SPEED = WilyPlasmaPellet.SPEED * PPM
private val MOUTH = Vector2(8f * PPM, 10f * PPM)

class WilyPlasmaVolleysTest : DescribeSpec({

    val volleys = WilyPlasmaVolleys(WilyPlasmaPellet.SPEED)

    describe("a spread") {
        it("sends one pellet along each direction, all at the same fall speed, wherever the target is") {
            val spread = Phase1ConstVals.PELLET_SPREAD_2
            listOf(Vector2(3f * PPM, 2f * PPM), MOUTH).forEach { target ->
                val trajectories = volleys.trajectories(
                    pattern = spread,
                    mouth = MOUTH,
                    target = target
                )
                trajectories.size shouldBe spread.directions.size
                for (i in 0 until trajectories.size) {
                    trajectories[i].x shouldBe (spread.directions[i].x * SPEED plusOrMinus 0.01f)
                    trajectories[i].y shouldBe (-SPEED plusOrMinus 0.01f)
                }
            }
        }
    }

    describe("a volley aimed at the player") {
        it("centers its fan on the target, at the pellet speed") {
            val aimed = Phase1ConstVals.PELLET_AIMED_AT_PLAYER
            val target = Vector2(3f * PPM, 2f * PPM)
            val aimDegrees = Vector2(target).sub(MOUTH).angleDeg()
            val trajectories = volleys.trajectories(
                pattern = aimed,
                mouth = MOUTH,
                target = target
            )
            trajectories.size shouldBe aimed.angleOffsetsDeg.size
            for (i in 0 until trajectories.size) {
                trajectories[i].len() shouldBe (SPEED plusOrMinus 0.01f)
                trajectories[i].angleDeg() shouldBe (aimDegrees + aimed.angleOffsetsDeg[i] plusOrMinus 0.01f)
            }
        }

        it("goes straight down at a target in the mouth") {
            val trajectories = volleys.trajectories(
                pattern = Phase1ConstVals.PELLET_AIMED_AT_PLAYER,
                mouth = MOUTH,
                target = MOUTH
            )
            trajectories[1].x shouldBe (0f plusOrMinus 0.01f)
            trajectories[1].y shouldBe (-SPEED plusOrMinus 0.01f)
        }
    }

    describe("the volleys of a lazor attack") {
        mapOf(
            "normal" to Phase1ConstVals.LAZOR_VOLLEYS,
            "hard" to Phase1ConstVals.LAZOR_VOLLEYS_HARD
        ).forEach { (mode, attack) ->
            it("leave time for the jaw to close between two shots at the fastest sway, in $mode mode") {
                val degreesPerSecond = Phase1ConstVals.LAZOR_ANGULAR_SPEEDS.max() * MathUtils.radiansToDegrees
                for (i in 1 until attack.size) withClue("volley ${i + 1}") {
                    val gap = (attack[i].swayDegrees - attack[i - 1].swayDegrees) / degreesPerSecond
                    gap shouldBeGreaterThanOrEqual WilyVolleyWarmUp.SHIP_JAW_DUR
                }
            }

            it("shut the lane beside the ship at the end of each turn after the first, in $mode mode") {
                listOf(270f, 450f).forEach { turn ->
                    withClue("the turn at $turn degrees") {
                        val ofTurn = attack.filter { it.swayDegrees > turn - 90f && it.swayDegrees < turn + 90f }
                        ofTurn.last().pattern shouldBe Phase1ConstVals.PELLET_SPREAD_GAP_SWAP
                    }
                }
            }
        }
    }
})
