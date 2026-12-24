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

/**
 * One case of the table: the world velocity of the bullet in tiles per second (the 15 tiles per second of the shot
 * are clamped to the 10 of `Bullet`), and the world offset of its spawn point from the center of the Met in tiles.
 * The shot rises 0.25 tiles per second off the floor, and the spawn point is 0.1 tiles ahead along the facing and
 * 0.1 tiles toward the floor. Facing RIGHT is +x with UP and DOWN gravity and +y with LEFT and RIGHT gravity.
 */
private data class ShotCase(
    val direction: Direction,
    val facing: Facing,
    val velocityX: Float,
    val velocityY: Float,
    val offsetX: Float,
    val offsetY: Float
)

private val SHOT_CASES = listOf(
    ShotCase(Direction.UP, Facing.RIGHT, velocityX = 10f, velocityY = 0.25f, offsetX = 0.1f, offsetY = -0.1f),
    ShotCase(Direction.UP, Facing.LEFT, velocityX = -10f, velocityY = 0.25f, offsetX = -0.1f, offsetY = -0.1f),
    ShotCase(Direction.DOWN, Facing.RIGHT, velocityX = 10f, velocityY = -0.25f, offsetX = 0.1f, offsetY = 0.1f),
    ShotCase(Direction.DOWN, Facing.LEFT, velocityX = -10f, velocityY = -0.25f, offsetX = -0.1f, offsetY = 0.1f),
    ShotCase(Direction.LEFT, Facing.RIGHT, velocityX = -0.25f, velocityY = 10f, offsetX = 0.1f, offsetY = 0.1f),
    ShotCase(Direction.LEFT, Facing.LEFT, velocityX = -0.25f, velocityY = -10f, offsetX = 0.1f, offsetY = -0.1f),
    ShotCase(Direction.RIGHT, Facing.RIGHT, velocityX = 0.25f, velocityY = 10f, offsetX = -0.1f, offsetY = 0.1f),
    ShotCase(Direction.RIGHT, Facing.LEFT, velocityX = 0.25f, velocityY = -10f, offsetX = -0.1f, offsetY = -0.1f),
)

class MetShotTest : DescribeSpec({

    lateinit var rig: MetRig

    // One world step per tick, so that the bullet has moved exactly one step when the test sees it.
    beforeEach { rig = MetRig(fixedStep = MET_DELTA) }

    afterEach { rig.dispose() }

    /** Puts a Met with the [direction] on a floor on its gravity side, and the player 6 tiles to the side of [facing]. */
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
            Direction.UP, Direction.DOWN -> rig.placePlayer(minX + along, minY)
            Direction.LEFT, Direction.RIGHT -> rig.placePlayer(minX, minY + along)
        }
        return met
    }

    describe("the shot of a Met") {
        for (case in SHOT_CASES) {
            it("flies along the facing and rises off the floor with ${case.direction} gravity and facing ${case.facing}") {
                val met = metOnWall(case.direction, case.facing)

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
                    velocity.x shouldBe (case.velocityX plusOrMinus SHOT_TOLERANCE)
                    velocity.y shouldBe (case.velocityY plusOrMinus SHOT_TOLERANCE)
                }

                // The bullet has moved one world step by the time that the test sees it.
                withClue("spawn offset from the Met center, in tiles") {
                    val offset = bulletCenter.sub(metCenter).scl(1f / MET_PPM).mulAdd(velocity, -MET_DELTA)
                    offset.x shouldBe (case.offsetX plusOrMinus SHOT_TOLERANCE)
                    offset.y shouldBe (case.offsetY plusOrMinus SHOT_TOLERANCE)
                }
            }
        }
    }
})
