package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.controller.buttons.ButtonStatus
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.sprites.getAnimationKey
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()
private const val THROW_X = 12f * PPM
private const val THROW_Y = 10f * PPM
private const val STEPS_PAST_SLIDE_COOLDOWN = 20

class MegamanBehaviorsLockTest : DescribeSpec({

    lateinit var rig: MegamanSpawnedRig

    fun startSlide() {
        repeat(STEPS_PAST_SLIDE_COOLDOWN) { rig.step() }
        rig.step(
            MegaControllerButton.DOWN to ButtonStatus.PRESSED,
            MegaControllerButton.A to ButtonStatus.JUST_PRESSED
        )
    }

    fun startJump() {
        rig.step(MegaControllerButton.A to ButtonStatus.JUST_PRESSED)
        rig.ground(false)
    }

    fun startAirDash() {
        rig.ground(false)
        rig.step()
        rig.step(MegaControllerButton.A to ButtonStatus.JUST_PRESSED)
    }

    fun startClimb() {
        val ladderBody = Body(BodyType.ABSTRACT).also {
            it.set(
                x = -0.5f * PPM,
                y = -3f * PPM,
                width = 2f * PPM,
                height = 8f * PPM
            )
        }
        val ladder = mockk<IBodyEntity>(relaxed = true)
        every { ladder.body } returns ladderBody
        rig.body.putProperty(
            key = ConstKeys.LADDER,
            p = ladder
        )
        rig.body.setBodySense(
            bodySense = BodySense.HEAD_TOUCHING_LADDER,
            value = true
        )
        rig.body.setBodySense(
            bodySense = BodySense.FEET_TOUCHING_LADDER,
            value = true
        )
        rig.ground(false)
        rig.step(MegaControllerButton.UP to ButtonStatus.PRESSED)
    }

    fun lock(reason: MegaLockReason) {
        rig.megaman.lock(
            group = MegaLockGroup.MOVEMENT,
            reason = reason
        )
        rig.megaman.lock(
            group = MegaLockGroup.BEHAVIORS,
            reason = reason
        )
    }

    fun unlock(reason: MegaLockReason) {
        rig.megaman.unlock(
            group = MegaLockGroup.MOVEMENT,
            reason = reason
        )
        rig.megaman.unlock(
            group = MegaLockGroup.BEHAVIORS,
            reason = reason
        )
    }

    beforeEach {
        rig = MegamanSpawnedRig()
        rig.megaman.shooting = false
    }

    afterEach {
        unmockkAll()
        clearAllMocks(answers = false)
    }

    describe("a behaviors lock during a ground slide") {

        it("gives back the standing body, the vertical speed and the normal pose") {
            rig.body.preProcess()
            val standingHeight = rig.body.getHeight()
            startSlide()
            rig.active(BehaviorType.GROUND_SLIDING) shouldBe true
            rig.body.preProcess()
            rig.body.getHeight() shouldBeLessThan standingHeight

            lock(MegaLockReason.BOSS_GRAB)
            rig.ground(false)
            rig.press()
            rig.body.physics.velocity.y = THROW_Y
            rig.body.preProcess()

            rig.active(BehaviorType.GROUND_SLIDING) shouldBe false
            rig.body.getHeight() shouldBe standingHeight
            rig.body.physics.velocity.y shouldBe THROW_Y
            rig.megaman.getAnimationKey(null) shouldBe "jump"
        }
    }

    describe("a throw at the end of a boss grab") {

        val starts = listOf(
            BehaviorType.GROUND_SLIDING to ::startSlide,
            BehaviorType.JUMPING to ::startJump,
            BehaviorType.AIR_DASHING to ::startAirDash
        )

        for ((move, start) in starts) {
            it("keeps its speed when the grab started during $move") {
                start()
                rig.active(move) shouldBe true
                lock(MegaLockReason.BOSS_GRAB)
                rig.step()

                unlock(MegaLockReason.BOSS_GRAB)
                rig.body.physics.velocity.set(THROW_X, THROW_Y)
                rig.step()

                rig.active(move) shouldBe false
                rig.body.physics.velocity.x shouldBe THROW_X
                rig.body.physics.velocity.y shouldBe THROW_Y
            }
        }
    }

    describe("a behaviors lock on a ladder") {

        it("lets go of the ladder, and Megaman climbs again only with a new grab input") {
            startClimb()
            rig.active(BehaviorType.CLIMBING) shouldBe true

            lock(MegaLockReason.VIEW_EDGE)
            rig.active(BehaviorType.CLIMBING) shouldBe false
            unlock(MegaLockReason.VIEW_EDGE)

            rig.step()
            rig.active(BehaviorType.CLIMBING) shouldBe false

            rig.step(MegaControllerButton.UP to ButtonStatus.PRESSED)
            rig.active(BehaviorType.CLIMBING) shouldBe true
        }
    }
})
