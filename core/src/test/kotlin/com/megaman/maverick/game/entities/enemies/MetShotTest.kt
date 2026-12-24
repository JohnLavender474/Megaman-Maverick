package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.entities.projectiles.Bullet
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private const val SHOT_FLOOR_LENGTH = 60f
private const val SHOT_TOLERANCE = 0.001f

/** In tiles, in the world frame. [velocity] has the 10 tiles/s clamp of `Bullet`, not the 15 of the shot. */
private class ShotCase(
    val direction: Direction,
    val facing: Facing,
    val velocity: Vector2,
    val offset: Vector2
)

private val SHOT_CASES = listOf(
    ShotCase(
        direction = Direction.UP,
        facing = Facing.RIGHT,
        velocity = Vector2(10f, 0.25f),
        offset = Vector2(0.1f, -0.1f)
    ),
    ShotCase(
        direction = Direction.UP,
        facing = Facing.LEFT,
        velocity = Vector2(-10f, 0.25f),
        offset = Vector2(-0.1f, -0.1f)
    ),
    ShotCase(
        direction = Direction.DOWN,
        facing = Facing.RIGHT,
        velocity = Vector2(10f, -0.25f),
        offset = Vector2(0.1f, 0.1f)
    ),
    ShotCase(
        direction = Direction.DOWN,
        facing = Facing.LEFT,
        velocity = Vector2(-10f, -0.25f),
        offset = Vector2(-0.1f, 0.1f)
    ),
    ShotCase(
        direction = Direction.LEFT,
        facing = Facing.RIGHT,
        velocity = Vector2(-0.25f, 10f),
        offset = Vector2(0.1f, 0.1f)
    ),
    ShotCase(
        direction = Direction.LEFT,
        facing = Facing.LEFT,
        velocity = Vector2(-0.25f, -10f),
        offset = Vector2(0.1f, -0.1f)
    ),
    ShotCase(
        direction = Direction.RIGHT,
        facing = Facing.RIGHT,
        velocity = Vector2(0.25f, 10f),
        offset = Vector2(-0.1f, 0.1f)
    ),
    ShotCase(
        direction = Direction.RIGHT,
        facing = Facing.LEFT,
        velocity = Vector2(0.25f, -10f),
        offset = Vector2(-0.1f, -0.1f)
    )
)

class MetShotTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(fixedStep = MET_DELTA) }

    afterEach { rig.dispose() }

    fun metOnWall(direction: Direction, facing: Facing): Met {
        val met = rig.met(
            x = 0f,
            y = 0f
        )
        met.direction = direction
        val bounds = met.body.getBounds(GameRectangle())
        val minX = bounds.getX() / MET_PPM
        val minY = bounds.getY() / MET_PPM
        val maxX = bounds.getMaxX() / MET_PPM
        val maxY = bounds.getMaxY() / MET_PPM
        when (direction) {
            Direction.UP -> rig.block(
                x = -SHOT_FLOOR_LENGTH / 2f,
                y = minY - 1f,
                width = SHOT_FLOOR_LENGTH,
                height = 1f
            )

            Direction.DOWN -> rig.block(
                x = -SHOT_FLOOR_LENGTH / 2f,
                y = maxY,
                width = SHOT_FLOOR_LENGTH,
                height = 1f
            )

            Direction.LEFT -> rig.block(
                x = maxX,
                y = -SHOT_FLOOR_LENGTH / 2f,
                width = 1f,
                height = SHOT_FLOOR_LENGTH
            )

            Direction.RIGHT -> rig.block(
                x = minX - 1f,
                y = -SHOT_FLOOR_LENGTH / 2f,
                width = 1f,
                height = SHOT_FLOOR_LENGTH
            )
        }
        val along = 6f * facing.value
        when (direction) {
            Direction.UP, Direction.DOWN -> rig.placePlayer(
                x = minX + along,
                y = minY
            )
            Direction.LEFT, Direction.RIGHT -> rig.placePlayer(
                x = minX,
                y = minY + along
            )
        }
        return met
    }

    describe("the shot of a Met") {
        for (case in SHOT_CASES) {
            it("flies along the facing and rises off the floor with ${case.direction} gravity and facing ${case.facing}") {
                val met = metOnWall(
                    direction = case.direction,
                    facing = case.facing
                )

                var bullet: Bullet? = null
                val metCenter = Vector2()
                val bulletCenter = Vector2()
                val velocity = Vector2()
                rig.ticksUntil(3f) {
                    bullet = rig.liveOf<Bullet>(Bullet.TAG).firstOrNull { it.owner === met }
                    bullet?.let {
                        met.body.getCenter(metCenter)
                        it.body.getCenter(bulletCenter)
                        velocity.set(it.body.physics.velocity)
                    }
                    bullet != null
                } shouldBe true
                bullet.shouldNotBeNull()
                met.facing shouldBe case.facing
                met.direction shouldBe case.direction

                withClue("velocity in tiles per second") {
                    velocity.scl(1f / MET_PPM)
                    velocity.x shouldBe (case.velocity.x plusOrMinus SHOT_TOLERANCE)
                    velocity.y shouldBe (case.velocity.y plusOrMinus SHOT_TOLERANCE)
                }

                withClue("spawn offset from the Met center, in tiles") {
                    val offsetAtSpawn = bulletCenter.sub(metCenter).scl(1f / MET_PPM).mulAdd(velocity, -MET_DELTA)
                    offsetAtSpawn.x shouldBe (case.offset.x plusOrMinus SHOT_TOLERANCE)
                    offsetAtSpawn.y shouldBe (case.offset.y plusOrMinus SHOT_TOLERANCE)
                }
            }
        }
    }
})
