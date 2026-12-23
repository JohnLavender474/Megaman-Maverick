package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private fun GrainGrid.floor() {
    for (x in 0 until width) setSolid(
        x = x,
        y = 0
    )
}

private fun GrainGrid.settleFor(ticks: Int, seed: Long = 3L) {
    val random = SeededRandom(seed)
    repeat(ticks) { settle(random) }
}

private fun GrainGrid.grainsInColumn(x: Int) = (0 until height).count {
    GrainGrid.isGrain(
        cellAt(
            x = x,
            y = it
        )
    )
}

private fun GrainGrid.snapshot() = (0 until width * height).map {
    cellAt(
        x = it % width,
        y = it / width
    )
}

private fun GrainGrid.dropColumn(x: Int, grains: Int) {
    for (y in height - grains until height) addGrain(
        x = x,
        y = y,
        shade = y % 3
    )
}

class GrainGridTest : DescribeSpec({

    describe("a grain grid") {

        it("lets a grain fall to the floor and rest on it with its shade") {
            val grid = GrainGrid()
            grid.reset(
                width = 8,
                height = 20
            )
            grid.floor()
            grid.addGrain(
                x = 3,
                y = 19,
                shade = 2
            ) shouldBe true
            grid.settleFor(40)
            GrainGrid.shadeOf(
                grid.cellAt(
                    x = 3,
                    y = 1
                )
            ) shouldBe 2
            grid.grainCount shouldBe 1
        }

        it("collapses a column into a heap whose neighbouring columns differ by at most one grain, keeping all") {
            val grid = GrainGrid()
            grid.reset(
                width = 40,
                height = 40
            )
            grid.floor()
            grid.dropColumn(
                x = 20,
                grains = 30
            )
            grid.settleFor(400)
            grid.grainCount shouldBe 30
            for (x in 1 until grid.width) withClue("column $x") {
                abs(grid.grainsInColumn(x) - grid.grainsInColumn(x - 1)) shouldBeLessThanOrEqual 1
            }
        }

        it("drops a grain that falls out of the grid, and only then") {
            val grid = GrainGrid()
            grid.reset(
                width = 8,
                height = 8
            )
            grid.addGrain(
                x = 4,
                y = 6,
                shade = 0
            )
            grid.settleFor(20)
            grid.grainCount shouldBe 0
        }

        it("does not slip a grain through a diagonal gap between two solid cells") {
            val grid = GrainGrid()
            grid.reset(
                width = 8,
                height = 8
            )
            grid.setSolid(
                x = 4,
                y = 2
            )
            grid.setSolid(
                x = 3,
                y = 3
            )
            grid.setSolid(
                x = 5,
                y = 3
            )
            grid.addGrain(
                x = 4,
                y = 6,
                shade = 0
            )
            grid.settleFor(20)
            GrainGrid.isGrain(
                grid.cellAt(
                    x = 4,
                    y = 3
                )
            ) shouldBe true
        }

        it("keeps a heap at rest unchanged, and settles the same way for the same seed") {
            fun heap(seed: Long): GrainGrid {
                val grid = GrainGrid()
                grid.reset(
                    width = 32,
                    height = 32
                )
                grid.floor()
                grid.dropColumn(
                    x = 10,
                    grains = 20
                )
                grid.settleFor(
                    ticks = 300,
                    seed = seed
                )
                return grid
            }

            val grid = heap(5L)
            val rest = grid.snapshot()
            grid.settleFor(100)
            grid.snapshot() shouldBe rest
            heap(5L).snapshot() shouldBe rest
        }

        it("wakes the grains above a grain that is taken, and they fall into its place") {
            val grid = GrainGrid()
            grid.reset(
                width = 16,
                height = 16
            )
            grid.floor()
            for (y in 1..5) grid.addGrain(
                x = 8,
                y = y,
                shade = 1
            )
            for (y in 1..6) {
                grid.setSolid(
                    x = 7,
                    y = y
                )
                grid.setSolid(
                    x = 9,
                    y = y
                )
            }
            grid.settleFor(10)
            grid.grainsInColumn(8) shouldBe 5
            grid.removeGrain(
                x = 8,
                y = 1
            ) shouldBe 1
            grid.settleFor(10)
            GrainGrid.isGrain(
                grid.cellAt(
                    x = 8,
                    y = 1
                )
            ) shouldBe true
            grid.grainCount shouldBe 4
        }

        it("clears all cells and counts at a reset, also to a smaller size") {
            val grid = GrainGrid()
            grid.reset(
                width = 16,
                height = 16
            )
            grid.floor()
            grid.dropColumn(
                x = 3,
                grains = 5
            )
            grid.reset(
                width = 8,
                height = 4
            )
            grid.grainCount shouldBe 0
            grid.snapshot().all { it == GrainGrid.EMPTY } shouldBe true
            for (chunk in 0 until grid.chunksWide * grid.chunksHigh) grid.grainsInChunk(chunk) shouldBe 0
        }
    }
})
