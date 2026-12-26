package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class WilyMechSortieTest : DescribeSpec({

    val room = GameRectangle(
        x = 100f * T,
        y = 20f * T,
        width = 16f * T,
        height = 14f * T
    )
    val dock = Vector2(108f * T, 30f * T)

    fun at(time: Float, fliesLeft: Boolean) = WilyMechSortie.center(
        time = time,
        room = room,
        dock = dock,
        fliesLeft = fliesLeft,
        out = Vector2()
    )

    for (fliesLeft in listOf(true, false)) describe("a sortie to the ${if (fliesLeft) "left" else "right"}") {
        val times = generateSequence(0f) { it + STEP }.takeWhile { it <= WilyMechSortie.DURATION }.toList()

        it("shakes on the dock as its tell and ends on the dock") {
            times.filter { it < WilyMechSortie.SHAKE_DUR }.forEach { time ->
                val center = at(
                    time = time,
                    fliesLeft = fliesLeft
                )
                center.x shouldBe (dock.x plusOrMinus 0.25f * T)
                center.y shouldBe dock.y
            }
            val end = at(
                time = WilyMechSortie.DURATION,
                fliesLeft = fliesLeft
            )
            end.x shouldBe (dock.x plusOrMinus 0.01f)
            end.y shouldBe (dock.y plusOrMinus 0.01f)
        }

        it("stays in its own half of the room and swings down to 5 tiles over the floor row, no lower") {
            val flight = times.filter { it >= WilyMechSortie.SHAKE_DUR }.map { time ->
                at(
                    time = time,
                    fliesLeft = fliesLeft
                )
            }
            flight.all { if (fliesLeft) it.x <= dock.x + 0.01f else it.x >= dock.x - 0.01f } shouldBe true
            flight.minOf { it.y } shouldBe (room.getY() + 5f * T plusOrMinus 0.1f * T)
        }

        it("moves without a jump: no step between two ticks is longer than half a tile") {
            times.zipWithNext { before, after ->
                val step = at(
                    time = before,
                    fliesLeft = fliesLeft
                ).dst(
                    at(
                        time = after,
                        fliesLeft = fliesLeft
                    )
                )
                (step < 0.5f * T) shouldBe true
            }
        }
    }
})
