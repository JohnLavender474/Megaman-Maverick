package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class MetGravityTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun gravityOfOldLambda(direction: Direction, onGround: Boolean): Vector2 {
        val gravity = if (onGround) 1.5f else 37.5f
        return when (direction) {
            Direction.UP -> Vector2(0f, -gravity)
            Direction.DOWN -> Vector2(0f, gravity)
            Direction.LEFT -> Vector2(gravity, 0f)
            Direction.RIGHT -> Vector2(-gravity, 0f)
        }.scl(MET_PPM)
    }

    describe("a Met's preProcess") {
        it("writes the gravity of the old lambda for each direction and sense") {
            rig.block(
                x = -30f,
                y = 0f,
                width = 60f,
                height = 1f
            )
            val met = rig.met(
                x = 0f,
                y = 1f
            )
            for (direction in Direction.entries) for (onGround in listOf(true, false)) {
                met.direction = direction
                met.body.setBodySense(
                    bodySense = BodySense.FEET_ON_GROUND,
                    value = onGround
                )

                met.body.preProcess()

                withClue("direction=$direction onGround=$onGround") {
                    met.body.physics.gravity shouldBe gravityOfOldLambda(
                        direction = direction,
                        onGround = onGround
                    )
                }
            }
        }
    }
})
