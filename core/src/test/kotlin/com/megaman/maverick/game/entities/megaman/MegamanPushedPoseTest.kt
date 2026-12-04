package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.handlers.MegamanWeaponsHandler
import com.megaman.maverick.game.entities.megaman.sprites.getAnimationKey
import com.megaman.maverick.game.entities.state.running
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()
private const val WIND_FROM_THE_RIGHT = -5.5f * PPM

class MegamanPushedPoseTest : DescribeSpec({

    lateinit var rig: MegamanMovesRig
    lateinit var push: PushComponent

    beforeEach {
        rig = MegamanMovesRig()
        rig.overGround = true
        rig.body.setSize(PPM, 1.5f * PPM)
        rig.body.setPosition(10f * PPM, PPM)
        rig.body.setBodySense(BodySense.FEET_ON_GROUND, true)
        push = PushComponent(rig.body, objectMapOf(PushKind.STORM pairTo 1f))
        rig.megaman.addComponent(push)
    }

    afterEach { unmockkAll() }

    describe("the animation key while a push moves Megaman on the ground") {

        it("is slip when the storm pushes and he faces downwind") {
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "slip"
        }

        it("is slip when a fan pushes and he faces downwind") {
            push.record(PushKind.FAN, -PPM)
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "slip"
        }

        it("stays stand when he faces upwind") {
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            rig.megaman.facing = Facing.RIGHT

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays run when he runs") {
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            rig.megaman.facing = Facing.LEFT
            rig.megaman.running = true

            rig.megaman.getAnimationKey(null) shouldBe "run"
        }

        it("stays stand on a conveyor belt") {
            push.record(PushKind.CONVEYOR, -PPM)
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays stand when a block stops the push") {
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            rig.megaman.facing = Facing.LEFT
            rig.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_LEFT, true)

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays jump in the air") {
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            rig.megaman.facing = Facing.LEFT
            rig.overGround = false
            rig.body.setBodySense(BodySense.FEET_ON_GROUND, false)

            rig.megaman.getAnimationKey(null) shouldBe "jump"
        }

        it("is stand with no push") {
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }
    }

    describe("the shot in the slip pose") {

        it("leaves the arm of the slip pose, as on ice") {
            val weapons = MegamanWeaponsHandler(rig.megaman)
            rig.megaman.facing = Facing.LEFT
            val standX = weapons.getSpawnPosition().x

            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)
            val slipX = weapons.getSpawnPosition().x

            (standX - rig.body.getCenter().x) / PPM shouldBe (-1f plusOrMinus 0.001f)
            (slipX - rig.body.getCenter().x) / PPM shouldBe (-0.75f plusOrMinus 0.001f)
        }

        it("leaves the arm of the run pose while he runs with the push") {
            val weapons = MegamanWeaponsHandler(rig.megaman)
            rig.megaman.facing = Facing.LEFT
            rig.megaman.running = true
            push.record(PushKind.STORM, WIND_FROM_THE_RIGHT)

            (weapons.getSpawnPosition().x - rig.body.getCenter().x) / PPM shouldBe (-1.75f plusOrMinus 0.001f)
        }
    }
})
