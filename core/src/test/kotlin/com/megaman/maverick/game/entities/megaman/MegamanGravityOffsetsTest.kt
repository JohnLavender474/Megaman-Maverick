package com.megaman.maverick.game.entities.megaman

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_KEY
import com.megaman.maverick.game.entities.megaman.handlers.MegamanWeaponsHandler
import com.megaman.maverick.game.entities.megaman.weapons.magmaWaveSpawn
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()

/** The `UP` values in tiles are the ones `master` drew and spawned before #554, facing right. */
private enum class Pose(
    val behavior: BehaviorType?,
    val overGround: Boolean,
    val upSpriteCenterAboveFeet: Float,
    val upBusterForward: Float,
    val upBusterUp: Float
) {
    STAND(
        behavior = null,
        overGround = true,
        upSpriteCenterAboveFeet = 1.5f,
        upBusterForward = 1f,
        upBusterUp = 0f
    ),
    AIR(
        behavior = null,
        overGround = false,
        upSpriteCenterAboveFeet = 1.25f,
        upBusterForward = 1f,
        upBusterUp = -0.05f
    ),
    CROUCH(
        behavior = BehaviorType.CROUCHING,
        overGround = true,
        upSpriteCenterAboveFeet = 1.5f,
        upBusterForward = 0.75f,
        upBusterUp = 0.15f
    ),
    GROUND_SLIDE(
        behavior = BehaviorType.GROUND_SLIDING,
        overGround = true,
        upSpriteCenterAboveFeet = 1.4f,
        upBusterForward = 0.5f,
        upBusterUp = 0.05f
    ),
    WALL_SLIDE(
        behavior = BehaviorType.WALL_SLIDING,
        overGround = false,
        upSpriteCenterAboveFeet = 1.5f,
        upBusterForward = 0.75f,
        upBusterUp = 0.25f
    ),
    JETPACK(
        behavior = BehaviorType.JETPACKING,
        overGround = false,
        upSpriteCenterAboveFeet = 1.25f,
        upBusterForward = 1f,
        upBusterUp = 0.1f
    )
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

    for (pose in Pose.entries) for (facing in Facing.entries) {
        it("keeps the UP sprite and buster values of master: $pose, facing $facing") {
            val weaponsHandler = MegamanWeaponsHandler(rig.megaman)
            setDirectionAndPose(
                direction = Direction.UP,
                facing = facing,
                pose = pose
            )
            withClue("sprite center from the feet") {
                spriteCenterFromFeet(Direction.UP).shouldBeNear(Vector2(0f, pose.upSpriteCenterAboveFeet * PPM))
            }
            withClue("buster spawn from the body center") {
                busterSpawnFromCenter(
                    weaponsHandler = weaponsHandler,
                    direction = Direction.UP
                ).shouldBeNear(Vector2(pose.upBusterForward * facing.value * PPM, pose.upBusterUp * PPM))
            }
        }
    }

    it("draws an air dash upright from the body center when the gravity turns during the dash") {
        setDirectionAndPose(
            direction = Direction.LEFT,
            facing = Facing.RIGHT,
            pose = Pose.AIR
        )
        rig.megaman.airDashDirection = Direction.UP
        rig.setActive(BehaviorType.AIR_DASHING)
        rig.megaman.require(SpritesComponent::class).preProcess(0f)
        val sprite = rig.megaman.require(SpritesComponent::class).sprites[MEGAMAN_SPRITE_KEY]!!
        val center = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
        val feetInDashDirection = Vector2(rig.body.getCenter()).sub(0f, rig.body.getHeight() / 2f)
        center.sub(feetInDashDirection).shouldBeNear(Vector2(0f, 1.5f * PPM))
    }

    for (facing in Facing.entries) for (direction in Direction.entries) {
        it("spawns the magma wave with its feet where UP puts them, turned: facing $facing, gravity $direction") {
            setDirectionAndPose(
                direction = direction,
                facing = facing,
                pose = Pose.STAND
            )
            val wave = MagmaWave(rig.services)
            wave.init()
            wave.onSpawn(
                props(
                    ConstKeys.OWNER pairTo rig.megaman,
                    ConstKeys.POSITION pairTo Vector2(magmaWaveSpawn(rig.megaman)),
                    ConstKeys.TRAJECTORY pairTo Vector2(),
                    ConstKeys.FACING pairTo facing,
                    ConstKeys.DIRECTION pairTo direction
                )
            )
            val megamanFeet = feetPoint(
                body = rig.body,
                direction = direction
            )
            val waveFeet = feetPoint(
                body = wave.body,
                direction = direction
            )
            waveFeet.sub(megamanFeet).toUpFrame(direction)
                .shouldBeNear(Vector2(1f * facing.value * PPM, 0.25f * PPM))
        }
    }
})
