package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.controller.buttons.ButtonStatus
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.handlers.MegamanWeaponsHandler
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.players.PlayerCharacter
import com.megaman.maverick.game.players.upSign
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll

private const val TOLERANCE = 0.001f

class MegamanNeedleSpinBounceTest : DescribeSpec({

    lateinit var rig: MegamanSpawnedRig

    fun upSpeed(): Float {
        val velocity = rig.body.physics.velocity
        val direction = rig.megaman.direction
        return direction.upSign() * if (direction.isVertical()) velocity.y else velocity.x
    }

    fun startJump(direction: Direction) {
        rig.body.direction = direction
        rig.megaman.jumpVel = MegamanValues.JUMP_VEL * direction.upSign()
        rig.step(MegaControllerButton.A to ButtonStatus.JUST_PRESSED)
        rig.ground(false)
        rig.active(BehaviorType.JUMPING) shouldBe true
    }

    beforeEach {
        rig = MegamanSpawnedRig()
        MegaEntityFactory.init(rig.services)
        rig.services.gameState.addWeapon(PlayerCharacter.MEGAMAN, MegamanWeapons.NEEDLE_SPIN)
        rig.megaman.weaponsHandler = MegamanWeaponsHandler(rig.megaman).also { it.reset() }
        rig.megaman.currentWeapon = MegamanWeapons.NEEDLE_SPIN
    }

    afterEach {
        MegaEntityFactory.reset()
        unmockkAll()
    }

    Direction.entries.forEach { direction ->
        describe("a rising jump with the body direction $direction") {
            it("bounces at the full spin speed when Needle Spin fires with JUMP held") {
                startJump(direction)

                rig.megaman.shoot() shouldBe true
                rig.step(MegaControllerButton.A to ButtonStatus.PRESSED)

                rig.active(BehaviorType.JUMPING) shouldBe false
                upSpeed() shouldBe (MegamanValues.NEEDLE_SPIN_MEGAMAN_IMPULSE_Y * ConstVals.PPM plusOrMinus TOLERANCE)
            }

            it("still loses its up speed when JUMP is released with no spin") {
                startJump(direction)

                rig.step()

                rig.active(BehaviorType.JUMPING) shouldBe false
                upSpeed() shouldBe (0f plusOrMinus TOLERANCE)
            }
        }
    }
})
