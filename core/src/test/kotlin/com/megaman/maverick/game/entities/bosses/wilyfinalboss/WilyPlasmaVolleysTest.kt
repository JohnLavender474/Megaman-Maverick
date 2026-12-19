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

class WilyPlasmaVolleysTest : DescribeSpec({

    val normal = WilyFinalBoss.Phase1ConstVals.PELLET_VOLLEYS
    val hard = WilyFinalBoss.Phase1ConstVals.PELLET_VOLLEYS_HARD
    val player = Vector2(3f * PPM, 2f * PPM)

    fun volleys() = WilyPlasmaVolleys(WilyFinalBoss.Phase1ConstVals.PELLET_SPEED)

    describe("NORMAL") {
        it("waits 0.75 s between volleys") {
            normal.delay shouldBe 0.75f
        }

        it("cycles the 5-pellet spread, the 6-pellet spread and a rest at 10 tiles/s down") {
            val volleys = volleys()
            repeat(2) {
                volleys.takeRest(normal) shouldBe false
                volleys.next(normal, MOUTH, player).shouldBeSpread(SPREAD_1_X)
                volleys.takeRest(normal) shouldBe false
                volleys.next(normal, MOUTH, player).shouldBeSpread(SPREAD_2_X)
                volleys.takeRest(normal) shouldBe true
            }
        }
    }

    describe("HARD") {
        it("waits 0.5 s between volleys") {
            hard.delay shouldBe 0.5f
        }

        it("cycles the two spreads and a rest") {
            val volleys = volleys()
            repeat(2) {
                volleys.next(hard, MOUTH, player).shouldBeSpread(SPREAD_1_X)
                volleys.next(hard, MOUTH, player).shouldBeSpread(SPREAD_2_X)
                volleys.takeRest(hard) shouldBe true
            }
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
