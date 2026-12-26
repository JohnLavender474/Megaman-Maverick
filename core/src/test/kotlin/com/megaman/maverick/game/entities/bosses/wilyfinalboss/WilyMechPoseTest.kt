package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyMechPoseTest : DescribeSpec({

    val room = GameRectangle(
        x = 3200f,
        y = 128f,
        width = 512f,
        height = 448f
    )

    fun bodyCell(lying: Boolean) = WilyMechPose.cellBottomLeft(
        room = room,
        x = 0,
        y = 0,
        height = WilyMechPose.BODY_CELL_HEIGHT,
        dropY = if (lying) WilyMechPose.LYING_OFFSET_Y else 0,
        out = Vector2()
    )

    describe("the body cell") {
        it("has its top left at the room's top left when standing") {
            bodyCell(lying = false) shouldBe Vector2(3200f, 128f + 448f - 320f)
        }

        it("lies 96 art px (192 game px) lower, so its bottom is 2 tiles under the room") {
            bodyCell(lying = true) shouldBe Vector2(3200f, 128f - 64f)
        }
    }

    describe("the spike cells") {
        it("sit at art px (11, 3) and (213, 3) of the standing mech, mirrored about the room's center") {
            val left = WilyMechPose.cellBottomLeft(
                room = room,
                x = WilyMechPose.SPIKE_LEFT_X,
                y = WilyMechPose.SPIKE_Y,
                height = WilyMechPose.SPIKE_CELL_HEIGHT,
                dropY = 0,
                out = Vector2()
            )
            left shouldBe Vector2(3200f + 22f, 128f + 448f - 118f)
            (WilyMechPose.SPIKE_LEFT_X + WilyMechPose.SPIKE_RIGHT_X + WilyMechPose.SPIKE_CELL_WIDTH) shouldBe
                WilyMechPose.BODY_CELL_WIDTH
        }
    }

    describe("the docked head") {
        it("centers the capsule frame at art px (128, 62): the middle of the room, near its top") {
            WilyMechPose.dockedHeadCenter(
                room = room,
                out = Vector2()
            ) shouldBe Vector2(3200f + 256f, 128f + 448f - 124f)
        }
    }
})
