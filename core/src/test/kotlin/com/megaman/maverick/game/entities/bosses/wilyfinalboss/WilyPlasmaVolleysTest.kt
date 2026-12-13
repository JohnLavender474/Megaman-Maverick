package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.utils.OwnedArray
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()
private const val SPEED = 10f * PPM
private val SPREAD_1_X = listOf(-0.75f, -0.5f, 0f, 0.5f, 0.75f)
private val SPREAD_2_X = listOf(-1f, -0.75f, -0.5f, 0.5f, 0.75f, 1f)
private val MOUTH = Vector2(8f * PPM, 10f * PPM)

private fun OwnedArray<Vector2>.shouldBeSpread(xs: List<Float>) {
    size shouldBe xs.size
    for (i in xs.indices) {
        this[i].x shouldBe (xs[i] * SPEED plusOrMinus 0.01f)
        this[i].y shouldBe (-SPEED plusOrMinus 0.01f)
    }
}

private fun OwnedArray<Vector2>.shouldBeAimedAt(player: Vector2) {
    size shouldBe 3
    val offsets = listOf(-15f, 0f, 15f)
    for (i in offsets.indices) {
        val expected = Vector2(player).sub(MOUTH).nor().scl(SPEED).rotateDeg(offsets[i])
        this[i].x shouldBe (expected.x plusOrMinus 0.01f)
        this[i].y shouldBe (expected.y plusOrMinus 0.01f)
    }
}

class WilyPlasmaVolleysTest : DescribeSpec({

    val normal = WilyFinalBoss.Phase1ConstVals.PELLET_VOLLEYS
    val hard = WilyFinalBoss.Phase1ConstVals.PELLET_VOLLEYS_HARD
    val player = Vector2(3f * PPM, 2f * PPM)

    fun volleys() = WilyPlasmaVolleys(WilyFinalBoss.Phase1ConstVals.PELLET_SPEED)

    describe("NORMAL") {
        it("waits 0.75 s between volleys") {
            normal.delay shouldBe 0.75f
        }

        it("alternates the 5-pellet and the 6-pellet spread at 10 tiles/s down") {
            val volleys = volleys()
            repeat(2) {
                volleys.next(normal, MOUTH, player).shouldBeSpread(SPREAD_1_X)
                volleys.next(normal, MOUTH, player).shouldBeSpread(SPREAD_2_X)
            }
        }
    }

    describe("HARD") {
        it("waits 0.5 s between volleys") {
            hard.delay shouldBe 0.5f
        }

        it("cycles the two spreads and a volley aimed at the player") {
            val volleys = volleys()
            repeat(2) {
                volleys.next(hard, MOUTH, player).shouldBeSpread(SPREAD_1_X)
                volleys.next(hard, MOUTH, player).shouldBeSpread(SPREAD_2_X)
                volleys.next(hard, MOUTH, player).shouldBeAimedAt(player)
            }
        }

        it("aims the middle pellet at the player's center where the player is at that volley") {
            val volleys = volleys()
            volleys.next(hard, MOUTH, player)
            volleys.next(hard, MOUTH, player)
            val moved = Vector2(13f * PPM, 1f * PPM)

            val aimed = volleys.next(hard, MOUTH, moved)

            aimed.shouldBeAimedAt(moved)
            aimed[1].len() shouldBe (SPEED plusOrMinus 0.01f)
            val toPlayer = Vector2(moved).sub(MOUTH)
            (aimed[1].x * toPlayer.y - aimed[1].y * toPlayer.x) shouldBe (0f plusOrMinus 0.5f)
        }
    }

    describe("reset") {
        it("starts again at the first spread") {
            val volleys = volleys()
            volleys.next(hard, MOUTH, player)
            volleys.next(hard, MOUTH, player)

            volleys.reset()

            volleys.next(hard, MOUTH, player).shouldBeSpread(SPREAD_1_X)
        }
    }
})
