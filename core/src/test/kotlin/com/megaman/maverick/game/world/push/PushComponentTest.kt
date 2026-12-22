package com.megaman.maverick.game.world.push

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class PushComponentTest : DescribeSpec({

    describe("setScale") {

        it("replaces the scale of a listed kind") {
            val push = PushComponent(Body(BodyType.DYNAMIC), objectMapOf(PushKind.STORM pairTo 0.5f))

            push.setScale(PushKind.STORM, 2f)

            push.scale(PushKind.STORM) shouldBe 2f
            push.scale(PushKind.STORM, default = 7f) shouldBe 2f
        }

        it("lists a kind that was not listed, so its scale no longer falls back to the default") {
            val push = PushComponent(Body(BodyType.DYNAMIC), ObjectMap())
            push.scale(PushKind.FAN) shouldBe PushKind.FAN.defaultScale

            push.setScale(PushKind.FAN, 0f)

            push.scale(PushKind.FAN) shouldBe 0f
            push.scale(PushKind.FAN, default = 3f) shouldBe 0f
            push.scale(PushKind.CONVEYOR) shouldBe PushKind.CONVEYOR.defaultScale
        }
    }

    describe("sourceVelocityX") {

        it("is the summed source velocity before the scale, also at scale 0, and only for the current step") {
            val body = Body(BodyType.DYNAMIC)
            val push = PushComponent(body, objectMapOf(PushKind.STORM pairTo 0f))
            body.beginStep(1)
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = -3f,
                full = false,
                active = true
            )
            push.record(
                kind = PushKind.STORM,
                sourceVelocityX = -2f,
                full = false,
                active = true
            )

            push.sourceVelocityX(PushKind.STORM) shouldBe -5f
            push.pushVelocityX(PushKind.STORM) shouldBe 0f
            push.setScale(PushKind.STORM, 2f)
            push.sourceVelocityX(PushKind.STORM) shouldBe -5f
            push.sourceVelocityX(PushKind.FAN) shouldBe 0f

            body.beginStep(2)
            push.sourceVelocityX(PushKind.STORM) shouldBe 0f
        }
    }

    describe("pushVelocityXOfAllKinds") {

        it("sums the pushes of all kinds in the step, each by its own scale") {
            val body = Body(BodyType.DYNAMIC)
            val push = PushComponent(
                body = body,
                scales = objectMapOf(PushKind.STORM pairTo 0.5f)
            )
            body.beginStep(1)
            listOf(PushKind.STORM to -8f, PushKind.FAN to 3f, PushKind.CONVEYOR to 2f).forEach { (kind, velocityX) ->
                push.record(
                    kind = kind,
                    sourceVelocityX = velocityX,
                    full = false,
                    active = true
                )
            }

            push.pushVelocityXOfAllKinds() shouldBe 1f
            body.beginStep(2)
            push.pushVelocityXOfAllKinds() shouldBe 0f
        }
    }
})
