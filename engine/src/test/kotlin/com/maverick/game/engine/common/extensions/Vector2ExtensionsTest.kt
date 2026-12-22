package com.maverick.game.engine.common.extensions

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class Vector2ExtensionsTest : DescribeSpec({

    describe("Vector2.setTurnedBy") {

        it("turns a local offset the way the direction's rotation turns it") {
            for (direction in Direction.entries) {
                val turned = Vector2().setTurnedBy(
                    direction = direction,
                    localX = 2f,
                    localY = 3f
                )
                val rotated = Vector2(2f, 3f).rotateDeg(direction.rotation)
                turned.x shouldBe (rotated.x plusOrMinus 0.0001f)
                turned.y shouldBe (rotated.y plusOrMinus 0.0001f)
            }
        }

        it("gives exact values with no float error") {
            Vector2().setTurnedBy(
                direction = Direction.LEFT,
                localX = 0.3f,
                localY = 0.1f
            ) shouldBe Vector2(-0.1f, 0.3f)
            Vector2().setTurnedBy(
                direction = Direction.RIGHT,
                localX = 0.3f,
                localY = 0.1f
            ) shouldBe Vector2(0.1f, -0.3f)
            Vector2().setTurnedBy(
                direction = Direction.DOWN,
                localX = 0.3f,
                localY = 0.1f
            ) shouldBe Vector2(-0.3f, -0.1f)
        }
    }
})
