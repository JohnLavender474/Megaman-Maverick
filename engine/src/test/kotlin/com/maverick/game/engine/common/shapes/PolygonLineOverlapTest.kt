package com.maverick.game.engine.common.shapes

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class PolygonLineOverlapTest : DescribeSpec({

    fun triangle() = GamePolygon(floatArrayOf(0f, 0f, 4f, 0f, 0f, 4f))

    fun rotatedOffsetSquare(): GamePolygon {
        val square = GamePolygon(floatArrayOf(0f, 0f, 2f, 0f, 2f, 2f, 0f, 2f))
        square.setPosition(10f, 10f)
        square.originX = 1f
        square.originY = 1f
        square.rotation = 45f
        return square
    }

    data class Case(val name: String, val polygon: () -> GamePolygon, val line: GameLine, val expected: Boolean)

    val cases = listOf(
        Case("a line that crosses the polygon", ::triangle, GameLine(-1f, 1f, 5f, 1f), true),
        Case("a line fully inside the polygon", ::triangle, GameLine(0.5f, 0.5f, 1f, 1f), true),
        Case("a line with one endpoint inside the polygon", ::triangle, GameLine(1f, 1f, 6f, 1f), true),
        Case("a line that touches a vertex", ::triangle, GameLine(4f, 0f, 6f, 0f), true),
        Case("a line fully outside the polygon", ::triangle, GameLine(5f, 5f, 6f, 6f), false),
        Case("a zero-length line inside the polygon", ::triangle, GameLine(1f, 1f, 1f, 1f), true),
        Case("a line whose extension crosses the polygon", ::triangle, GameLine(-3f, 1f, -1f, 1f), false),
        Case("a line that crosses the extension of a polygon edge", ::triangle, GameLine(5f, -1f, 5f, 1f), false),
        Case("a line that crosses a rotated offset polygon", ::rotatedOffsetSquare, GameLine(11f, 9f, 11f, 9.8f), true),
        Case("a line inside a rotated offset polygon", ::rotatedOffsetSquare, GameLine(11f, 11f, 11.2f, 11.1f), true),
        Case(
            "a line inside the unrotated bounds but outside a rotated offset polygon",
            ::rotatedOffsetSquare,
            GameLine(10.05f, 10.25f, 10.25f, 10.05f),
            false
        ),
    )

    describe("GamePolygon.overlaps(GameLine)") {
        cases.forEach { case ->
            it(case.name) { case.polygon().overlaps(case.line) shouldBe case.expected }
        }
    }

    describe("GameLine.overlaps(GamePolygon)") {
        cases.forEach { case ->
            it(case.name) { case.line.overlaps(case.polygon()) shouldBe case.expected }
        }
    }

    describe("both directions") {
        cases.forEach { case ->
            it("give equal results for ${case.name}") {
                val polygon = case.polygon()
                polygon.overlaps(case.line) shouldBe case.line.overlaps(polygon)
            }
        }
    }
})
