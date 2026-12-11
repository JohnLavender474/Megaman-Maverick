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
})
