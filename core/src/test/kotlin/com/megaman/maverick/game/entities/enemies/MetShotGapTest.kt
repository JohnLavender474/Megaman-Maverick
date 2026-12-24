package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.entities.utils.GravityFrame
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val POP_UP = 0.5f
private const val SHOT_HEIGHT = 0.5f
private const val PLAYER_DISTANCE = 5f

class MetShotGapTest : DescribeSpec({

    lateinit var rig: MetRig

    afterEach { rig.dispose() }

    fun toWorld(direction: Direction, x: Float, y: Float, width: Float, height: Float): GameRectangle {
        val local = GameRectangle(
            x = x * MET_PPM,
            y = y * MET_PPM,
            width = width * MET_PPM,
            height = height * MET_PPM
        )
        return GravityFrame.toWorld(
            direction = direction,
            local = local,
            out = GameRectangle()
        )
    }

    fun metWithGravity(direction: Direction): Met {
        rig = MetRig(cameraTiles = 400f)
        val floor = toWorld(
            direction = direction,
            x = -40f,
            y = -1f,
            width = 80f,
            height = 1f
        )
        rig.block(
            x = floor.getX() / MET_PPM,
            y = floor.getY() / MET_PPM,
            width = floor.getWidth() / MET_PPM,
            height = floor.getHeight() / MET_PPM
        )
        val met = rig.met(
            x = 0f,
            y = 0f
        )
        met.direction = direction
        met.body.set(
            toWorld(
                direction = direction,
                x = -0.5f,
                y = 0f,
                width = 1f,
                height = 1f
            )
        )
        return met
    }

    /** [gap] is from the height of the shot to the nearest edge of the player: above it when positive. */
    fun placePlayerOffLine(direction: Direction, x: Float, gap: Float) {
        val body = rig.playerBody
        val onSide = direction == Direction.LEFT || direction == Direction.RIGHT
        val width = (if (onSide) body.getHeight() else body.getWidth()) / MET_PPM
        val height = (if (onSide) body.getWidth() else body.getHeight()) / MET_PPM
        val bounds = toWorld(
            direction = direction,
            x = x - width / 2f,
            y = SHOT_HEIGHT + if (gap > 0f) gap else gap - height,
            width = width,
            height = height
        )
        body.setX(bounds.getX())
        body.setY(bounds.getY())
    }

    fun checkPopUp(direction: Direction, x: Float, gap: Float, shots: Int) {
        val met = metWithGravity(direction)
        placePlayerOffLine(
            direction = direction,
            x = x,
            gap = gap
        )
        withClue("x=$x gap=$gap") {
            rig.ticksUntil(3f) { met.key() == "PopUp" } shouldBe true
            rig.ticksWhile(
                met = met,
                key = "PopUp",
                maxSeconds = 2f
            ) shouldBe (POP_UP plusOrMinus 1.5f * MET_DELTA)
            rig.bulletsOf(met) shouldBe shots
        }
    }

    describe("the pop-up of a Met lasts 0.5 s and shoots only at a player at most 4 tiles from the shot line") {
        for (direction in Direction.entries) for (x in listOf(-PLAYER_DISTANCE, PLAYER_DISTANCE)) {
            listOf(3.8f to 1, 4.2f to 0, -3.8f to 1, -4.2f to 0).forEach { (gap, shots) ->
                it("with gravity $direction, a player $x to the side and a gap of $gap: $shots shots") {
                    checkPopUp(
                        direction = direction,
                        x = x,
                        gap = gap,
                        shots = shots
                    )
                }
            }
        }
    }
})
