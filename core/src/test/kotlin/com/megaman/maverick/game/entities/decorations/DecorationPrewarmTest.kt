package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.random.SeededRandom
import com.megaman.maverick.game.levels.LevelState
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class DecorationPrewarmTest : DescribeSpec({

    describe("prewarmAges") {

        it("walks the emitter delays back from now, each age under the fill time") {
            val out = FloatArray(64)

            val count = prewarmAges(
                fillTime = 4f,
                budget = 64,
                minDelay = 0.5f,
                maxDelay = 0.75f,
                random = SeededRandom(7L),
                out = out
            )

            (count in 6..8) shouldBe true
            (out[0] >= 0f && out[0] < 0.75f) shouldBe true
            for (index in 1 until count) {
                val gap = out[index] - out[index - 1]
                (gap >= 0.5f && gap <= 0.75f) shouldBe true
            }
            (out[count - 1] < 4f) shouldBe true
        }

        it("writes no more than the size of out") {
            val count = prewarmAges(
                fillTime = 100f,
                budget = 1000,
                minDelay = 0.5f,
                maxDelay = 0.75f,
                random = SeededRandom(7L),
                out = FloatArray(5)
            )

            count shouldBe 5
        }

        it("keeps a budget that spreads over the whole fill time") {
            val out = FloatArray(64)

            val count = prewarmAges(
                fillTime = 10f,
                budget = 4,
                minDelay = 0.1f,
                maxDelay = 0.2f,
                random = SeededRandom(3L),
                out = out
            )

            count shouldBe 4
            var oldest = 0f
            for (index in 0 until count) {
                (out[index] < 10f) shouldBe true
                oldest = maxOf(oldest, out[index])
            }
            (oldest > 5f) shouldBe true
        }
    }

    describe("prewarmBudget") {

        it("splits the room under the cap among the active emitters") {
            prewarmBudget(cap = 30, live = 6, activeEmitters = 4) shouldBe 6
        }

        it("is 0 when the cap is full") {
            prewarmBudget(cap = 30, live = 40, activeEmitters = 2) shouldBe 0
        }

        it("takes no emitters as one") {
            prewarmBudget(cap = 25, live = 5, activeEmitters = 0) shouldBe 20
        }
    }

    describe("isOutsideCurrentRoom") {

        val room = RectangleMapObject(0f, 0f, 100f, 50f)

        it("is false with no current room") {
            LevelState().isOutsideCurrentRoom(x = 500f, y = 500f) shouldBe false
        }

        it("is false inside the room and true outside it") {
            val levelState = LevelState().apply { currentRoomSupplier = { room } }

            levelState.isOutsideCurrentRoom(x = 50f, y = 25f) shouldBe false
            levelState.isOutsideCurrentRoom(x = 150f, y = 25f) shouldBe true
        }
    }
})
