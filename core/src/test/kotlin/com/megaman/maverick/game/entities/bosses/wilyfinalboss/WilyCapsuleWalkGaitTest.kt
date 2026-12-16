package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val ROOM = GameRectangle(0f, 0f, 16f * T, 14f * T)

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
            WilyCapsuleWalkGait.floorTopAt(8f * T, grounds) shouldBe T
            WilyCapsuleWalkGait.floorTopAt(5f * T, grounds) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(3.5f * T, grounds) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(12.5f * T, grounds) shouldBe 2f * T
            WilyCapsuleWalkGait.floorTopAt(2.9f * T, grounds) shouldBe T
            WilyCapsuleWalkGait.floorTopAt(13.1f * T, grounds) shouldBe T
        }
    }

    describe("stepTargetX") {
        fun left(otherX: Float, megamanX: Float) = WilyCapsuleWalkGait.stepTargetX(
            otherFootX = otherX * T,
            stepsLeftFoot = true,
            megamanX = megamanX * T,
            room = ROOM
        ) / T

        fun right(otherX: Float, megamanX: Float) = WilyCapsuleWalkGait.stepTargetX(
            otherFootX = otherX * T,
            stepsLeftFoot = false,
            megamanX = megamanX * T,
            room = ROOM
        ) / T

        it("comes down on Mega Man when he is in reach") {
            left(otherX = 10f, megamanX = 5f) shouldBe 5f
            right(otherX = 5f, megamanX = 12f) shouldBe 12f
        }

        it("keeps the feet between the least and the most gap apart, the left foot on the left") {
            left(otherX = 10f, megamanX = 8f) shouldBe 10f - WilyCapsuleWalkGait.MIN_FOOT_GAP
            left(otherX = 12f, megamanX = 2f) shouldBe 12f - WilyCapsuleWalkGait.MAX_FOOT_GAP
            right(otherX = 5f, megamanX = 6f) shouldBe 5f + WilyCapsuleWalkGait.MIN_FOOT_GAP
            right(otherX = 4f, megamanX = 14f) shouldBe 4f + WilyCapsuleWalkGait.MAX_FOOT_GAP
        }

        it("keeps a foot off the wall steps, so a Mega Man there is out of reach") {
            left(otherX = 9f, megamanX = 0.5f) shouldBe WilyCapsuleWalkGait.FOOT_WALL_MARGIN
            right(otherX = 7f, megamanX = 15.5f) shouldBe 16f - WilyCapsuleWalkGait.FOOT_WALL_MARGIN
        }
    }

    describe("startHullX") {
        it("plants both start feet at least the clearance away from Mega Man, inside the walk range") {
            var megamanX = 0f
            while (megamanX <= 16f) {
                for (currentX in listOf(4.5f, 6.5f, 8f, 9.5f, 11.5f)) withClue("Mega Man at $megamanX, hull at $currentX") {
                    val hullX = WilyCapsuleWalkGait.startHullX(
                        megamanX = megamanX * T,
                        currentX = currentX * T,
                        room = ROOM
                    ) / T
                    val half = WilyCapsuleWalkGait.START_FOOT_GAP / 2f
                    hullX - half shouldBeGreaterThanOrEqual WilyCapsuleWalkGait.FOOT_WALL_MARGIN
                    hullX + half shouldBeLessThanOrEqual 16f - WilyCapsuleWalkGait.FOOT_WALL_MARGIN
                    minOf(abs(hullX - half - megamanX), abs(hullX + half - megamanX)) shouldBeGreaterThanOrEqual
                        WilyCapsuleWalkGait.START_FOOT_CLEARANCE
                }
                megamanX += 0.25f
            }
        }

        it("stays at the current x when the start feet are clear of Mega Man there") {
            WilyCapsuleWalkGait.startHullX(megamanX = 8f * T, currentX = 6.5f * T, room = ROOM) shouldBe
                (6.5f * T plusOrMinus 0.001f)
        }
    }
})
