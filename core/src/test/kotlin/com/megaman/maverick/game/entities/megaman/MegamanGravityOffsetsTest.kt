package com.megaman.maverick.game.entities.megaman

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_KEY
import com.megaman.maverick.game.entities.megaman.handlers.MegamanWeaponsHandler
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()

private enum class Pose(val behavior: BehaviorType?, val overGround: Boolean) {
    STAND(behavior = null, overGround = true),
    AIR(behavior = null, overGround = false),
    CROUCH(behavior = BehaviorType.CROUCHING, overGround = true),
    GROUND_SLIDE(behavior = BehaviorType.GROUND_SLIDING, overGround = true),
    WALL_SLIDE(behavior = BehaviorType.WALL_SLIDING, overGround = false),
    JETPACK(behavior = BehaviorType.JETPACKING, overGround = false)
}

class MegamanGravityOffsetsTest : DescribeSpec({

    lateinit var rig: MegamanSpawnedRig

    fun setDirectionAndPose(direction: Direction, facing: Facing, pose: Pose) {
        rig.body.direction = direction
        rig.megaman.facing = facing
        rig.ground(pose.overGround)
        if (pose.behavior != null) rig.setActive(pose.behavior)
        rig.body.setCenter(
            x = 10f * PPM,
            y = 10f * PPM
        )
        rig.body.preProcess()
    }

    fun spriteCenterFromFeet(direction: Direction): Vector2 {
        rig.megaman.require(SpritesComponent::class).preProcess(0f)
        val sprite = rig.megaman.require(SpritesComponent::class).sprites[MEGAMAN_SPRITE_KEY]!!
        val center = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
        val feet = feetPoint(
            body = rig.body,
            direction = direction
        )
        return center.sub(feet).toUpFrame(direction)
    }

    fun busterSpawnFromCenter(weaponsHandler: MegamanWeaponsHandler, direction: Direction): Vector2 =
        Vector2(weaponsHandler.getSpawnPosition())
            .sub(rig.body.getCenter())
            .toUpFrame(direction)

    beforeEach { rig = MegamanSpawnedRig() }

    afterEach {
        clearAllMocks(answers = false)
        unmockkAll()
    }

    for (pose in Pose.entries) for (facing in Facing.entries) for (direction in Direction.entries) {
        if (direction == Direction.UP) continue

        it("draws the sprite and spawns the buster shot where UP does, turned: $pose, facing $facing, gravity $direction") {
            val weaponsHandler = MegamanWeaponsHandler(rig.megaman)
            setDirectionAndPose(
                direction = Direction.UP,
                facing = facing,
                pose = pose
            )
            val upSprite = spriteCenterFromFeet(Direction.UP)
            val upSpawn = busterSpawnFromCenter(
                weaponsHandler = weaponsHandler,
                direction = Direction.UP
            )
            setDirectionAndPose(
                direction = direction,
                facing = facing,
                pose = pose
            )
            withClue("sprite center from the feet, in the UP frame") {
                spriteCenterFromFeet(direction).shouldBeNear(upSprite)
            }
            withClue("buster spawn from the body center, in the UP frame") {
                busterSpawnFromCenter(
                    weaponsHandler = weaponsHandler,
                    direction = direction
                ).shouldBeNear(upSpawn)
            }
        }
    }

    for (direction in Direction.entries) {
        it("keeps the feet edge in place when a crouch starts and ends, gravity $direction") {
            val crouch = mockk<IBehavior>(relaxed = true)
            var crouching = false
            every { crouch.isActive() } answers { crouching }
            rig.behaviors.addBehavior(BehaviorType.CROUCHING, crouch)
            setDirectionAndPose(
                direction = direction,
                facing = Facing.RIGHT,
                pose = Pose.STAND
            )
            val feet = feetPoint(
                body = rig.body,
                direction = direction
            )

            crouching = true
            rig.body.preProcess()
            withClue("crouch start") {
                feetPoint(
                    body = rig.body,
                    direction = direction
                ).shouldBeNear(feet)
            }

            crouching = false
            rig.body.preProcess()
            withClue("crouch end") {
                feetPoint(
                    body = rig.body,
                    direction = direction
                ).shouldBeNear(feet)
            }
        }
    }
})
