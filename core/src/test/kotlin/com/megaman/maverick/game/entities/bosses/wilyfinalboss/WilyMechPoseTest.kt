package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyMechPoseTest : DescribeSpec({

    val room = GameRectangle(3200f, 128f, 512f, 448f)

    describe("the body cell") {
        it("has its top left at the room's top left when standing") {
            val bottomLeft = WilyMechPose.bodyCellBottomLeft(
                room = room,
                lying = false,
                out = Vector2()
            )
            bottomLeft shouldBe Vector2(3200f, 128f + 448f - 320f)
        }

        it("lies 96 art px (192 game px) lower, so its bottom is 2 tiles under the room") {
            val bottomLeft = WilyMechPose.bodyCellBottomLeft(
                room = room,
                lying = true,
                out = Vector2()
            )
            bottomLeft shouldBe Vector2(3200f, 128f - 64f)
        }
    }
})
