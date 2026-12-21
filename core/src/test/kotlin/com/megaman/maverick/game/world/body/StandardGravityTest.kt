package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class StandardGravityTest : DescribeSpec({

    val ground = 1.5f
    val air = 37.5f
    val ppm = ConstVals.PPM.toFloat()

    val standardGravity = StandardGravity(
        ground = ground,
        air = air
    )

    fun body(direction: Direction, onGround: Boolean) = Body(BodyType.DYNAMIC).apply {
        this.direction = direction
        setBodySense(
            bodySense = BodySense.FEET_ON_GROUND,
            value = onGround
        )
    }

    describe("StandardGravity") {
        val expected = mapOf(
            Direction.UP to Vector2(0f, -1f),
            Direction.DOWN to Vector2(0f, 1f),
            Direction.LEFT to Vector2(1f, 0f),
            Direction.RIGHT to Vector2(-1f, 0f)
        )

        for ((direction, sign) in expected) for (onGround in listOf(true, false)) {
            it("pulls a body with direction $direction away from it, onGround=$onGround") {
                val body = body(
                    direction = direction,
                    onGround = onGround
                )
                val value = (if (onGround) ground else air) * ppm

                standardGravity(body)

                withClue("gravity") {
                    body.physics.gravity.x shouldBe sign.x * value
                    body.physics.gravity.y shouldBe sign.y * value
                }
            }
        }

        it("reads the sense of each call, so a body that lands switches to the ground value") {
            val body = body(
                direction = Direction.UP,
                onGround = false
            )
            standardGravity(body)
            body.physics.gravity.y shouldBe -air * ppm

            body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = true
            )
            standardGravity(body)

            body.physics.gravity.y shouldBe -ground * ppm
        }
    }
})
