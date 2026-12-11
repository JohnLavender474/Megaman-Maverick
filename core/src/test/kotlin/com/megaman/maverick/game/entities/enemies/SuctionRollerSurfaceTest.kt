package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Polygon
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GamePolygon
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.CeilingPolygonBlock
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val WALK_SPEED = 2.5f
private const val LATCH_TIME = ConstVals.GAME_CAM_ROTATE_TIME

private fun SuctionRoller.onGround() = body.isSensing(BodySense.FEET_ON_GROUND)

private fun MetRig.landed(roller: SuctionRoller) = ticksUntil(3f) { roller.onGround() }

private fun MetRig.secondsWhile(maxSeconds: Float, condition: () -> Boolean): Float {
    val start = time
    ticksUntil(maxSeconds) { !condition() }
    return time - start
}

private fun TurnedScene.floor(fromX: Float = -12f, toX: Float = 18f) = block(
    localX = fromX,
    localY = -1f,
    width = toX - fromX,
    height = 1f
)

private fun TurnedScene.zoneIfTurned(fromY: Float = -4f) {
    if (direction != Direction.UP) gravityZone(
        localX = -14f,
        localY = fromY,
        width = 34f,
        height = 16f - fromY
    )
}

class SuctionRollerSurfaceTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun scene(direction: Direction = Direction.UP) = TurnedScene(
        rig = rig,
        direction = direction
    )

    describe("gravity UP and frame UP, as on master") {
        it("climbs a wall it faces, steps over the top, falls off the far edge at its walk speed and walks on") {
            val scene = scene()
            scene.floor()
            scene.block(
                localX = 3f,
                localY = 0f,
                width = 1f,
                height = 3f
            )
            scene.player(
                localX = 12f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 0f,
                localCenterY = 0.5f
            )

            rig.ticksUntil(5f) { roller.tiles().y > 3.4f && roller.onGround() }.shouldBeTrue()
            withClue("stands on the wall top") {
                roller.tiles().y shouldBe (3.5f plusOrMinus 0.05f)
                roller.tiles().x shouldBe (3.5f plusOrMinus 0.6f)
                roller.direction shouldBe Direction.UP
            }

            rig.ticksUntil(2f) { !roller.onGround() && roller.tiles().x > 4f }.shouldBeTrue()
            var airTicks = 0
            while (!roller.onGround() && airTicks < 120) {
                withClue("keeps its walk speed in the air") {
                    roller.body.physics.velocity.x shouldBe (WALK_SPEED * MET_PPM plusOrMinus 0.01f)
                }
                rig.tick()
                airTicks++
            }
            roller.onGround().shouldBeTrue()
            roller.tiles().y shouldBe (0.5f plusOrMinus 0.05f)
            val landedX = roller.tiles().x
            rig.ticks(0.4f)
            roller.tiles().x shouldBeGreaterThan landedX + 0.8f
        }

        it("presses into a ceiling at a wall top and holds there") {
            val scene = scene()
            scene.floor()
            scene.block(
                localX = 3f,
                localY = 0f,
                width = 1f,
                height = 6f
            )
            scene.block(
                localX = -3f,
                localY = 2f,
                width = 6f,
                height = 1f
            )
            scene.player(
                localX = 12f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 0f,
                localCenterY = 0.5f
            )

            rig.ticksUntil(3f) { roller.tiles().y > 1.4f }.shouldBeTrue()
            rig.ticks(2f)

            roller.tiles().x shouldBe (2.5f plusOrMinus 0.05f)
            roller.tiles().y shouldBe (1.5f plusOrMinus 0.05f)
            roller.direction shouldBe Direction.UP
            roller.inWallPose().shouldBeTrue()
        }
    }

    describe("the climb top with the player behind") {
        for (direction in Direction.entries) {
            it("turns toward the player and drops beside the wall: $direction") {
                val scene = scene(direction)
                scene.floor()
                scene.block(
                    localX = 3f,
                    localY = 0f,
                    width = 1f,
                    height = 3f
                )
                scene.zoneIfTurned()
                scene.player(
                    localX = 10f,
                    localY = 0f
                )
                val roller = scene.roller(
                    localCenterX = 0f,
                    localCenterY = 1.5f
                )
                rig.landed(roller).shouldBeTrue()
                rig.ticksUntil(3f) { roller.inWallPose() && scene.local(roller).y > 1.6f }.shouldBeTrue()
                scene.player(
                    localX = -10f,
                    localY = 0f
                )

                var maxY = Float.NEGATIVE_INFINITY
                var maxX = Float.NEGATIVE_INFINITY
                var turned = false
                var previousX = 0f
                rig.ticksUntil(3f) {
                    val local = scene.local(roller)
                    maxY = maxOf(
                        a = maxY,
                        b = local.y
                    )
                    maxX = maxOf(
                        a = maxX,
                        b = local.x
                    )
                    if (turned) {
                        withClue("never grabs the wall again") { roller.inWallPose().shouldBeFalse() }
                        withClue("never moves back toward the wall") { local.x shouldBeLessThan previousX + 0.001f }
                    }
                    if (roller.facing == Facing.LEFT) turned = true
                    previousX = local.x
                    turned && roller.onGround()
                }.shouldBeTrue()

                withClue("turns before the side sensor leaves the wall") { maxY shouldBeLessThan 3.25f }
                withClue("never steps onto the wall top") { maxX shouldBeLessThan 2.52f }
                roller.direction shouldBe direction
                scene.local(roller).y shouldBe (0.5f plusOrMinus 0.05f)
                val landedX = scene.local(roller).x
                rig.ticks(0.5f)
                withClue("walks on toward the player") { scene.local(roller).x shouldBeLessThan landedX - 0.8f }
                scene.local(roller).y shouldBe (0.5f plusOrMinus 0.05f)
            }
        }
    }

    describe("a gravity change on a surface") {
        fun walkingRoller(): SuctionRoller {
            val scene = scene()
            scene.floor()
            scene.player(
                localX = -11f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 4f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            rig.ticks(0.2f)
            return roller
        }

        fun latchHolds(roller: SuctionRoller, center: Vector2, direction: Direction, rotation: Float) {
            roller.tiles().dst(center) shouldBeLessThan 0.001f
            roller.direction shouldBe direction
            roller.sprite().rotation shouldBe rotation
        }

        it("world: latches with no motion for GAME_CAM_ROTATE_TIME, then walks on at once") {
            val roller = walkingRoller()
            val center = roller.tiles()
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.key() shouldBe "latch"
            val latched = rig.secondsWhile(2f) {
                if (roller.key() == "latch") latchHolds(
                    roller = roller,
                    center = center,
                    direction = Direction.UP,
                    rotation = 0f
                )
                roller.key() == "latch"
            } + MET_DELTA
            latched shouldBe (LATCH_TIME plusOrMinus 2f * MET_DELTA)
            roller.key() shouldBe "walk"
            rig.tick()
            rig.tick()
            withClue("walks on its floor in the old frame") {
                roller.direction shouldBe Direction.UP
                roller.onGround().shouldBeTrue()
                (center.x - roller.tiles().x) shouldBeGreaterThan 0.03f
                roller.tiles().y shouldBe (0.5f plusOrMinus 0.01f)
            }
        }

        it("zone: latches with no motion for GAME_CAM_ROTATE_TIME, then walks on") {
            val roller = walkingRoller()
            val center = roller.tiles()
            scene().gravityZone(
                localX = -12f,
                localY = -3f,
                width = 30f,
                height = 10f,
                zoneDirection = Direction.LEFT
            )
            rig.ticksUntil(0.1f) { roller.key() == "latch" }.shouldBeTrue()
            val latchCenter = roller.tiles()
            (center.x - latchCenter.x) shouldBeLessThan 0.1f
            val latched = rig.secondsWhile(2f) {
                if (roller.key() == "latch") latchHolds(
                    roller = roller,
                    center = latchCenter,
                    direction = Direction.UP,
                    rotation = 0f
                )
                roller.key() == "latch"
            } + MET_DELTA
            latched shouldBe (LATCH_TIME plusOrMinus 2f * MET_DELTA)
            rig.ticks(0.3f)
            roller.direction shouldBe Direction.UP
            (latchCenter.x - roller.tiles().x) shouldBeGreaterThan 0.5f
        }

        it("latches on a wall in its wall pose, then climbs on") {
            val scene = scene()
            scene.floor()
            scene.block(
                localX = -1f,
                localY = 0f,
                width = 1f,
                height = 8f
            )
            scene.player(
                localX = -11f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 2f,
                localCenterY = 0.5f
            )
            rig.ticksUntil(3f) { roller.inWallPose() && roller.tiles().y > 2f }.shouldBeTrue()
            val center = roller.tiles()
            val rotation = roller.sprite().rotation
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            val wallCenter = roller.tiles()
            (wallCenter.y - center.y) shouldBeLessThan 0.1f
            val latched = rig.secondsWhile(2f) {
                if (roller.key() == "latch") latchHolds(
                    roller = roller,
                    center = wallCenter,
                    direction = Direction.UP,
                    rotation = rotation
                )
                roller.key() == "latch"
            } + MET_DELTA
            latched shouldBe (LATCH_TIME plusOrMinus 2f * MET_DELTA)
            rig.ticks(0.3f)
            roller.inWallPose().shouldBeTrue()
            roller.tiles().y shouldBeGreaterThan wallCenter.y + 0.5f
        }

        it("a second change during the latch restarts it") {
            val roller = walkingRoller()
            rig.gravity.set(Direction.DOWN)
            rig.ticks(0.5f)
            roller.key() shouldBe "latch"
            rig.gravity.set(Direction.LEFT)
            rig.ticks(LATCH_TIME - 0.05f)
            roller.key() shouldBe "latch"
            rig.ticks(0.1f)
            roller.key() shouldBe "walk"
            roller.direction shouldBe Direction.UP
        }
    }

    describe("a gravity change with a camera turn") {
        beforeEach {
            rig.dispose()
            rig = MetRig(rotation = CameraRotation())
        }

        it("latches until the camera turn ends, past GAME_CAM_ROTATE_TIME") {
            val scene = scene()
            scene.floor()
            scene.player(
                localX = -11f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 4f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            rig.ticks(0.2f)
            val center = roller.tiles()
            rig.gravity.set(Direction.DOWN)
            rig.rotation!!.start(
                direction = Direction.DOWN,
                time = 1.5f
            )
            rig.tick()
            val latched = rig.secondsWhile(3f) {
                if (roller.key() == "latch") {
                    roller.tiles().dst(center) shouldBeLessThan 0.001f
                    roller.direction shouldBe Direction.UP
                }
                roller.key() == "latch"
            } + MET_DELTA
            latched shouldBe (1.5f plusOrMinus 3f * MET_DELTA)
            rig.rotation!!.rotating.shouldBeFalse()
            rig.ticks(0.3f)
            (center.x - roller.tiles().x) shouldBeGreaterThan 0.5f
        }

        it("a roller spawned during a turn decides on its first stepped frame") {
            val scene = scene()
            scene.floor()
            scene.player(
                localX = -11f,
                localY = 0f
            )
            rig.gravity.set(Direction.DOWN)
            rig.rotation!!.start(
                direction = Direction.DOWN,
                time = 1f
            )
            rig.tick()
            val onFloor = scene.roller(
                localCenterX = 4f,
                localCenterY = 0.5f
            )
            val inAir = scene.roller(
                localCenterX = 8f,
                localCenterY = 4f
            )
            val floorCenter = onFloor.tiles()
            val airCenter = inAir.tiles()
            while (rig.rotation!!.rotating) {
                onFloor.direction shouldBe Direction.UP
                inAir.direction shouldBe Direction.UP
                onFloor.tiles().dst(floorCenter) shouldBeLessThan 0.001f
                inAir.tiles().dst(airCenter) shouldBeLessThan 0.001f
                rig.tick()
            }
            rig.tick()
            rig.tick()
            withClue("on a surface it latches") {
                onFloor.key() shouldBe "latch"
                onFloor.direction shouldBe Direction.UP
            }
            withClue("in the air it takes the gravity frame") { inAir.direction shouldBe Direction.DOWN }
        }
    }

    describe("a gravity change in the air") {
        fun fallingRoller(): SuctionRoller {
            val scene = scene()
            scene.floor()
            scene.player(
                localX = -11f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 4f,
                localCenterY = 8f
            )
            rig.ticks(0.1f)
            roller.onGround().shouldBeFalse()
            roller.facing shouldBe Facing.LEFT
            return roller
        }

        it("takes a 90 degree turn at once and keeps its facing") {
            val roller = fallingRoller()
            rig.gravity.set(Direction.LEFT)
            rig.tick()
            roller.direction shouldBe Direction.LEFT
            roller.facing shouldBe Facing.LEFT
            roller.key() shouldBe "walk"
        }

        it("takes a 180 degree turn at once, flips its facing and keeps its world direction of travel") {
            val roller = fallingRoller()
            roller.body.physics.velocity.x shouldBeLessThan 0f
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.direction shouldBe Direction.DOWN
            roller.facing shouldBe Facing.RIGHT
            roller.body.physics.velocity.x shouldBe (-WALK_SPEED * MET_PPM plusOrMinus 0.01f)
        }
    }

    describe("the edge of a held surface") {
        it("frame not the gravity: pivots round both corners of a 1-tile-thick platform end, same facing, no fall") {
            val scene = scene()
            scene.block(
                localX = -6f,
                localY = -1f,
                width = 9f,
                height = 1f
            )
            rig.standPlayer(
                x = 2.6f,
                y = -5f
            )
            val roller = scene.roller(
                localCenterX = -3f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            roller.facing shouldBe Facing.RIGHT
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.key() shouldBe "latch"
            rig.ticksUntil(2f) { roller.key() == "walk" }.shouldBeTrue()

            val frames = ArrayList<Direction>()
            frames.add(roller.direction)
            var ticksSinceTurn = -1
            rig.ticksUntil(4f) {
                if (roller.direction != frames.last()) {
                    frames.add(roller.direction)
                    withClue("keeps its facing round the corner") { roller.facing shouldBe Facing.RIGHT }
                    ticksSinceTurn = 0
                } else if (ticksSinceTurn >= 0) ticksSinceTurn++
                if (ticksSinceTurn == 2) withClue("feet on the new face") { roller.onGround().shouldBeTrue() }
                withClue("counts no wall after a frame turn") { roller.inWallPose().shouldBeFalse() }
                val center = roller.tiles()
                val dx = maxOf(
                    a = -6f - center.x,
                    b = 0f,
                    c = center.x - 3f
                )
                val dy = maxOf(
                    a = -1f - center.y,
                    b = 0f,
                    c = center.y
                )
                withClue("never leaves the platform") { (dx * dx + dy * dy) shouldBeLessThan 0.56f * 0.56f }
                frames.size == 3 && ticksSinceTurn == 6
            }.shouldBeTrue()
            frames shouldBe listOf(Direction.UP, Direction.RIGHT, Direction.DOWN)
            roller.tiles().x shouldBe (2.7f plusOrMinus 0.35f)
            roller.tiles().y shouldBe (-1.5f plusOrMinus 0.05f)
        }

        for (direction in Direction.entries) {
            it("frame equal to the gravity: walks off and falls: $direction") {
                val scene = scene(direction)
                scene.block(
                    localX = -6f,
                    localY = -1f,
                    width = 9f,
                    height = 1f
                )
                scene.block(
                    localX = -12f,
                    localY = -7f,
                    width = 30f,
                    height = 1f
                )
                scene.zoneIfTurned(fromY = -10f)
                scene.player(
                    localX = 12f,
                    localY = -6f
                )
                val roller = scene.roller(
                    localCenterX = -3f,
                    localCenterY = 1.5f
                )
                rig.landed(roller).shouldBeTrue()
                rig.ticksUntil(4f) { scene.local(roller).y < -1f }.shouldBeTrue()
                roller.direction shouldBe direction
                roller.inWallPose().shouldBeFalse()
                rig.ticksUntil(2f) { roller.onGround() }.shouldBeTrue()
                scene.local(roller).y shouldBe (-5.5f plusOrMinus 0.05f)
            }
        }

        it("an outer corner with its round-the-corner space blocked: walks off, then lets go to the gravity frame") {
            val scene = scene()
            scene.block(
                localX = -6f,
                localY = -1f,
                width = 9f,
                height = 1f
            )
            scene.block(
                localX = 3.3f,
                localY = -0.45f,
                width = 1f,
                height = 0.15f
            )
            rig.standPlayer(
                x = 10f,
                y = -5f
            )
            val roller = scene.roller(
                localCenterX = -3f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.key() shouldBe "latch"
            rig.ticksUntil(2f) { roller.key() == "walk" }.shouldBeTrue()

            var turnedRoundCorner = false
            rig.ticksUntil(4f) {
                if (roller.direction == Direction.RIGHT) turnedRoundCorner = true
                roller.direction == Direction.DOWN
            }.shouldBeTrue()
            withClue("never turns round the corner") { turnedRoundCorner.shouldBeFalse() }
            roller.tiles().x shouldBeGreaterThan 3f
            roller.facing shouldBe Facing.LEFT
            rig.tick()
            roller.body.physics.velocity.x shouldBeGreaterThan 0f
        }
    }

    describe("a blocked climb") {
        for (direction in listOf(Direction.LEFT, Direction.DOWN, Direction.RIGHT)) {
            it("not UP/UP: turns onto the ceiling face, same facing, flush, never stuck: $direction") {
                val scene = scene(direction)
                scene.floor()
                scene.block(
                    localX = 3f,
                    localY = 0f,
                    width = 1f,
                    height = 8f
                )
                scene.block(
                    localX = -6f,
                    localY = 3f,
                    width = 9f,
                    height = 1f
                )
                scene.zoneIfTurned()
                scene.player(
                    localX = 10f,
                    localY = 0f
                )
                val roller = scene.roller(
                    localCenterX = 0f,
                    localCenterY = 1.5f
                )
                rig.landed(roller).shouldBeTrue()
                rig.ticksUntil(3f) { roller.inWallPose() && scene.local(roller).y > 1.2f }.shouldBeTrue()
                scene.player(
                    localX = -10f,
                    localY = 0f
                )

                val ceilingFrame = scene.toWorld(Direction.DOWN)
                rig.tick()
                var previous = scene.local(roller)
                var ticksAfter = -1
                rig.tick()
                rig.ticksUntil(3f) {
                    val local = scene.local(roller)
                    withClue("moves on every frame") { local.dst(previous) shouldBeGreaterThan 0.005f }
                    previous = local
                    if (ticksAfter < 0 && roller.direction == ceilingFrame) {
                        ticksAfter = 0
                        withClue("keeps its facing") { roller.facing shouldBe Facing.RIGHT }
                        withClue("flush with the ceiling") { local.y shouldBe (2.5f plusOrMinus 0.02f) }
                    } else if (ticksAfter >= 0) ticksAfter++
                    ticksAfter == 8
                }.shouldBeTrue()
                roller.direction shouldBe ceilingFrame
                roller.onGround().shouldBeTrue()
            }
        }

        it("a CEILING ceiling in frame UP under gravity DOWN: presses, then lets go keeping its facing") {
            val scene = scene()
            scene.floor()
            scene.block(
                localX = 3f,
                localY = 0f,
                width = 1f,
                height = 8f
            )
            scene.block(
                localX = -6f,
                localY = 9f,
                width = 9f,
                height = 1f
            )
            val polygon = Polygon(floatArrayOf(0f, 0f, 3f * MET_PPM, 0f, 4f * MET_PPM, MET_PPM, -MET_PPM, MET_PPM))
            polygon.setPosition(0f, 3f * MET_PPM)
            CeilingPolygonBlock(rig.services).spawn(
                props(
                    ConstKeys.POLYGON pairTo GamePolygon(polygon),
                    ConstKeys.ID pairTo 7
                )
            )
            scene.player(
                localX = 10f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 0f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            roller.direction = Direction.DOWN
            rig.ticksUntil(2f) { roller.key() == "walk" }.shouldBeTrue()
            rig.ticksUntil(3f) { roller.inWallPose() }.shouldBeTrue()
            rig.ticksUntil(3f) { roller.direction == Direction.DOWN }.shouldBeTrue()
            withClue("pressed under the ceiling first") { roller.tiles().y shouldBe (2.5f plusOrMinus 0.1f) }
            roller.facing shouldBe Facing.RIGHT
        }
    }

    describe("the watchdog") {
        fun abstractWallScene(direction: Direction, playerX: Float): Pair<TurnedScene, SuctionRoller> {
            val scene = scene(direction)
            scene.floor()
            scene.abstractBlock(
                localX = 3f,
                localY = 0f,
                width = 1f,
                height = 3f
            )
            scene.zoneIfTurned()
            scene.player(
                localX = playerX,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 0f,
                localCenterY = 1.5f
            )
            rig.landed(roller).shouldBeTrue()
            return scene to roller
        }

        fun MetRig.stallStart(scene: TurnedScene, roller: SuctionRoller): Boolean {
            var previous = scene.local(roller).x
            return ticksUntil(3f) {
                val x = scene.local(roller).x
                val still = abs(x - previous) < 0.001f && x > 2f
                previous = x
                still
            }
        }

        it("frame equal to the gravity: turns round after 0.25 s with no motion") {
            val (scene, roller) = abstractWallScene(
                direction = Direction.LEFT,
                playerX = 10f
            )
            roller.facing shouldBe Facing.RIGHT
            rig.stallStart(
                scene = scene,
                roller = roller
            ).shouldBeTrue()
            val stalled = rig.secondsWhile(1f) { roller.facing == Facing.RIGHT }
            stalled shouldBe (0.22f plusOrMinus 0.06f)
            roller.direction shouldBe Direction.LEFT
        }

        it("frame not the gravity: lets go after 0.25 s with no motion") {
            val (scene, roller) = abstractWallScene(
                direction = Direction.UP,
                playerX = 10f
            )
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.key() shouldBe "latch"
            rig.ticksUntil(2f) { roller.key() == "walk" }.shouldBeTrue()
            rig.stallStart(
                scene = scene,
                roller = roller
            ).shouldBeTrue()
            val stalled = rig.secondsWhile(1f) { roller.direction == Direction.UP }
            stalled shouldBe (0.22f plusOrMinus 0.06f)
            roller.direction shouldBe Direction.DOWN
            roller.facing shouldBe Facing.LEFT
        }

        it("gravity UP, frame UP: presses on") {
            val (scene, roller) = abstractWallScene(
                direction = Direction.UP,
                playerX = 10f
            )
            rig.stallStart(
                scene = scene,
                roller = roller
            ).shouldBeTrue()
            val x = scene.local(roller).x
            rig.ticks(1.5f)
            roller.facing shouldBe Facing.RIGHT
            roller.direction shouldBe Direction.UP
            scene.local(roller).x shouldBe (x plusOrMinus 0.01f)
        }

        it("frozen: holds its surface") {
            val (_, roller) = abstractWallScene(
                direction = Direction.UP,
                playerX = 10f
            )
            rig.gravity.set(Direction.DOWN)
            rig.tick()
            roller.key() shouldBe "latch"
            rig.ticksUntil(2f) { roller.key() == "walk" }.shouldBeTrue()
            roller.frozen = true
            val center = roller.tiles()
            rig.ticks(0.5f)
            roller.direction shouldBe Direction.UP
            roller.tiles().dst(center) shouldBeLessThan 0.01f
        }
    }

    describe("a frame with no step") {
        it("changes nothing") {
            val scene = scene()
            scene.floor()
            scene.player(
                localX = -11f,
                localY = 0f
            )
            val roller = scene.roller(
                localCenterX = 4f,
                localCenterY = 0.5f
            )
            rig.landed(roller).shouldBeTrue()
            rig.tick()
            val serial = roller.body.stepSerial
            val center = roller.tiles()
            val facing = roller.facing
            val key = roller.key()
            repeat(4) { rig.engine.update(0.0005f) }
            roller.body.stepSerial shouldBe serial
            roller.tiles().dst(center) shouldBeLessThan 0.0001f
            roller.facing shouldBe facing
            roller.key() shouldBe key
            roller.direction shouldBe Direction.UP
        }
    }

    describe("stale senses") {
        it("a frame turn in the contact phase marks that step's senses stale: no decision reads them") {
            rig.dispose()
            rig = MetRig(fixedStep = MET_DELTA)
            val scene = scene()
            scene.block(
                localX = -10f,
                localY = -1f,
                width = 20f,
                height = 1f
            )
            scene.gravityZone(
                localX = -10f,
                localY = -0.5f,
                width = 20f,
                height = 0.53f,
                zoneDirection = Direction.LEFT
            )
            scene.block(
                localX = 7f,
                localY = -6f,
                width = 3f,
                height = 1f
            )
            rig.standPlayer(
                x = 8f,
                y = -5f
            )
            val roller = scene.roller(
                localCenterX = 0f,
                localCenterY = 4.5f
            )
            roller.facing shouldBe Facing.RIGHT
            rig.ticksUntil(2f) { roller.direction != Direction.UP }.shouldBeTrue()
            withClue("the zone turns the frame in the step that lands on the floor") {
                roller.direction shouldBe Direction.LEFT
                roller.onGround().shouldBeTrue()
            }
            withClue("the landing step's feet would make it walk the new frame and face the player below") {
                repeat(10) {
                    roller.facing shouldBe Facing.RIGHT
                    rig.tick()
                }
            }
        }
    }
})
