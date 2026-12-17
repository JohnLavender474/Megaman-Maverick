package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.IFixtureType
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val SQUAT = 1f
private const val RAISED = 1.375f
private const val HIT_WIDTH = 0.75f
private const val TOLERANCE = 0.01f

/** A 16x14 view: the player on a platform that the roller cannot reach. */
private val UNREACHABLE_PLATFORM = List(7) { "................" } + listOf(
    "......1.........",
    "......##........",
    "......##........",
    "................",
    "................",
    "..R.............",
    "################"
)

private val WALK_HEIGHTS = floatArrayOf(SQUAT, SQUAT, RAISED, RAISED, RAISED)
private val HIT_TYPES = arrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE)

/** The active fixtures of [type], in the order the roller added them: the eye first, then the cups. */
private fun activeShapes(roller: SuctionRoller, type: IFixtureType): List<GameRectangle> {
    val shapes = ArrayList<GameRectangle>()
    roller.body.forEachFixture {
        if (it.getType() == type && it.isActive()) shapes.add(it.getShape() as GameRectangle)
    }
    return shapes
}

/** The [index]th active fixture's rectangle in [scene]'s local frame, in tiles from the roller's center. */
private fun area(scene: TurnedScene, roller: SuctionRoller, type: IFixtureType, index: Int = 0): GameRectangle {
    val bounds = activeShapes(
        roller = roller,
        type = type
    )[index]
    val center = scene.local(roller)
    val a = scene.toLocal(Vector2(bounds.getX(), bounds.getY()).scl(1f / MET_PPM)).sub(center)
    val b = scene.toLocal(Vector2(bounds.getMaxX(), bounds.getMaxY()).scl(1f / MET_PPM)).sub(center)
    return GameRectangle(
        x = minOf(
            a = a.x,
            b = b.x
        ),
        y = minOf(
            a = a.y,
            b = b.y
        ),
        width = maxOf(
            a = a.x,
            b = b.x
        ) - minOf(
            a = a.x,
            b = b.x
        ),
        height = maxOf(
            a = a.y,
            b = b.y
        ) - minOf(
            a = a.y,
            b = b.y
        )
    )
}

private infix fun GameRectangle.shouldCover(expected: GameRectangle) {
    getX() shouldBe (expected.getX() plusOrMinus TOLERANCE)
    getY() shouldBe (expected.getY() plusOrMinus TOLERANCE)
    getWidth() shouldBe (expected.getWidth() plusOrMinus TOLERANCE)
    getHeight() shouldBe (expected.getHeight() plusOrMinus TOLERANCE)
}

private fun floorArea(height: Float) = GameRectangle(
    x = -HIT_WIDTH / 2f,
    y = -0.5f,
    width = HIT_WIDTH,
    height = height
)

private fun wallArea(facing: Facing, height: Float) = GameRectangle(
    x = if (facing == Facing.RIGHT) 0.5f - height else -0.5f,
    y = -HIT_WIDTH / 2f,
    width = height,
    height = HIT_WIDTH
)

/** The flat cups of a squat frame, as drawn against the surface below the roller. */
private val FLOOR_CUPS = GameRectangle(
    x = -0.9375f,
    y = -0.5f,
    width = 1.875f,
    height = 0.3125f
)

private fun wallCups(facing: Facing) = GameRectangle(
    x = if (facing == Facing.RIGHT) 0.1875f else -0.5f,
    y = -0.9375f,
    width = 0.3125f,
    height = 1.875f
)

private fun checkCups(scene: TurnedScene, roller: SuctionRoller, expected: List<GameRectangle>) {
    for (type in HIT_TYPES) withClue("$type") {
        activeShapes(
            roller = roller,
            type = type
        ).size shouldBe 1 + expected.size
        for ((i, cup) in expected.withIndex()) area(
            scene = scene,
            roller = roller,
            type = type,
            index = 1 + i
        ) shouldCover cup
    }
}

/** Shows [frame] of the walk and checks its cups against [expected]. */
private fun MetRig.checkWalkCups(scene: TurnedScene, roller: SuctionRoller, frame: Int, expected: List<GameRectangle>) {
    roller.animator().animations["walk"].setIndex(frame)
    tick()
    withClue("walk frame $frame") {
        checkCups(
            scene = scene,
            roller = roller,
            expected = expected
        )
    }
}

private fun MetRig.checkWalkFrames(scene: TurnedScene, roller: SuctionRoller, expected: (Float) -> GameRectangle) {
    roller.animate(0f)
    for (frame in WALK_HEIGHTS.indices) {
        roller.animator().animations["walk"].setIndex(frame)
        tick()
        for (type in HIT_TYPES) withClue("frame $frame, $type") {
            area(
                scene = scene,
                roller = roller,
                type = type
            ) shouldCover expected(WALK_HEIGHTS[frame])
        }
    }
}

class SuctionRollerHitAreaTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun scene(direction: Direction) = TurnedScene(
        rig = rig,
        direction = direction
    ).also {
        it.block(
            localX = -12f,
            localY = -1f,
            width = 30f,
            height = 1f
        )
        if (direction != Direction.UP) it.gravityZone(
            localX = -14f,
            localY = -4f,
            width = 34f,
            height = 20f
        )
    }

    describe("the damager and damageable areas cover the drawn eye and cups") {
        for (direction in Direction.entries) {
            it("on a floor with gravity $direction") {
                val scene = scene(direction)
                scene.player(
                    localX = 12f,
                    localY = 0f
                )
                val roller = scene.roller(
                    localCenterX = 0.5f,
                    localCenterY = 1.5f
                )
                rig.ticksUntil(3f) { roller.body.isSensing(BodySense.FEET_ON_GROUND) }.shouldBeTrue()

                rig.checkWalkFrames(
                    scene = scene,
                    roller = roller,
                    expected = ::floorArea
                )

                roller.facing shouldBe Facing.RIGHT
                rig.checkWalkCups(
                    scene = scene,
                    roller = roller,
                    frame = 0,
                    expected = listOf(FLOOR_CUPS)
                )
                rig.checkWalkCups(
                    scene = scene,
                    roller = roller,
                    frame = 2,
                    expected = listOf(
                        GameRectangle(
                            x = -0.25f,
                            y = -0.5f,
                            width = 1f,
                            height = 0.3125f
                        ),
                        GameRectangle(
                            x = -0.8125f,
                            y = 0.3125f,
                            width = 0.375f,
                            height = 1.0625f
                        )
                    )
                )
            }

            for (facing in Facing.entries) it("out from the wall it climbs facing $facing, gravity $direction") {
                val side = if (facing == Facing.RIGHT) 1f else -1f
                val scene = scene(direction)
                scene.block(
                    localX = if (facing == Facing.RIGHT) 3f else -4f,
                    localY = 0f,
                    width = 1f,
                    height = 12f
                )
                scene.player(
                    localX = side * 12f,
                    localY = 0f
                )
                val roller = scene.roller(
                    localCenterX = side * 1.5f,
                    localCenterY = 1.5f
                )
                rig.ticksUntil(4f) { roller.inWallPose() && scene.local(roller).y > 1.5f }.shouldBeTrue()

                rig.checkWalkFrames(
                    scene = scene,
                    roller = roller
                ) {
                    wallArea(
                        facing = facing,
                        height = it
                    )
                }

                rig.checkWalkCups(
                    scene = scene,
                    roller = roller,
                    frame = 0,
                    expected = listOf(wallCups(facing))
                )
            }
        }

        it("through the plant that starts a stare") {
            val scene = scene(Direction.UP)
            val map = RollerMap(
                scene = scene,
                rows = UNREACHABLE_PLATFORM
            )
            rig.camera.viewportWidth = map.width * MET_PPM
            rig.camera.viewportHeight = map.height * MET_PPM
            rig.lookAt(
                x = map.width / 2f,
                y = map.height / 2f
            )
            val (playerX, playerY) = map.find('1')
            rig.standPlayer(
                x = playerX.toFloat(),
                y = playerY.toFloat()
            )
            val (rollerX, rollerY) = map.find('R')
            val roller = scene.roller(
                localCenterX = rollerX + 0.5f,
                localCenterY = rollerY + 0.5f
            )
            roller.animate(0f)
            rig.ticksUntil(8f) {
                if (roller.key() == "walk") roller.animator().animations["walk"].setIndex(3)
                roller.animate(0f)
                roller.animator().currentKey == "plant_cup_top"
            }.shouldBeTrue()

            for ((frame, height) in floatArrayOf(RAISED, 1.25f, SQUAT, SQUAT).withIndex()) {
                roller.animator().animations["plant_cup_top"].setIndex(frame)
                rig.tick()
                withClue("plant frame $frame") {
                    area(
                        scene = scene,
                        roller = roller,
                        type = FixtureType.DAMAGER
                    ) shouldCover floorArea(height)
                }
            }
        }
    }
})
