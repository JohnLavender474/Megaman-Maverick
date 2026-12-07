package com.megaman.maverick.game.screens.levels

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.common.enums.Direction
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class GravityTurnFlashTest : DescribeSpec({

    val region = TextureRegion(mockk<Texture>(relaxed = true), 0, 0, 1, 1)

    fun startedFlash(): Pair<CameraRotation, GravityTurnFlash> {
        val rotation = CameraRotation()
        rotation.start(
            Direction.LEFT,
            time = ConstVals.GAME_CAM_ROTATE_TIME,
            holdBefore = ConstVals.GRAVITY_TURN_HOLD_BEFORE,
            holdAfter = ConstVals.GRAVITY_TURN_FADE_OUT
        )
        return rotation to GravityTurnFlash(rotation, region)
    }

    describe("the white alpha") {
        it("is 0 with no turn") {
            GravityTurnFlash(CameraRotation(), region).alpha shouldBe 0f
        }

        it("is 0 for the whole delay") {
            val (rotation, flash) = startedFlash()
            flash.alpha shouldBe 0f
            rotation.step(ConstVals.GRAVITY_TURN_DELAY - 0.01f)
            flash.alpha shouldBe 0f
        }

        it("rises in steps over the fade in") {
            val (rotation, flash) = startedFlash()
            rotation.step(ConstVals.GRAVITY_TURN_DELAY + ConstVals.GRAVITY_TURN_FADE_IN * 0.55f)
            flash.alpha shouldBe (0.5f plusOrMinus 0.0001f)
            rotation.step(ConstVals.GRAVITY_TURN_FADE_IN * 0.4f)
            flash.alpha shouldBe (0.9f plusOrMinus 0.0001f)
        }

        it("is 1 for the whole turn") {
            val (rotation, flash) = startedFlash()
            rotation.step(ConstVals.GRAVITY_TURN_HOLD_BEFORE + 0.01f)
            flash.alpha shouldBe 1f
            rotation.step(ConstVals.GAME_CAM_ROTATE_TIME - 0.02f)
            rotation.part shouldBe CameraRotation.Part.TURN
            flash.alpha shouldBe 1f
        }

        it("falls in steps over the fade out and is 0 after it") {
            val (rotation, flash) = startedFlash()
            rotation.step(ConstVals.GRAVITY_TURN_HOLD_BEFORE + ConstVals.GAME_CAM_ROTATE_TIME + 0.01f)
            rotation.part shouldBe CameraRotation.Part.HOLD_AFTER
            flash.alpha shouldBe 1f
            rotation.step(ConstVals.GRAVITY_TURN_FADE_OUT * 0.55f)
            flash.alpha shouldBe (0.5f plusOrMinus 0.0001f)
            rotation.step(ConstVals.GRAVITY_TURN_FADE_OUT)
            flash.alpha shouldBe 0f
        }
    }
})
