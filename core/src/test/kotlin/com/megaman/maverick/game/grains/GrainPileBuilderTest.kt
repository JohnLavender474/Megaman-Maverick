package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.doubles.shouldBeLessThan as shouldBeLessThanDouble
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private const val COLUMNS = 32
private const val ROWS = 12
private const val LEFT = 4
private const val BOTTOM = 2

private val DEF = GrainPileDef(
    maxMounds = 3,
    minMoundHalfWidth = 0.2f,
    maxMoundHalfWidth = 0.45f,
    minMoundRise = 0.5f,
    maxLean = 0.5f,
    roughness = 0.2f,
    noiseColumns = 6,
    bandRows = 3,
    bandWobble = 1,
    baseRows = 2
)

private fun pile(seed: Long, shades: Int = 5, mounds: Int? = null, lean: Float? = null): GrainGrid {
    val grid = GrainGrid()
    grid.reset(
        width = COLUMNS + 2 * LEFT,
        height = ROWS + 2 * BOTTOM
    )
    GrainPileBuilder().build(
        grid = grid,
        random = SeededRandom(seed),
        left = LEFT,
        bottom = BOTTOM,
        columns = COLUMNS,
        maxRows = ROWS,
        shades = shades,
        mounds = mounds,
        lean = lean,
        roughness = null,
        def = DEF
    ) shouldBe grid.grainCount
    return grid
}

private fun GrainGrid.heights() = (LEFT until LEFT + COLUMNS).map { x ->
    (BOTTOM until height).count {
        GrainGrid.isGrain(
            cellAt(
                x = x,
                y = it
            )
        )
    }
}

private fun GrainGrid.shadeAt(x: Int, y: Int) = GrainGrid.shadeOf(
    cellAt(
        x = x,
        y = y
    )
)

class GrainPileBuilderTest : DescribeSpec({

    describe("a built pile") {

        it("stands on its bottom row with no gap, within its rect, and with sides no steeper than 45 degrees") {
            (1L..20L).forEach { seed ->
                val grid = pile(seed)
                val heights = grid.heights()
                withClue("seed $seed, heights $heights") {
                    heights.max() shouldBeLessThanOrEqual ROWS
                    heights.max() shouldBeGreaterThan 0
                    heights.first() shouldBeLessThanOrEqual 1
                    heights.last() shouldBeLessThanOrEqual 1
                    for (c in 1 until COLUMNS) abs(heights[c] - heights[c - 1]) shouldBeLessThanOrEqual 1
                    for (c in 0 until COLUMNS) for (r in 0 until heights[c])
                        GrainGrid.isGrain(
                            grid.cellAt(
                                x = LEFT + c,
                                y = BOTTOM + r
                            )
                        ) shouldBe true
                }
            }
        }

        it("takes a unique shape from each seed, and the same shape from the same seed") {
            val shapes = (1L..12L).map { pile(it).heights() }
            shapes.toSet().size shouldBe shapes.size
            pile(7L).heights() shouldBe pile(7L).heights()
        }

        it("is not the old trapezoid: its top is not one flat run between two 45-degree sides") {
            (1L..12L).forEach { seed ->
                val heights = pile(seed).heights()
                val top = heights.max()
                val trapezoid = (0 until COLUMNS).map { minOf(top, it + 1, COLUMNS - it) }
                withClue("seed $seed") { heights shouldNotBe trapezoid }
            }
        }

        it("has as many mounds as asked: a two-mound pile dips between its peaks for some seed") {
            val dips = (1L..12L).count { seed ->
                val heights = pile(
                    seed = seed,
                    mounds = 2
                ).heights()
                val peak = heights.indexOf(heights.max())
                val leftDip = (0 until peak).any { c -> (0 until c).any { heights[it] > heights[c] } }
                val rightDip = (peak + 1 until COLUMNS).any { c -> (c + 1 until COLUMNS).any { heights[it] > heights[c] } }
                leftDip || rightDip
            }
            dips shouldBeGreaterThan 0
        }

        it("leans: more of its sand lies on its long side") {
            fun centroid(lean: Float) = (1L..12L).sumOf { seed ->
                val heights = pile(
                    seed = seed,
                    mounds = 1,
                    lean = lean
                ).heights()
                heights.withIndex().sumOf { (c, h) -> c.toDouble() * h } / heights.sum()
            }
            centroid(0.6f) shouldBeLessThanDouble centroid(-0.6f)
        }

        it("lights its top grains, darkens its base, and shows several shades") {
            val grid = pile(3L)
            val heights = grid.heights()
            val used = HashSet<Int>()
            for (c in 0 until COLUMNS) {
                val x = LEFT + c
                for (r in 0 until heights[c]) used.add(
                    grid.shadeAt(
                        x = x,
                        y = BOTTOM + r
                    )
                )
                if (heights[c] == 0) continue
                withClue("column $c base") {
                    grid.shadeAt(
                        x = x,
                        y = BOTTOM
                    ) shouldBeLessThan 4
                }
                if (heights[c] <= DEF.baseRows + 1) continue
                val top = grid.shadeAt(
                    x = x,
                    y = BOTTOM + heights[c] - 1
                )
                val inShade = c > 0 && heights[c] < heights[c - 1]
                withClue("column $c top") { top shouldBe if (inShade) 3 else 4 }
            }
            used.size shouldBeGreaterThanOrEqual 3
        }

        it("uses only the shades it has, also with 3") {
            val grid = pile(
                seed = 9L,
                shades = 3
            )
            val shades = HashSet<Int>()
            for (y in 0 until grid.height) for (x in 0 until grid.width) {
                val cell = grid.cellAt(
                    x = x,
                    y = y
                )
                if (GrainGrid.isGrain(cell)) shades.add(GrainGrid.shadeOf(cell))
            }
            listOf(0, 1, 2) shouldContainAll shades
        }
    }

    describe("the shade windows of a grid") {

        it("draw each chunk in at most 3 neighbouring shades, the ones most of its grains have") {
            val grid = GrainGrid()
            grid.reset(
                width = 8,
                height = 8
            )
            for (x in 0 until 8) for (y in 0 until 8) grid.addGrain(
                x = x,
                y = y,
                shade = if (y < 6) 1 + (x + y) % 3 else (x + y) % 5
            )
            val windows = GrainShadeWindows(3)
            windows.reset(
                grid = grid,
                shades = 5
            )
            windows.refresh(grid)
            (0 until 5).map {
                windows.shadeIn(
                    chunk = 0,
                    shade = it
                )
            } shouldBe listOf(1, 1, 2, 3, 3)
            grid.isChunkChanged(0) shouldBe false
        }

        it("follow the grains when they change, and keep the lightest window for an empty chunk") {
            val grid = GrainGrid()
            grid.reset(
                width = 16,
                height = 8
            )
            val windows = GrainShadeWindows(3)
            windows.reset(
                grid = grid,
                shades = 5
            )
            for (x in 0 until 8) grid.addGrain(
                x = x,
                y = 0,
                shade = 0
            )
            windows.refresh(grid)
            windows.shadeIn(
                chunk = 0,
                shade = 4
            ) shouldBe 2
            windows.shadeIn(
                chunk = 1,
                shade = 0
            ) shouldBe 2
        }
    }
})
