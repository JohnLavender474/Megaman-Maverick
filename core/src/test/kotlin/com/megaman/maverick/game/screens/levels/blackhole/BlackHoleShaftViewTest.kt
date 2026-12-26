package com.megaman.maverick.game.screens.levels.blackhole

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.BLACK_IN_TIME
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.BLACK_OUT_TIME
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.ENTER_TIME
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.EXIT_TIME
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.TUMBLE_STEP
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.isBlack
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.playerDegrees
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView.Companion.playerHeight
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class BlackHoleShaftViewTest : DescribeSpec({

    val end = BlackHoleFall.FALL_TIME

    describe("the shaft") {
        it("is black only at its start and its end") {
            isBlack(0f) shouldBe true
            isBlack(BLACK_IN_TIME + 0.01f) shouldBe false
            isBlack(end - BLACK_OUT_TIME - 0.01f) shouldBe false
            isBlack(end - BLACK_OUT_TIME + 0.01f) shouldBe true
        }
    }

    describe("the falling player") {
        it("comes in over the top and is out under the bottom before the black") {
            (playerHeight(0f) > ConstVals.VIEW_HEIGHT + 1f) shouldBe true
            (playerHeight(end - BLACK_OUT_TIME) < -1f) shouldBe true
        }

        it("stays near the middle between the way in and the way out") {
            var time = ENTER_TIME
            while (time < end - BLACK_OUT_TIME - EXIT_TIME) {
                (playerHeight(time) in 6.9f..8.1f) shouldBe true
                time += 0.05f
            }
        }

        it("makes no jump in height") {
            var last = playerHeight(0f)
            var time = 0f
            while (time < end) {
                time += 0.01f
                val height = playerHeight(time)
                (kotlin.math.abs(height - last) < 0.5f) shouldBe true
                last = height
            }
        }

        it("turns by a quarter each step and repeats after four") {
            (0..4).map { playerDegrees((it + 0.5f) * TUMBLE_STEP) } shouldBe listOf(-0f, -90f, -180f, -270f, -0f)
        }
    }
})
