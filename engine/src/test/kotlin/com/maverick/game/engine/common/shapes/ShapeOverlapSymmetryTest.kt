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
    Triangle().setVertices(
        ax = x,
        ay = y + size / 2f,
        bx = x + size,
        by = y + size,
        cx = x + size,
        cy = y
    )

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
        val start = random.nextFloat(
            min = 0f,
            max = 360f
        )
        val points = FloatArray(6)
        for (i in 0 until 3) {
            val angleOffset = random.nextFloat(
                min = -30f,
                max = 30f
            )
            val angle = (start + i * 120f + angleOffset) * MathUtils.degreesToRadians
            val radius = random.nextFloat(
                min = 0.5f,
                max = 3f
            )
            points[i * 2] = MathUtils.cos(angle) * radius
            points[i * 2 + 1] = MathUtils.sin(angle) * radius
        }
        val triangle = Triangle().setVertices(
            ax = points[0],
            ay = points[1],
            bx = points[2],
            by = points[3],
            cx = points[4],
            cy = points[5]
        )
        triangle.setPosition(
            x = random.nextFloat(
                min = 0f,
                max = AREA
            ),
            y = random.nextFloat(
                min = 0f,
                max = AREA
            )
        )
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
    OverlapCase(
        name = "triangle tip on rectangle edge",
        first = GameRectangle(
            x = 0,
            y = 0,
            width = 2,
            height = 2
        ),
        second = cone(
            x = 2f,
            y = 0f
        )
    ),
    OverlapCase(
        name = "rectangle inside triangle",
        first = cone(
            x = 0f,
            y = 0f,
            size = 8f
        ),
        second = GameRectangle(
            x = 4,
            y = 3,
            width = 1,
            height = 1
        )
    ),
    OverlapCase(
        name = "triangle tip on circle",
        first = GameCircle(
            x = -1f,
            y = 1f,
            radius = 1f
        ),
        second = cone(
            x = 0f,
            y = 0f
        )
    ),
    OverlapCase(
        name = "circle inside triangle",
        first = cone(
            x = 0f,
            y = 0f,
            size = 8f
        ),
        second = GameCircle(
            x = 5f,
            y = 4f,
            radius = 0.5f
        )
    ),
    OverlapCase(
        name = "line ends on triangle tip",
        first = GameLine(
            x1 = -2f,
            y1 = 1f,
            x2 = 0f,
            y2 = 1f
        ),
        second = cone(
            x = 0f,
            y = 0f
        )
    ),
    OverlapCase(
        name = "line inside triangle",
        first = cone(
            x = 0f,
            y = 0f,
            size = 8f
        ),
        second = GameLine(
            x1 = 4f,
            y1 = 3.5f,
            x2 = 6f,
            y2 = 4.5f
        )
    ),
    OverlapCase(
        name = "triangle and polygon share an edge",
        first = square(
            x = 2f,
            y = 0f,
            size = 2f
        ),
        second = cone(
            x = 0f,
            y = 0f
        )
    ),
    OverlapCase(
        name = "triangle tip on triangle base",
        first = cone(
            x = 0f,
            y = 0f
        ),
        second = cone(
            x = -2f,
            y = 0f
        )
    ),
    OverlapCase(
        name = "triangle inside triangle",
        first = cone(
            x = 0f,
            y = 0f,
            size = 8f
        ),
        second = cone(
            x = 4f,
            y = 3f,
            size = 1f
        )
    )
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
