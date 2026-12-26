package com.megaman.maverick.game.world.collisions

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.BodyKeys
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.addBodyLabel
import com.megaman.maverick.game.world.body.addFeetBlock
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class MegaCollisionHandlerTest : DescribeSpec({

    lateinit var staticBody: Body
    lateinit var dynamicBody: Body
    lateinit var block: Block
    val emptyContainer = SimpleGridWorldContainer(ConstVals.PPM)

    beforeEach {
        staticBody = Body(BodyType.STATIC, 0f, 0f, 10f, 10f)
        block = mockk<Block>(relaxed = true)
        every { block.body } returns staticBody
        staticBody.putProperty(ConstKeys.ENTITY, block)

        dynamicBody = Body(BodyType.DYNAMIC, 0f, 9f, 2f, 2f)
        dynamicBody.putProperty(ConstKeys.ENTITY, mockk<MegaGameEntity>(relaxed = true))
    }

    fun turnedBody(direction: Direction): Body {
        val entity = mockk<MegaGameEntity>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (entity as IDirectional).direction } returns direction
        val body = Body(
            type = BodyType.DYNAMIC,
            x = 4f,
            y = 4f,
            width = 2f,
            height = 3f
        )
        body.direction = direction
        body.putProperty(ConstKeys.ENTITY, entity)
        return body
    }

    describe("a collide-down-only block") {
        beforeEach {
            staticBody.addBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)
            dynamicBody.addFeetBlock(block)
        }

        it("puts a body that stands on it on top") {
            MegaCollisionHandler { emptyContainer }.handleCollision(
                body1 = staticBody,
                body2 = dynamicBody
            ) shouldBe true

            dynamicBody.getY() shouldBe 10f
        }

        it("puts a standing body flush on top in its own direction") {
            val feetEdge = mapOf<Direction, (GameRectangle) -> Float>(
                Direction.UP to { it.getY() },
                Direction.DOWN to { it.getMaxY() },
                Direction.LEFT to { it.getMaxX() },
                Direction.RIGHT to { it.getX() }
            )
            val blockEdge = mapOf(
                Direction.UP to 10f,
                Direction.DOWN to 0f,
                Direction.LEFT to 0f,
                Direction.RIGHT to 10f
            )
            Direction.entries.forEach { direction ->
                val body = turnedBody(direction)
                body.addFeetBlock(block)

                MegaCollisionHandler { emptyContainer }.handleCollision(
                    body1 = staticBody,
                    body2 = body
                ) shouldBe true

                withClue("$direction") {
                    feetEdge[direction]!!(body.getBounds(GameRectangle())) shouldBe blockEdge[direction]!!
                }
            }
        }

        it("lets a body pass whose pass-through key returns true") {
            dynamicBody.putProperty(BodyKeys.PASS_THROUGH_ONE_WAY) { true }

            MegaCollisionHandler { emptyContainer }.handleCollision(
                body1 = staticBody,
                body2 = dynamicBody
            ) shouldBe true

            dynamicBody.getY() shouldBe 9f
        }
    }

    describe("a collide-up-only block") {
        beforeEach {
            staticBody.addBodyLabel(BodyLabel.COLLIDE_UP_ONLY)
            staticBody.physics.frictionToApply.set(3f, 4f)
        }

        it("puts a body on the ground flush under it, on the head side of the body's direction, with friction along it") {
            val headEdge = mapOf<Direction, (GameRectangle) -> Float>(
                Direction.UP to { it.getMaxY() },
                Direction.DOWN to { it.getY() },
                Direction.LEFT to { it.getX() },
                Direction.RIGHT to { it.getMaxX() }
            )
            val blockEdge = mapOf(
                Direction.UP to 0f,
                Direction.DOWN to 10f,
                Direction.LEFT to 10f,
                Direction.RIGHT to 0f
            )
            Direction.entries.forEach { direction ->
                val body = turnedBody(direction)
                body.setBodySense(BodySense.FEET_ON_GROUND, true)

                MegaCollisionHandler { emptyContainer }.handleCollision(
                    body1 = staticBody,
                    body2 = body
                ) shouldBe true

                withClue("$direction") {
                    headEdge[direction]!!(body.getBounds(GameRectangle())) shouldBe blockEdge[direction]!!
                    val vertical = direction.isVertical()
                    body.physics.frictionOnSelf.x shouldBe if (vertical) 4f else 1f
                    body.physics.frictionOnSelf.y shouldBe if (vertical) 1f else 5f
                }
            }
        }

        it("lets a body that is not on the ground pass through it in each direction") {
            Direction.entries.forEach { direction ->
                val body = turnedBody(direction)

                MegaCollisionHandler { emptyContainer }.handleCollision(
                    body1 = staticBody,
                    body2 = body
                ) shouldBe true

                withClue("$direction") {
                    body.getX() shouldBe 4f
                    body.getY() shouldBe 4f
                }
            }
        }
    }

    describe("a press-up-fall-through block") {
        beforeEach { staticBody.addBodyLabel(BodyLabel.PRESS_UP_FALL_THRU) }

        it("moves a body whose fall-through key returns true to the top of the block") {
            dynamicBody.putProperty(BodyKeys.FALL_THROUGH_PRESS_UP) { true }

            MegaCollisionHandler { emptyContainer }.handleCollision(
                body1 = staticBody,
                body2 = dynamicBody
            ) shouldBe true

            dynamicBody.getMaxY() shouldBe 10f
        }

        it("leaves a body without the key to the standard collision, which pushes it out on top") {
            MegaCollisionHandler { emptyContainer }.handleCollision(
                body1 = staticBody,
                body2 = dynamicBody
            )

            dynamicBody.getY() shouldBe 10f
        }
    }

    describe("the seam fix of a block whose bottom face lies on another solid block") {
        val ppm = ConstVals.PPM.toFloat()

        fun seamBlockBody(y: Float): Body {
            val body = Body(
                type = BodyType.STATIC,
                x = 0f,
                y = y,
                width = ppm,
                height = ppm
            )
            val seamBlock = mockk<DrillableBlock>(relaxed = true)
            every { seamBlock.body } returns body
            body.putProperty(
                key = ConstKeys.ENTITY,
                p = seamBlock
            )
            return body
        }

        it("does not push a body that jumps up beside the wall down out of that face") {
            val lowerBody = seamBlockBody(ppm)
            val upperBody = seamBlockBody(2f * ppm)
            val jumper = Body(
                type = BodyType.DYNAMIC,
                x = ppm,
                y = 0.5f * ppm,
                width = ppm,
                height = 1.4f * ppm
            )
            jumper.putProperty(
                key = ConstKeys.ENTITY,
                p = mockk<MegaGameEntity>(relaxed = true)
            )
            jumper.beginStep(1)
            jumper.setPosition(
                x = ppm - 2f,
                y = 0.7f * ppm
            )
            val container = SimpleGridWorldContainer(ConstVals.PPM)
            container.addBody(lowerBody)
            container.addBody(upperBody)
            container.addBody(jumper)

            MegaCollisionHandler { container }
                .handleCollision(
                    body1 = upperBody,
                    body2 = jumper
                ) shouldBe true

            jumper.getY() shouldBe 0.7f * ppm
            jumper.getX() shouldBe ppm
        }
    }
})
