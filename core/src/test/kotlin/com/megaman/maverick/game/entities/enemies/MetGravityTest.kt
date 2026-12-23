package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val WALL_X = 3.5f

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

        it("writes the air gravity while the Met falls along a wall face that it runs into") {
            rig.block(
                x = -30f,
                y = 0f,
                width = 32f,
                height = 1f
            )
            rig.block(
                x = -30f,
                y = -10f,
                width = 60f,
                height = 1f
            )
            rig.block(
                x = WALL_X,
                y = -9f,
                width = 1f,
                height = 20f
            )
            val met = rig.met(
                x = 0f,
                y = 1f,
                Met.RUN_ONLY to true,
                ConstKeys.RIGHT to true
            )
            var wallFrames = 0
            rig.ticksUntil(3f) {
                val againstWall = abs(met.body.getMaxX() - WALL_X * MET_PPM) < 0.01f * MET_PPM
                val y = met.body.getY() / MET_PPM
                if (againstWall && y < 0f && y > -8f) {
                    wallFrames++
                    withClue("against the wall at y $y") {
                        met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe false
                        met.body.physics.gravity shouldBe gravityOfOldLambda(
                            direction = Direction.UP,
                            onGround = false
                        )
                    }
                }
                y < -8f
            } shouldBe true
            wallFrames shouldBeGreaterThan 0
        }
    }
})
