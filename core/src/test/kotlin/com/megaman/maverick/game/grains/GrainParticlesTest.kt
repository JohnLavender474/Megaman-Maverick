package com.megaman.maverick.game.grains

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 60f
private const val GRAVITY = 320f
private const val WIND_PULL = 3f
private const val WALL_BOUNCE = 0.3f

private fun box(width: Int, height: Int): GrainGrid {
    val grid = GrainGrid()
    grid.reset(
        width = width,
        height = height
    )
    for (x in 0 until width) grid.setSolid(
        x = x,
        y = 0
    )
    for (y in 0 until height) {
        grid.setSolid(
            x = 0,
            y = y
        )
        grid.setSolid(
            x = width - 1,
            y = y
        )
    }
    return grid
}

private fun GrainParticles.run(grid: GrainGrid, seconds: Float, windVelocityX: Float = 0f) =
    repeat(Math.round(seconds / STEP)) {
        update(
            delta = STEP,
            grid = grid,
            gravity = GRAVITY,
            windVelocityX = windVelocityX,
            windPull = WIND_PULL,
            wallBounce = WALL_BOUNCE
        )
    }

class GrainParticlesTest : DescribeSpec({

    describe("grains in flight") {

        it("come down onto the floor and settle into the grid with their shade") {
            val grid = box(
                width = 32,
                height = 64
            )
            val grains = GrainParticles(8)
            grains.add(
                x = 10.5f,
                y = 5.5f,
                velocityX = 20f,
                velocityY = 60f,
                shade = 3
            ) shouldBe true
            grains.run(
                grid = grid,
                seconds = 2f
            )
            grains.count shouldBe 0
            grid.grainCount shouldBe 1
            val landed = (1 until grid.width - 1).first {
                GrainGrid.isGrain(
                    grid.cellAt(
                        x = it,
                        y = 1
                    )
                )
            }
            GrainGrid.shadeOf(
                grid.cellAt(
                    x = landed,
                    y = 1
                )
            ) shouldBe 3
        }

        it("bounce off a wall and never enter it") {
            val grid = box(
                width = 16,
                height = 64
            )
            val grains = GrainParticles(1)
            grains.add(
                x = 8.5f,
                y = 40.5f,
                velocityX = 200f,
                velocityY = 0f,
                shade = 0
            )
            var bounced = false
            repeat(Math.round(0.2f / STEP)) {
                grains.run(
                    grid = grid,
                    seconds = STEP
                )
                if (grains.count == 1) {
                    grains.x[0] shouldBeLessThan 15f
                    if (grains.velocityX[0] < 0f) bounced = true
                }
            }
            bounced shouldBe true
        }

        it("leave only by flying out of the grid") {
            val grid = GrainGrid()
            grid.reset(
                width = 16,
                height = 16
            )
            val grains = GrainParticles(1)
            grains.add(
                x = 8.5f,
                y = 8.5f,
                velocityX = 60f,
                velocityY = 0f,
                shade = 0
            )
            grains.run(
                grid = grid,
                seconds = 1f
            )
            grains.count shouldBe 0
            grid.grainCount shouldBe 0
        }

        it("all end in the grid of a closed box, however long the run: none ends on a timer") {
            val grid = box(
                width = 24,
                height = 200
            )
            val grains = GrainParticles(40)
            for (i in 0 until 40) grains.add(
                x = 2f + i % 20,
                y = 3f + i / 20,
                velocityX = if (i % 2 == 0) 90f else -90f,
                velocityY = 80f + i,
                shade = i % 5
            )
            grains.run(
                grid = grid,
                seconds = 5f
            )
            (grains.count + grid.grainCount) shouldBe 40
            grains.count shouldBe 0
        }

        it("drift toward the wind speed, and keep their x speed with no wind") {
            val grid = GrainGrid()
            grid.reset(
                width = 400,
                height = 400
            )
            val windy = GrainParticles(1)
            windy.add(
                x = 200f,
                y = 300f,
                velocityX = 0f,
                velocityY = 0f,
                shade = 0
            )
            windy.run(
                grid = grid,
                seconds = 0.5f,
                windVelocityX = -80f
            )
            withClue("windy") { windy.velocityX[0] shouldBeLessThan -40f }
            val calm = GrainParticles(1)
            calm.add(
                x = 200f,
                y = 300f,
                velocityX = 30f,
                velocityY = 0f,
                shade = 0
            )
            calm.run(
                grid = grid,
                seconds = 0.5f
            )
            withClue("calm") {
                calm.velocityX[0] shouldBe 30f
                calm.y[0] shouldBeLessThan 300f
                calm.x[0] shouldBeGreaterThan 200f
            }
        }

        it("take no grain past the capacity") {
            val grains = GrainParticles(2)
            repeat(2) {
                grains.add(
                    x = 1f,
                    y = 1f,
                    velocityX = 0f,
                    velocityY = 0f,
                    shade = 0
                ) shouldBe true
            }
            grains.add(
                x = 1f,
                y = 1f,
                velocityX = 0f,
                velocityY = 0f,
                shade = 0
            ) shouldBe false
            grains.isFull() shouldBe true
        }
    }
})
