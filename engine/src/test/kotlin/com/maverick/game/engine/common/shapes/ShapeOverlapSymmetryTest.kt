package com.maverick.game.engine.common.shapes

import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty

private const val AREA = 10f
private const val SEEDED_CASES = 2000

private val SHAPE_KINDS = listOf("GameRectangle", "GameCircle", "GameLine", "GamePolygon", "Triangle")


private class OverlapCase(val name: String, val first: IGameShape2D, val second: IGameShape2D)

private fun kindOf(shape: IGameShape2D) = shape::class.simpleName!!

private fun overlapResult(first: IGameShape2D, second: IGameShape2D) = try {
    first.overlaps(second).toString()
} catch (e: Exception) {
    "throws ${e::class.simpleName}"
}

private fun mismatch(case: OverlapCase): String? {
    val forward = overlapResult(case.first, case.second)
    val backward = overlapResult(case.second, case.first)
    if (forward == backward) return null
    return "${case.name}: ${kindOf(case.first)}.overlaps(${kindOf(case.second)}) = $forward, " +
        "${kindOf(case.second)}.overlaps(${kindOf(case.first)}) = $backward"
}

private fun square(x: Float, y: Float, size: Float) =
    GamePolygon(floatArrayOf(x, y, x + size, y, x + size, y + size, x, y + size))

private fun cone(x: Float, y: Float, size: Float = 2f) =
    Triangle().setVertices(x, y + size / 2f, x + size, y + size, x + size, y)

private fun randomShape(kind: String, random: SeededRandom): IGameShape2D = when (kind) {
    "GameRectangle" -> GameRectangle(
        random.nextFloat(0f, AREA), random.nextFloat(0f, AREA),
        random.nextFloat(0.5f, 4f), random.nextFloat(0.5f, 4f)
    )

    "GameCircle" -> GameCircle(random.nextFloat(0f, AREA), random.nextFloat(0f, AREA), random.nextFloat(0.3f, 2f))

    "GameLine" -> {
        val x1 = random.nextFloat(0f, AREA)
        val y1 = random.nextFloat(0f, AREA)
        val degenerate = random.nextInt(0, 19) == 0
        val line = if (degenerate) GameLine(x1, y1, x1, y1)
        else GameLine(x1, y1, random.nextFloat(0f, AREA), random.nextFloat(0f, AREA))
        if (random.nextBoolean()) {
            line.originX = random.nextFloat(0f, AREA)
            line.originY = random.nextFloat(0f, AREA)
            line.rotation = random.nextFloat(0f, 360f)
        }
        line
    }

    "GamePolygon" -> {
        val count = random.nextInt(3, 6)
        val radius = random.nextFloat(0.5f, 3f)
        val start = random.nextFloat(0f, 360f)
        val vertices = FloatArray(count * 2)
        for (i in 0 until count) {
            val angle = (start + i * 360f / count) * MathUtils.degreesToRadians
            vertices[i * 2] = MathUtils.cos(angle) * radius
            vertices[i * 2 + 1] = MathUtils.sin(angle) * radius
        }
        val polygon = GamePolygon(vertices)
        polygon.setPosition(random.nextFloat(0f, AREA), random.nextFloat(0f, AREA))
        polygon.rotation = random.nextFloat(0f, 360f)
        polygon
    }

    "Triangle" -> {
        val start = random.nextFloat(0f, 360f)
        val points = FloatArray(6)
        for (i in 0 until 3) {
            val angle = (start + i * 120f + random.nextFloat(-30f, 30f)) * MathUtils.degreesToRadians
            val radius = random.nextFloat(0.5f, 3f)
            points[i * 2] = MathUtils.cos(angle) * radius
            points[i * 2 + 1] = MathUtils.sin(angle) * radius
        }
        val triangle = Triangle().setVertices(points[0], points[1], points[2], points[3], points[4], points[5])
        triangle.setPosition(random.nextFloat(0f, AREA), random.nextFloat(0f, AREA))
        triangle
    }

    else -> throw IllegalArgumentException("Unknown shape kind: $kind")
}

private fun edgeCases() = listOf(
    OverlapCase("rectangles share an edge", GameRectangle(0, 0, 2, 2), GameRectangle(2, 0, 2, 2)),
    OverlapCase("rectangle inside rectangle", GameRectangle(0, 0, 4, 4), GameRectangle(1, 1, 1, 1)),
    OverlapCase("circle tangent to rectangle", GameRectangle(0, 0, 2, 2), GameCircle(3f, 1f, 1f)),
    OverlapCase("circle inside rectangle", GameRectangle(0, 0, 4, 4), GameCircle(2f, 2f, 0.5f)),
    OverlapCase("rectangle inside circle", GameCircle(2f, 2f, 5f), GameRectangle(1, 1, 1, 1)),
    OverlapCase("line ends on rectangle edge", GameRectangle(0, 0, 2, 2), GameLine(2f, 1f, 4f, 1f)),
    OverlapCase("line along rectangle edge", GameRectangle(0, 0, 2, 2), GameLine(0f, 2f, 2f, 2f)),
    OverlapCase("line inside rectangle", GameRectangle(0, 0, 2, 2), GameLine(0.5f, 0.5f, 1f, 1f)),
    OverlapCase("point line inside rectangle", GameRectangle(0, 0, 2, 2), GameLine(1f, 1f, 1f, 1f)),
    OverlapCase("rectangle and polygon share an edge", GameRectangle(0, 0, 2, 2), square(2f, 0f, 2f)),
    OverlapCase("rectangle inside polygon", square(0f, 0f, 4f), GameRectangle(1, 1, 1, 1)),
    OverlapCase("circles tangent", GameCircle(0f, 0f, 1f), GameCircle(2f, 0f, 1f)),
    OverlapCase("circle inside circle", GameCircle(0f, 0f, 3f), GameCircle(0.5f, 0f, 1f)),
    OverlapCase("line inside circle", GameCircle(0f, 0f, 3f), GameLine(-1f, 0f, 1f, 0f)),
    OverlapCase("line tangent to circle", GameCircle(0f, 0f, 1f), GameLine(-2f, 1f, 2f, 1f)),
    OverlapCase("circle inside polygon", square(0f, 0f, 4f), GameCircle(2f, 2f, 0.5f)),
    OverlapCase("polygon inside circle", GameCircle(2f, 2f, 5f), square(1f, 1f, 1f)),
    OverlapCase("lines cross", GameLine(0f, 0f, 2f, 2f), GameLine(0f, 2f, 2f, 0f)),
    OverlapCase("lines share an end", GameLine(0f, 0f, 1f, 1f), GameLine(1f, 1f, 2f, 0f)),
    OverlapCase("lines collinear and overlap", GameLine(0f, 0f, 2f, 0f), GameLine(1f, 0f, 3f, 0f)),
    OverlapCase("line inside polygon", square(0f, 0f, 4f), GameLine(1f, 1f, 2f, 2f)),
    OverlapCase("line crosses polygon", square(0f, 0f, 2f), GameLine(-1f, 1f, 3f, 1f)),
    OverlapCase("line extension crosses polygon", square(0f, 0f, 1f), GameLine(5f, 5f, 6f, 6f)),
    OverlapCase("point line inside polygon", square(0f, 0f, 2f), GameLine(1f, 1f, 1f, 1f)),
    OverlapCase("polygons share an edge", square(0f, 0f, 2f), square(2f, 0f, 2f)),
    OverlapCase("polygon inside polygon", square(0f, 0f, 4f), square(1f, 1f, 1f)),
    OverlapCase("rotated polygon at rectangle corner", GameRectangle(0, 0, 2, 2), square(2.2f, 2.2f, 1f).also {
        it.originX = 2.7f
        it.originY = 2.7f
        it.rotation = 45f
    }),
    OverlapCase("triangle tip on rectangle edge", GameRectangle(0, 0, 2, 2), cone(2f, 0f)),
    OverlapCase("rectangle inside triangle", cone(0f, 0f, 8f), GameRectangle(4, 3, 1, 1)),
    OverlapCase("triangle tip on circle", GameCircle(-1f, 1f, 1f), cone(0f, 0f)),
    OverlapCase("circle inside triangle", cone(0f, 0f, 8f), GameCircle(5f, 4f, 0.5f)),
    OverlapCase("line ends on triangle tip", GameLine(-2f, 1f, 0f, 1f), cone(0f, 0f)),
    OverlapCase("line inside triangle", cone(0f, 0f, 8f), GameLine(4f, 3.5f, 6f, 4.5f)),
    OverlapCase("triangle and polygon share an edge", square(2f, 0f, 2f), cone(0f, 0f)),
    OverlapCase("triangle tip on triangle base", cone(0f, 0f), cone(-2f, 0f)),
    OverlapCase("triangle inside triangle", cone(0f, 0f, 8f), cone(4f, 3f, 1f))
)

class ShapeOverlapSymmetryTest : DescribeSpec({

    describe("a.overlaps(b) == b.overlaps(a)") {

        for (i in SHAPE_KINDS.indices) {
            for (j in i until SHAPE_KINDS.size) {
                val firstKind = SHAPE_KINDS[i]
                val secondKind = SHAPE_KINDS[j]
                val name = "$firstKind vs $secondKind over $SEEDED_CASES seeded cases"
                it(name) {
                    val random = SeededRandom(31L * i + j)
                    val mismatches = ArrayList<String>()
                    repeat(SEEDED_CASES) { index ->
                        val case = OverlapCase(
                            "seeded case $index",
                            randomShape(firstKind, random),
                            randomShape(secondKind, random)
                        )
                        mismatch(case)?.let { mismatches.add(it) }
                    }
                    mismatches.shouldBeEmpty()
                }
            }
        }

        for (case in edgeCases()) {
            val name = "edge case: ${case.name}"
            it(name) {
                listOfNotNull(mismatch(case)).shouldBeEmpty()
            }
        }
    }
})
