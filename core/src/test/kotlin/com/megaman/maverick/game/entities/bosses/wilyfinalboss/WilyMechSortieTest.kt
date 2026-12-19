package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class WilyMechSortieTest : DescribeSpec({

    val room = GameRectangle(100f * T, 20f * T, 16f * T, 14f * T)
    val dock = Vector2(108f * T, 30f * T)

    fun at(time: Float) = WilyMechSortie.center(
        time = time,
        room = room,
        dock = dock,
        out = Vector2()
    )

    describe("the sortie") {
        it("starts and ends on the dock") {
            at(0f) shouldBe dock
            val end = at(WilyMechSortie.DURATION)
            end.x shouldBe (dock.x plusOrMinus 0.01f)
            end.y shouldBe (dock.y plusOrMinus 0.01f)
        }

        it("sweeps a U from its left end down to its bottom at the room's center, 5 tiles up, to its right end") {
            val left = at(WilyMechSortie.DETACH_DUR)
            left.x shouldBe (103f * T plusOrMinus 0.01f)
            left.y shouldBe (28f * T plusOrMinus 0.01f)
            val bottom = at(WilyMechSortie.DETACH_DUR + WilyMechSortie.SWEEP_DUR / 2f)
            bottom.x shouldBe (108f * T plusOrMinus 0.01f)
            bottom.y shouldBe (25f * T plusOrMinus 0.01f)
            val right = at(WilyMechSortie.DETACH_DUR + WilyMechSortie.SWEEP_DUR - 1e-4f)
            right.x shouldBe (113f * T plusOrMinus 0.5f)
            right.y shouldBe (28f * T plusOrMinus 0.5f)
        }

        it("moves without a jump: no step between two ticks is longer than half a tile") {
            var last = at(0f)
            var time = 0f
            while (time < WilyMechSortie.DURATION) {
                time += STEP
                val next = at(time)
                (next.dst(last) < 0.5f * T) shouldBe true
                last = next
            }
        }
    }
})
