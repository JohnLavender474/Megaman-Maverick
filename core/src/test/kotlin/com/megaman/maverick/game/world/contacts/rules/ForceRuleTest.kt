package com.megaman.maverick.game.world.contacts.rules

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.setPushKind
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val DELTA = 0.01f

private class PushedEntity(
    services: MegaServices,
    val fixtureType: FixtureType,
    private val scales: ObjectMap<PushKind, Float>?,
    private val climbing: Boolean
) : MegaGameEntity(services), IBodyEntity {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM)
        addComponent(BodyComponentCreator.create(this, body, BodyFixtureDef.of(fixtureType)))
        if (scales != null) addComponent(PushComponent(body, scales))
        if (climbing) {
            val behavior = mockk<IBehavior>(relaxed = true)
            every { behavior.isActive() } returns true
            addComponent(BehaviorsComponent(BehaviorType.CLIMBING pairTo behavior))
        }
    }

    override fun getType() = EntityType.SPECIAL
}

private class PushSource(kind: PushKind?, private val alteration: () -> VelocityAlteration) {

    var calls = 0
        private set
    val fixture = Fixture(Body(BodyType.ABSTRACT), FixtureType.FORCE)

    init {
        if (kind != null) fixture.setPushKind(kind)
        fixture.setReceiver(Receivers.VELOCITY_ALTERATION) { _, _, _ ->
            calls++
            alteration()
        }
    }
}

private fun translate(x: Float, y: Float = 0f) =
    VelocityAlteration(x, y, VelocityAlterationType.TRANSLATE, VelocityAlterationType.TRANSLATE)

class ForceRuleTest : DescribeSpec({

    val bodyRule = ForceRule(receiverNeedsPushComponent = false)
    val projectileRule = ForceRule(receiverNeedsPushComponent = true)

    fun pushed(
        scales: ObjectMap<PushKind, Float>? = null,
        fixtureType: FixtureType = FixtureType.BODY,
        climbing: Boolean = false
    ): PushedEntity {
        val entity = PushedEntity(testServices(), fixtureType, scales, climbing)
        entity.init()
        entity.body.beginStep(1)
        return entity
    }

    fun PushedEntity.fixture(): IFixture = body.fixtures.get(fixtureType).first()

    describe("the receiver scale") {

        it("does not call a STORM source for a body with no push component, and moves nothing") {
            val entity = pushed()
            val source = PushSource(PushKind.STORM) { translate(2f * PPM) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)

            source.calls shouldBe 0
            entity.body.getX() shouldBe 0f
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe false
        }

        it("does not call a source whose kind the receiver scales by 0") {
            val entity = pushed(objectMapOf(PushKind.FAN pairTo 0f))
            val source = PushSource(PushKind.FAN) { translate(2f * PPM) }

            bodyRule.onBegin(entity.fixture(), source.fixture, DELTA)

            source.calls shouldBe 0
            entity.body.getX() shouldBe 0f
        }

        it("multiplies the translate by the receiver scale of the kind") {
            val entity = pushed(objectMapOf(PushKind.STORM pairTo 0.5f))
            val source = PushSource(PushKind.STORM) { translate(2f * PPM, PPM) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)

            entity.body.getX() shouldBe (PPM plusOrMinus 0.001f)
            entity.body.getY() shouldBe (0.5f * PPM plusOrMinus 0.001f)
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe true
        }

        it("pushes a body with no push component by the default scale 1 of FAN and CONVEYOR") {
            val entity = pushed()

            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.FAN) { translate(PPM) }.fixture, DELTA)
            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.CONVEYOR) { translate(PPM) }.fixture, DELTA)

            entity.body.getX() shouldBe (2f * PPM plusOrMinus 0.001f)
        }

        it("sets the force sense only for a push that is not zero, and clears it at the end") {
            val entity = pushed()
            val source = PushSource(PushKind.FAN) { translate(0f) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe false

            val moving = PushSource(PushKind.FAN) { translate(PPM) }
            bodyRule.onContinue(entity.fixture(), moving.fixture, DELTA)
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe true

            bodyRule.onEnd(entity.fixture(), moving.fixture, DELTA)
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe false
            moving.calls shouldBe 1
            entity.body.getX() shouldBe (PPM plusOrMinus 0.001f)
        }

        it("throws for a source of a kind that does not return a translate") {
            val entity = pushed()
            val source = PushSource(PushKind.FAN) { VelocityAlteration.add(PPM, 0f) }

            shouldThrow<IllegalStateException> { bodyRule.onContinue(entity.fixture(), source.fixture, DELTA) }
        }
    }

    describe("the push record") {

        it("records the push velocity of each kind in the step") {
            val entity = pushed(objectMapOf(PushKind.STORM pairTo 0.5f))
            val component = entity.getComponent(PushComponent::class)!!

            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.STORM) { translate(-0.04f * PPM) }.fixture, DELTA)
            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.STORM) { translate(-0.02f * PPM) }.fixture, DELTA)
            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.FAN) { translate(0.03f * PPM) }.fixture, DELTA)

            component.pushVelocityX(PushKind.STORM) shouldBe (-3f * PPM plusOrMinus 0.01f)
            component.pushVelocityX(PushKind.FAN) shouldBe (3f * PPM plusOrMinus 0.01f)
            component.pushVelocityX(PushKind.CONVEYOR) shouldBe 0f
        }

        it("reads 0 in a later step with no push") {
            val entity = pushed(objectMapOf(PushKind.STORM pairTo 1f))
            val component = entity.getComponent(PushComponent::class)!!
            val source = PushSource(PushKind.STORM) { translate(0.05f * PPM) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)
            component.pushVelocityX(PushKind.STORM) shouldBe (5f * PPM plusOrMinus 0.01f)

            entity.body.beginStep(2)
            component.pushVelocityX(PushKind.STORM) shouldBe 0f

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)
            component.pushVelocityX(PushKind.STORM) shouldBe (5f * PPM plusOrMinus 0.01f)
        }

        it("records nothing for a zero push") {
            val entity = pushed(objectMapOf(PushKind.STORM pairTo 1f))
            val component = entity.getComponent(PushComponent::class)!!

            bodyRule.onContinue(entity.fixture(), PushSource(PushKind.STORM) { translate(0f) }.fixture, DELTA)

            component.pushVelocityX(PushKind.STORM) shouldBe 0f
        }
    }

    describe("the climb gate") {

        it("does not push a climbing body with a source of a kind") {
            val entity = pushed(objectMapOf(PushKind.STORM pairTo 1f), climbing = true)
            val source = PushSource(PushKind.STORM) { translate(PPM) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)

            source.calls shouldBe 0
            entity.body.getX() shouldBe 0f
            entity.getComponent(PushComponent::class)!!.pushVelocityX(PushKind.STORM) shouldBe 0f
        }

        it("keeps the velocity push of a source with no kind on a climbing body") {
            val entity = pushed(climbing = true)
            val source = PushSource(kind = null) { VelocityAlteration.add(PPM, 0f) }

            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)

            entity.body.physics.velocity.x shouldBe PPM
        }
    }

    describe("a source with no kind") {

        it("adds its velocity on begin, continue and end, and sets the force sense as before") {
            val entity = pushed()
            val source = PushSource(kind = null) { VelocityAlteration.add(PPM, 0f) }

            bodyRule.onBegin(entity.fixture(), source.fixture, DELTA)
            bodyRule.onContinue(entity.fixture(), source.fixture, DELTA)
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe true

            bodyRule.onEnd(entity.fixture(), source.fixture, DELTA)

            entity.body.physics.velocity.x shouldBe 3f * PPM
            entity.body.isSensing(BodySense.FORCE_APPLIED) shouldBe false
        }
    }

    describe("a projectile fixture") {

        it("is pushed by no kind when its entity has no push component") {
            val shot = pushed(fixtureType = FixtureType.PROJECTILE)
            val fan = PushSource(PushKind.FAN) { translate(PPM) }
            val noKind = PushSource(kind = null) { VelocityAlteration.add(PPM, 0f) }

            projectileRule.onContinue(shot.fixture(), fan.fixture, DELTA)
            projectileRule.onContinue(shot.fixture(), noKind.fixture, DELTA)

            fan.calls shouldBe 0
            noKind.calls shouldBe 0
            shot.body.getX() shouldBe 0f
            shot.body.physics.velocity.x shouldBe 0f
        }

        it("is pushed by the kinds its push component opts in to, and never by a source with no kind") {
            val shot = pushed(objectMapOf(PushKind.STORM pairTo 0.5f), fixtureType = FixtureType.PROJECTILE)
            val noKind = PushSource(kind = null) { VelocityAlteration.add(PPM, 0f) }

            projectileRule.onContinue(shot.fixture(), PushSource(PushKind.STORM) { translate(2f * PPM) }.fixture, DELTA)
            projectileRule.onContinue(shot.fixture(), noKind.fixture, DELTA)

            shot.body.getX() shouldBe (PPM plusOrMinus 0.001f)
            noKind.calls shouldBe 0
        }

        it("is not pushed by a kind its push component does not list, also when the kind's default scale is 1") {
            val shot = pushed(objectMapOf(PushKind.STORM pairTo 0.5f), fixtureType = FixtureType.PROJECTILE)
            val belt = PushSource(PushKind.CONVEYOR) { translate(PPM) }
            val fan = PushSource(PushKind.FAN) { translate(PPM) }

            projectileRule.onContinue(shot.fixture(), belt.fixture, DELTA)
            projectileRule.onContinue(shot.fixture(), fan.fixture, DELTA)

            belt.calls shouldBe 0
            fan.calls shouldBe 0
            shot.body.getX() shouldBe 0f
        }
    }
})
