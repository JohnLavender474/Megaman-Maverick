package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

/** Art px, y down: half of the drawn pillar, and the top of the head of a Mega Man who stands on the floor. */
private const val HALF_PILLAR = 23f
private const val STANDING_HEAD_Y = 184f

/** Three times Mega Man's width. */
private const val MIN_LANE = 48f
private const val STANDING_Y = 196f
private const val HIGH_ON_WALL_Y = 80f

class WilyMechElectricAimTest : DescribeSpec({

    fun hitPoint(surface: WilyMechElectricSurface, playerX: Float, playerY: Float) = WilyMechElectricAim.hitPoint(
        surface = surface,
        playerX = playerX,
        playerY = playerY,
        out = Vector2()
    )

    it("turns the pillars in turn: up and across for a player down low, across and down for one high on a wall") {
        for ((playerX, side) in listOf(
            60f to WilyMechElectricSurface.LEFT_WALL,
            200f to WilyMechElectricSurface.RIGHT_WALL
        )) for ((playerY, turn) in listOf(
            STANDING_Y to listOf(WilyMechElectricSurface.FLOOR, side),
            HIGH_ON_WALL_Y to listOf(side, WilyMechElectricSurface.CEILING)
        )) withClue("player at $playerX, $playerY") {
            List(4) {
                WilyMechElectricAim.surface(
                    playerX = playerX,
                    playerY = playerY,
                    orb = it
                )
            } shouldBe turn + turn
        }
    }

    it("puts an upright pillar on the player, and leaves no lane beside it or one of three widths") {
        for (surface in listOf(WilyMechElectricSurface.FLOOR, WilyMechElectricSurface.CEILING))
            for (playerX in WilyMechFistMotion.NEAR_WALL_X.toInt() + 8..WilyMechFistMotion.FAR_WALL_X.toInt() - 8)
                withClue("$surface, player at $playerX") {
                    val x = hitPoint(
                        surface = surface,
                        playerX = playerX.toFloat(),
                        playerY = STANDING_Y
                    ).x
                    Math.abs(x - playerX) shouldBeLessThanOrEqual MIN_LANE / 2f
                    for (lane in listOf(
                        x - HALF_PILLAR - WilyMechFistMotion.NEAR_WALL_X,
                        WilyMechFistMotion.FAR_WALL_X - x - HALF_PILLAR
                    )) (lane == 0f || lane >= MIN_LANE) shouldBe true
                }
    }

    it("puts a pillar across the room over the head of a standing player and under the ceiling") {
        for (surface in listOf(WilyMechElectricSurface.LEFT_WALL, WilyMechElectricSurface.RIGHT_WALL))
            for (playerY in 20..208) withClue("$surface, player at $playerY") {
                val y = hitPoint(
                    surface = surface,
                    playerX = 60f,
                    playerY = playerY.toFloat()
                ).y
                y + HALF_PILLAR shouldBeLessThanOrEqual STANDING_HEAD_Y
                y - HALF_PILLAR shouldBeGreaterThanOrEqual WilyMechElectricAim.CEILING_Y
            }
    }
})
