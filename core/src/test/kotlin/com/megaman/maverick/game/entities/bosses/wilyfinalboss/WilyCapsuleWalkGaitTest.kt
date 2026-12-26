package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val ROOM = GameRectangle(
    x = 0f,
    y = 0f,
    width = 16f * T,
    height = 14f * T
)

/** The grounds of `wily_room`: the floor, two 1-tile bumps and two 2-tile steps at the walls. */
private fun wilyRoomGrounds(): Array<GameRectangle> = gdxArrayOf(
    GameRectangle(-4f * T, -4f * T, 24f * T, 5f * T),
    GameRectangle(4f * T, T, 2f * T, T),
    GameRectangle(10f * T, T, 2f * T, T),
    GameRectangle(0f, T, T, 2f * T),
    GameRectangle(15f * T, T, T, 2f * T)
)

class WilyCapsuleWalkGaitTest : DescribeSpec({

    val grounds = wilyRoomGrounds()

    describe("floors") {
        it("walks the hull over the lowest floor") {
            WilyCapsuleWalkGait.baseFloorY(grounds) shouldBe T
        }

        it("plants a foot on the highest ground under its sole: a bump, else the floor") {
            WilyCapsuleWalkGait.floorTopAt(
                x = 8f * T,
                grounds = grounds
            ) shouldBe T
            WilyCapsuleWalkGait.floorTopAt(
                x = 5f * T,
                grounds = grounds
            ) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(
                x = 3.5f * T,
                grounds = grounds
            ) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(
                x = 12.5f * T,
                grounds = grounds
            ) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(
                x = 2.9f * T,
                grounds = grounds
            ) shouldBe T
            WilyCapsuleWalkGait.floorTopAt(
                x = 13.1f * T,
                grounds = grounds
            ) shouldBe T
        }
    }

    describe("the stamp of an attack") {
        fun megaman(x: Float, feet: Float) = GameRectangle(
            x = (x - 0.5f) * T,
            y = feet * T,
            width = T,
            height = 1.5f * T
        )

        fun floorFoot(x: Float) = WilyCapsuleWalkSpot().also { foot -> foot.plant.set(x * T, 2f * T) }

        fun stamp(leftFoot: Boolean, otherX: Float, megaman: GameRectangle): WilyCapsuleWalkSpot {
            val out = WilyCapsuleWalkSpot()
            WilyCapsuleWalkGait.stampSpot(
                leftFoot = leftFoot,
                other = floorFoot(otherX),
                megaman = megaman,
                grounds = grounds,
                room = ROOM,
                out = out
            )
            return out
        }

        it("comes down on Mega Man when he is in reach, with its sole on his floor, after a hang over his head") {
            val spot = stamp(
                leftFoot = false,
                otherX = 4f,
                megaman = megaman(
                    x = 8f,
                    feet = 1f
                )
            )
            spot.onWall shouldBe false
            spot.plant.x shouldBe 8f * T
            spot.plant.y shouldBe (1f + WilyCapsuleWalkGait.PLANT_HEIGHT) * T
            spot.hang.x shouldBe 8f * T
            spot.hang.y shouldBe (1f + WilyCapsuleWalkGait.HANG_HEIGHT) * T
        }

        it("keeps two floor feet between the least and the most gap apart, the left foot on the left") {
            stamp(
                leftFoot = true,
                otherX = 8f,
                megaman = megaman(
                    x = 8f,
                    feet = 1f
                )
            ).plant.x shouldBe (8f - WilyCapsuleWalkGait.MIN_FOOT_GAP) * T
            stamp(
                leftFoot = false,
                otherX = 4f,
                megaman = megaman(
                    x = 14f,
                    feet = 1f
                )
            ).plant.x shouldBe (4f + WilyCapsuleWalkGait.MAX_FOOT_GAP) * T
        }

        it("lands beside a bump, not on it, when Mega Man stands on the floor next to it") {
            val spot = stamp(
                leftFoot = false,
                otherX = 2f,
                megaman = megaman(
                    x = 6.6f,
                    feet = 1f
                )
            )
            spot.plant.x shouldBe 7f * T
            spot.plant.y shouldBe (1f + WilyCapsuleWalkGait.PLANT_HEIGHT) * T
        }

        for (leftWall in listOf(true, false)) {
            val wall = if (leftWall) "left" else "right"

            it("goes to the $wall wall at Mega Man's height when he stands on the wall step or is on the wall") {
                val x = if (leftWall) 0.75f else 15.25f
                for (feet in listOf(3f, 3.5f, 8f)) withClue("feet at $feet") {
                    val spot = stamp(
                        leftFoot = leftWall,
                        otherX = 8f,
                        megaman = megaman(
                            x = x,
                            feet = feet
                        )
                    )
                    spot.direction shouldBe Vector2(if (leftWall) -1f else 1f, 0f)
                    val height = (feet + 0.75f - 1f)
                        .coerceIn(WilyCapsuleWalkGait.WALL_MIN_HEIGHT, WilyCapsuleWalkGait.WALL_MAX_HEIGHT)
                    spot.plant.y shouldBe (1f + height) * T
                    spot.hang.y shouldBe spot.plant.y
                }
            }

            it("only sends the $wall claw to the $wall wall") {
                val spot = stamp(
                    leftFoot = !leftWall,
                    otherX = 8f,
                    megaman = megaman(
                        x = if (leftWall) 0.75f else 15.25f,
                        feet = 3f
                    )
                )
                spot.onWall shouldBe false
            }
        }
    }

    describe("a back-off") {
        it("holds the far wall with that wall's claw and keeps the floor foot clear of Mega Man") {
            for (toLeftWall in listOf(true, false)) for (step in 4..60) withClue("to the left $toLeftWall, step $step") {
                val megamanX = step * 0.25f
                val megaman = GameRectangle(
                    x = (megamanX - 0.5f) * T,
                    y = T,
                    width = T,
                    height = 1.5f * T
                )
                val left = WilyCapsuleWalkSpot()
                val right = WilyCapsuleWalkSpot()
                listOf(true to left, false to right).forEach { (leftFoot, out) ->
                    WilyCapsuleWalkGait.backOffSpot(
                        leftFoot = leftFoot,
                        toLeftWall = toLeftWall,
                        megaman = megaman,
                        grounds = grounds,
                        room = ROOM,
                        out = out
                    )
                }
                left.onWall shouldBe toLeftWall
                right.onWall shouldBe !toLeftWall
                val megamanIsFar = if (toLeftWall) megamanX >= 8f else megamanX <= 8f
                if (megamanIsFar) {
                    val floorFoot = if (toLeftWall) right else left
                    abs(floorFoot.plant.x / T - megamanX) shouldBeGreaterThanOrEqual WilyCapsuleWalkGait.BACK_OFF_CLEARANCE
                }
            }
        }
    }
})
