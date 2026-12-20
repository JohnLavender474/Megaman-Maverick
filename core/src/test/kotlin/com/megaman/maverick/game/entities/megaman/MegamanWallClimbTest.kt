package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.components.require
import com.maverick.game.engine.controller.buttons.ButtonStatus
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.leftSideFixture
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_KEY
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_SIZE
import com.megaman.maverick.game.entities.megaman.components.getSpriteXTranslation
import com.megaman.maverick.game.entities.megaman.components.getSpriteYTranslation
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.sprites.MegamanAnimationDefs
import com.megaman.maverick.game.entities.megaman.sprites.MegamanAnimations
import com.megaman.maverick.game.entities.megaman.sprites.getAnimationKey
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.entities.rightSideFixture
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.players.upSign
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getTouchedSideBlocks
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.unmockkAll
import kotlin.math.ceil

private const val CLAW_ROW_IN_SPRITE = 29f / 48f
private const val TOLERANCE = 0.001f

class MegamanWallClimbTest : DescribeSpec({

    val ppm = ConstVals.PPM.toFloat()
    val speed = MegamanValues.WALL_CLIMB_SPEED * ppm
    val climbKey = MegamanAnimations.buildFullKey(MegamanAnimationDefs.WALL_CLIMB_KEY, MegamanWeapons.RODENT_CLAWS)

    lateinit var rig: MegamanSpawnedRig
    var wall = Facing.LEFT

    fun wallButton() = if (wall == Facing.LEFT) MegaControllerButton.LEFT else MegaControllerButton.RIGHT

    fun grip(vararg buttons: MegaControllerButton) =
        rig.step(wallButton() to ButtonStatus.PRESSED, *buttons.map { it to ButtonStatus.PRESSED }.toTypedArray())

    fun stepsPastStart() =
        ceil(MegamanAnimationDefs.WALL_CLIMB_START_DUR / (SPAWNED_RIG_DELTA * rig.megaman.movementScalar)).toInt() + 1

    fun climbPastStart(button: MegaControllerButton) = repeat(stepsPastStart()) { grip(button) }

    fun alongWall(): Float =
        if (rig.megaman.direction.isVertical()) rig.body.physics.velocity.y else rig.body.physics.velocity.x

    fun frictionAlongWall(): Float =
        if (rig.megaman.direction.isVertical()) rig.body.physics.frictionOnSelf.y else rig.body.physics.frictionOnSelf.x

    fun key() = rig.megaman.getAnimationKey(null)

    fun clawHeight(): Float {
        val megaman = rig.megaman
        val translation =
            if (megaman.direction.isVertical()) megaman.getSpriteYTranslation() else megaman.getSpriteXTranslation()
        return (MEGAMAN_SPRITE_SIZE * CLAW_ROW_IN_SPRITE + megaman.direction.upSign() * translation) * ppm
    }

    fun bodyBottomInGravityFrame(): Float =
        GravityFrame.toLocal(rig.megaman.direction, rig.body.getBounds(), GameRectangle()).getY()

    fun block(topAboveClaws: Float, active: Boolean = true): Fixture {
        val top = bodyBottomInGravityFrame() + clawHeight() + topAboveClaws
        val local = GameRectangle(-2f * ppm, top - 6f * ppm, 2f * ppm, 6f * ppm)
        val world = GravityFrame.toWorld(rig.megaman.direction, local, GameRectangle())
        return Fixture(
            body = Body(BodyType.STATIC),
            type = FixtureType.BLOCK,
            rawShape = world,
            active = active,
            attachedToBody = false
        )
    }

    fun wallSideFixture() = if (wall == Facing.LEFT) rig.megaman.leftSideFixture else rig.megaman.rightSideFixture

    fun otherSideFixture() = if (wall == Facing.LEFT) rig.megaman.rightSideFixture else rig.megaman.leftSideFixture

    fun touchWall(vararg blocks: Fixture) = blocks.forEach { wallSideFixture().getTouchedSideBlocks().add(it) }

    fun setUp(direction: Direction = Direction.UP, wallSide: Facing = Facing.LEFT) {
        wall = wallSide
        rig.body.direction = direction
        rig.ground(false)
        val sense = if (wall == Facing.LEFT) BodySense.SIDE_TOUCHING_BLOCK_LEFT else BodySense.SIDE_TOUCHING_BLOCK_RIGHT
        rig.body.setBodySense(sense, true)
        rig.megaman.currentWeapon = MegamanWeapons.RODENT_CLAWS
        rig.megaman.wallSlideNotAllowedTimer.setToEnd()
        rig.megaman.wallJumpTimer.setToEnd()
        grip()
        rig.active(BehaviorType.WALL_SLIDING) shouldBe true
    }

    beforeEach {
        rig = MegamanSpawnedRig()
        rig.megaman.shooting = false
    }

    afterEach {
        unmockkAll()
        clearAllMocks(answers = false)
    }

    describe("the climb input") {
        beforeEach {
            setUp()
            touchWall(block(topAboveClaws = 4f * ppm))
        }

        it("climbs up at the climb speed with UP alone") {
            climbPastStart(MegaControllerButton.UP)
            alongWall() shouldBe (speed plusOrMinus TOLERANCE)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_KEY
        }

        it("climbs down at the climb speed with DOWN alone") {
            climbPastStart(MegaControllerButton.DOWN)
            alongWall() shouldBe (-speed plusOrMinus TOLERANCE)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_KEY
        }

        it("holds still with UP and DOWN together, and with neither") {
            repeat(stepsPastStart()) { grip(MegaControllerButton.UP, MegaControllerButton.DOWN) }
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
            key() shouldBe "wallslide"
            repeat(stepsPastStart()) { grip() }
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
            key() shouldBe "wallslide"
        }

        it("holds still while slashing") {
            climbPastStart(MegaControllerButton.UP)
            rig.megaman.shooting = true
            grip(MegaControllerButton.UP)
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
        }

        it("turns gravity and the along-wall friction off while gripping") {
            rig.body.physics.gravityOn = true
            climbPastStart(MegaControllerButton.UP)
            rig.body.physics.gravityOn shouldBe false
            frictionAlongWall() shouldBe 0f
        }

        it("scales the climb speed with the movement scalar") {
            rig.megaman.movementScalar = 0.5f
            climbPastStart(MegaControllerButton.UP)
            alongWall() shouldBe (speed * 0.5f plusOrMinus TOLERANCE)
        }

        it("keeps the wall slide friction and key for a weapon that does not grip") {
            rig.megaman.currentWeapon = MegamanWeapons.MEGA_BUSTER
            rig.body.physics.velocity.y = -10f
            climbPastStart(MegaControllerButton.UP)
            rig.body.physics.velocity.y shouldBe -10f
            frictionAlongWall() shouldBe (MegamanValues.WALL_SLIDE_FRICTION_TO_APPLY * ppm plusOrMinus TOLERANCE)
            key() shouldBe "wallslide"
        }
    }

    describe("the start transition") {
        beforeEach {
            setUp()
            touchWall(block(topAboveClaws = 4f * ppm))
        }

        it("plays the start key in place for the start time, then climbs") {
            grip(MegaControllerButton.UP)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_START_KEY
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
            repeat(stepsPastStart() - 1) { grip(MegaControllerButton.UP) }
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_KEY
            alongWall() shouldBe (speed plusOrMinus TOLERANCE)
        }

        it("plays the start key in place before a down climb too") {
            grip(MegaControllerButton.DOWN)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_START_KEY
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
        }

        it("cancels on a release of UP, and starts again on the next press") {
            grip(MegaControllerButton.UP)
            grip()
            key() shouldBe "wallslide"
            repeat(stepsPastStart() - 2) { grip(MegaControllerButton.UP) }
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_START_KEY
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
        }

        it("cancels when the wall side is released") {
            grip(MegaControllerButton.UP)
            rig.step(MegaControllerButton.UP to ButtonStatus.PRESSED)
            rig.active(BehaviorType.WALL_SLIDING) shouldBe false
            grip(MegaControllerButton.UP)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_START_KEY
            alongWall() shouldBe (0f plusOrMinus TOLERANCE)
        }

        it("plays no transition on a switch between UP and DOWN mid-climb") {
            climbPastStart(MegaControllerButton.UP)
            grip(MegaControllerButton.DOWN)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_KEY
            alongWall() shouldBe (-speed plusOrMinus TOLERANCE)
        }
    }

    describe("the stop at the wall top") {
        listOf(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT).forEach { direction ->
            listOf(Facing.LEFT, Facing.RIGHT).forEach { wallSide ->
                describe("in gravity $direction on the $wallSide wall") {
                    beforeEach { setUp(direction, wallSide) }

                    it("climbs at full speed below the top") {
                        touchWall(block(topAboveClaws = ppm))
                        climbPastStart(MegaControllerButton.UP)
                        alongWall() shouldBe (speed * direction.upSign() plusOrMinus TOLERANCE)
                    }

                    it("moves only the room left to the top in the last step") {
                        val room = 0.05f * ppm
                        touchWall(block(topAboveClaws = room))
                        climbPastStart(MegaControllerButton.UP)
                        alongWall() shouldBe (room / SPAWNED_RIG_DELTA * direction.upSign() plusOrMinus TOLERANCE)
                    }

                    it("stops with the claws at the top and shows the blocked key; DOWN climbs down from there") {
                        touchWall(block(topAboveClaws = 0f))
                        climbPastStart(MegaControllerButton.UP)
                        alongWall() shouldBe (0f plusOrMinus TOLERANCE)
                        key() shouldBe MegamanAnimationDefs.WALL_CLIMB_BLOCKED_KEY
                        grip(MegaControllerButton.DOWN)
                        alongWall() shouldBe (-speed * direction.upSign() plusOrMinus TOLERANCE)
                        key() shouldBe MegamanAnimationDefs.WALL_CLIMB_KEY
                    }
                }
            }
        }

        describe("the blocks that count") {
            beforeEach { setUp() }

            it("takes the highest top of the touched blocks") {
                touchWall(block(topAboveClaws = 0f), block(topAboveClaws = ppm))
                climbPastStart(MegaControllerButton.UP)
                alongWall() shouldBe (speed plusOrMinus TOLERANCE)
            }

            it("skips an inactive touched block") {
                touchWall(block(topAboveClaws = 0f), block(topAboveClaws = ppm, active = false))
                climbPastStart(MegaControllerButton.UP)
                alongWall() shouldBe (0f plusOrMinus TOLERANCE)
            }
        }

        listOf(Facing.LEFT, Facing.RIGHT).forEach { wallSide ->
            it("reads only the side fixture on the $wallSide wall") {
                setUp(wallSide = wallSide)
                touchWall(block(topAboveClaws = 0f))
                otherSideFixture().getTouchedSideBlocks().add(block(topAboveClaws = ppm))
                climbPastStart(MegaControllerButton.UP)
                alongWall() shouldBe (0f plusOrMinus TOLERANCE)
            }
        }

        it("clears the blocked key on a switch to a weapon that does not grip") {
            setUp()
            touchWall(block(topAboveClaws = 0f))
            climbPastStart(MegaControllerButton.UP)
            key() shouldBe MegamanAnimationDefs.WALL_CLIMB_BLOCKED_KEY
            rig.megaman.currentWeapon = MegamanWeapons.MEGA_BUSTER
            grip(MegaControllerButton.UP)
            key() shouldBe "wallslide"
        }
    }

    describe("the climb animation") {
        fun animator() = rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator

        fun gripAndDraw(button: MegaControllerButton) {
            grip(button)
            animator().animate(
                rig.megaman.require(SpritesComponent::class).sprites[MEGAMAN_SPRITE_KEY]!!,
                SPAWNED_RIG_DELTA
            )
        }

        fun climbIndex(): Int {
            animator().currentKey shouldBe climbKey
            return animator().currentAnimation!!.getIndex()
        }

        beforeEach {
            setUp()
            touchWall(block(topAboveClaws = 4f * ppm))
        }

        fun framesAfterEntry(button: MegaControllerButton): List<Int> {
            repeat(stepsPastStart()) { gripAndDraw(button) }
            climbIndex() shouldBe MegamanAnimationDefs.WALL_CLIMB_ENTRY_INDEX
            val indices = mutableListOf(climbIndex())
            repeat(12) {
                gripAndDraw(button)
                if (climbIndex() != indices.last()) indices.add(climbIndex())
            }
            return indices
        }

        fun frameSteps(indices: List<Int>) = indices.zipWithNext { prior, next ->
            (next - prior + MegamanAnimationDefs.WALL_CLIMB_FRAME_COUNT) % MegamanAnimationDefs.WALL_CLIMB_FRAME_COUNT
        }

        it("enters on the entry frame and plays forward on UP") {
            val indices = framesAfterEntry(MegaControllerButton.UP)
            indices.size shouldBeGreaterThanOrEqual 4
            frameSteps(indices).distinct() shouldBe listOf(1)
        }

        it("enters on the entry frame and plays backward on DOWN") {
            val indices = framesAfterEntry(MegaControllerButton.DOWN)
            indices.size shouldBeGreaterThanOrEqual 4
            frameSteps(indices).distinct() shouldBe listOf(MegamanAnimationDefs.WALL_CLIMB_FRAME_COUNT - 1)
        }
    }
})
