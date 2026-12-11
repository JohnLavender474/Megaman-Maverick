package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.ConveyorBelt
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.pushKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val DELTA = 0.01f

class PushSourcesTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 400f) }

    afterEach { rig.dispose() }

    fun IBodyEntity.pushFixture(): IFixture = body.fixtures.get(FixtureType.FORCE).first()

    fun IFixture.pushOn(receiver: IFixture): VelocityAlteration =
        receiver(Receivers.VELOCITY_ALTERATION)!!.invoke(receiver, DELTA, ProcessState.CONTINUE)

    fun playerFixture(): IFixture = rig.playerBody.fixtures.get(FixtureType.BODY).first()

    fun VelocityAlteration.shouldTranslate(tilesPerSecondX: Float, tilesPerSecondY: Float) {
        actionX shouldBe VelocityAlterationType.TRANSLATE
        actionY shouldBe VelocityAlterationType.TRANSLATE
        forceX / DELTA / MET_PPM shouldBe (tilesPerSecondX plusOrMinus 0.001f)
        forceY / DELTA / MET_PPM shouldBe (tilesPerSecondY plusOrMinus 0.001f)
    }

    fun enemyProps(x: Float) = props(
        ConstKeys.BOUNDS pairTo GameRectangle(x * MET_PPM, MET_PPM, 2f * MET_PPM, 2f * MET_PPM),
        ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
        ConstKeys.CULL_EVENTS pairTo false
    )

    describe("the Matasaburo blow") {

        it("pushes a player 3 tiles per second away from it as a FAN translate, and nothing else") {
            val matasaburo = MegaEntityFactory.fetch(Matasaburo::class)!!
            matasaburo.spawn(enemyProps(0f)) shouldBe true
            val met = rig.met(5f, 1f)
            rig.engine.update(0f)

            matasaburo.pushFixture().pushKind shouldBe PushKind.FAN
            matasaburo.pushFixture().pushOn(playerFixture()).shouldTranslate(-3f, 0f)
            matasaburo.pushFixture().pushOn(met.body.fixtures.get(FixtureType.BODY).first()).shouldTranslate(0f, 0f)
        }
    }

    describe("the Coldier blow") {

        it("pushes a player 3 tiles per second in the big blow as a FAN translate, and nothing else") {
            val coldier = MegaEntityFactory.fetch(Coldier::class)!!
            coldier.spawn(enemyProps(0f)) shouldBe true
            val met = rig.met(5f, 1f)
            rig.engine.update(0f)

            coldier.pushFixture().pushKind shouldBe PushKind.FAN
            coldier.pushFixture().pushOn(playerFixture()).shouldTranslate(-3f, 0f)
            coldier.pushFixture().pushOn(met.body.fixtures.get(FixtureType.BODY).first()).shouldTranslate(0f, 0f)
        }

        it("pushes a player who moves fast with the blow") {
            val coldier = MegaEntityFactory.fetch(Coldier::class)!!
            coldier.spawn(enemyProps(0f)) shouldBe true
            rig.engine.update(0f)
            rig.playerBody.physics.velocity.x = -20f * MET_PPM

            coldier.pushFixture().pushOn(playerFixture()).shouldTranslate(-3f, 0f)
        }
    }

    describe("the conveyor belt") {

        fun belt(left: Boolean): ConveyorBelt {
            val belt = ConveyorBelt(rig.services)
            belt.spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 4f * MET_PPM, MET_PPM),
                    ConstKeys.LEFT pairTo left
                )
            ) shouldBe true
            rig.engine.update(0f)
            return belt
        }

        it("moves a body at the belt speed along the belt, as a CONVEYOR translate") {
            val belt = belt(left = false)

            belt.pushFixture().pushKind shouldBe PushKind.CONVEYOR
            belt.direction = Direction.UP
            belt.pushFixture().pushOn(playerFixture()).shouldTranslate(2.3f, 0f)
        }

        it("follows the belt direction for the axis and the sign") {
            val right = belt(left = false)
            right.direction = Direction.DOWN
            right.pushFixture().pushOn(playerFixture()).shouldTranslate(-2.3f, 0f)
            right.direction = Direction.LEFT
            right.pushFixture().pushOn(playerFixture()).shouldTranslate(0f, 2.3f)
            right.direction = Direction.RIGHT
            right.pushFixture().pushOn(playerFixture()).shouldTranslate(0f, -2.3f)

            val left = belt(left = true)
            left.direction = Direction.UP
            left.pushFixture().pushOn(playerFixture()).shouldTranslate(-2.3f, 0f)
            left.direction = Direction.LEFT
            left.pushFixture().pushOn(playerFixture()).shouldTranslate(0f, -2.3f)
        }
    }
})
