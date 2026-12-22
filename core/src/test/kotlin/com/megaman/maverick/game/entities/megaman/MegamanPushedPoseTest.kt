package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.handlers.MegamanWeaponsHandler
import com.megaman.maverick.game.entities.megaman.sprites.getAnimationKey
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.entities.state.running
import com.megaman.maverick.game.players.windups
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll
import java.io.File

private const val PPM = ConstVals.PPM.toFloat()
private const val WIND_FROM_THE_RIGHT = -5.5f * PPM
private const val ASSETS = "../assets"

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
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "slip"
        }

        it("is slip when a fan pushes and he faces downwind") {
            push.record(
                kind = PushKind.FAN,
                sourceVelocityX = -PPM,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "slip"
        }

        it("is brace when the storm pushes and he faces upwind") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT

            rig.megaman.getAnimationKey(null) shouldBe "brace"
        }

        it("is brace when a fan pushes and he faces upwind") {
            push.record(
                kind = PushKind.FAN,
                sourceVelocityX = PPM,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "brace"
        }

        it("is brace_shoot while he shoots upwind") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT
            rig.megaman.shooting = true

            rig.megaman.getAnimationKey(null) shouldBe "brace_shoot"
        }

        it("falls back to the stand charge key while he charges upwind") {
            rig.megaman.addComponent(AudioComponent())
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT
            rig.megaman.windups.hold(rig.megaman.busterCharge, MegamanValues.TIME_TO_FULLY_CHARGED)

            rig.megaman.getAnimationKey(null) shouldBe "stand_charge_full"
        }

        it("falls back to the stand axe key while he holds the axe upwind") {
            rig.megaman.currentWeapon = MegamanWeapons.AXE_SWINGER
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT
            rig.megaman.windups.hold(rig.megaman.axeWindup, 0.01f)

            rig.megaman.getAnimationKey(null) shouldBe "stand_axe_throw"
        }

        it("stays run when he runs upwind") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT
            rig.megaman.running = true

            rig.megaman.getAnimationKey(null) shouldBe "run"
        }

        it("stays stand when he faces against a conveyor belt") {
            push.record(
                kind = PushKind.CONVEYOR,
                sourceVelocityX = -PPM,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays stand upwind when a block stops the push") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.RIGHT
            rig.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_LEFT, true)

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("turns the brace into run in a room transition, as the slip and the stand") {
            rig.services.levelState.roomTransition = true

            rig.megaman.getAnimationKey("brace_shoot") shouldBe "run_shoot"
        }

        it("stays run when he runs") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT
            rig.megaman.running = true

            rig.megaman.getAnimationKey(null) shouldBe "run"
        }

        it("stays stand on a conveyor belt") {
            push.record(
                kind = PushKind.CONVEYOR,
                sourceVelocityX = -PPM,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays stand when a block stops the push") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            rig.megaman.facing = Facing.LEFT
            rig.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_LEFT, true)

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }

        it("stays jump in the air") {
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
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

            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            val slipX = weapons.getSpawnPosition().x

            (standX - rig.body.getCenter().x) / PPM shouldBe (-1f plusOrMinus 0.001f)
            (slipX - rig.body.getCenter().x) / PPM shouldBe (-0.75f plusOrMinus 0.001f)
        }

        it("leaves the brace muzzle upwind: the stand x and 2 game px lower") {
            val weapons = MegamanWeaponsHandler(rig.megaman)
            rig.megaman.facing = Facing.RIGHT
            val stand = weapons.getSpawnPosition().cpy()

            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            val brace = weapons.getSpawnPosition()

            brace.x shouldBe (stand.x plusOrMinus 0.001f)
            stand.y - brace.y shouldBe (2f plusOrMinus 0.001f)
        }

        it("leaves the stand place upwind with a weapon whose shoot key has no brace frame") {
            rig.megaman.currentWeapon = MegamanWeapons.AXE_SWINGER
            val weapons = MegamanWeaponsHandler(rig.megaman)
            rig.megaman.facing = Facing.RIGHT
            val stand = weapons.getSpawnPosition().cpy()

            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )
            val brace = weapons.getSpawnPosition()

            brace.x shouldBe (stand.x plusOrMinus 0.001f)
            brace.y shouldBe (stand.y plusOrMinus 0.001f)
        }

        it("leaves the arm of the run pose while he runs with the push") {
            val weapons = MegamanWeaponsHandler(rig.megaman)
            rig.megaman.facing = Facing.LEFT
            rig.megaman.running = true
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = WIND_FROM_THE_RIGHT,
                full = false,
                active = true
            )

            (weapons.getSpawnPosition().x - rig.body.getCenter().x) / PPM shouldBe (-1.75f plusOrMinus 0.001f)
        }
    }

    describe("the brace frames in the atlases") {

        it("hold brace and spin in every Megaman atlas, and brace_shoot for each weapon with the default shoot key") {
            MEGAMAN_LOADOUT.weapons.forEach { weapon ->
                val look = MEGAMAN_LOADOUT.lookOf(weapon)
                val regions = File("$ASSETS/${look.atlas.source}").readLines().toSet()
                withClue(look.atlas.source) {
                    regions.contains("brace") shouldBe true
                    regions.contains("spin") shouldBe true
                    if (look.shootKey == null) regions.contains("brace_shoot") shouldBe true
                }
            }
        }
    }
})
