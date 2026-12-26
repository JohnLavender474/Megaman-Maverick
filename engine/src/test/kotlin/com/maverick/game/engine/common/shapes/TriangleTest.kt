package com.maverick.game.engine.common.shapes

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private fun cone() = Triangle().setVertices(
    ax = 0f,
    ay = 1f,
    bx = 4f,
    by = 2f,
    cx = 4f,
    cy = 0f
)

private fun Triangle.vertices(): List<Float> {
    val out = Array<Float>()
    getTransformedVertices(out)
    return (0 until out.size).map { out[it] }
}

class TriangleTest : DescribeSpec({

    describe("Triangle") {

        it("starts with 3 vertices at the origin") {
            val triangle = Triangle()
            triangle.getVertexCount() shouldBe 3
            triangle.vertices() shouldBe listOf(0f, 0f, 0f, 0f, 0f, 0f)
        }

        it("keeps the 3 vertices it is given, in order") {
            cone().vertices() shouldBe listOf(0f, 1f, 4f, 2f, 4f, 0f)
        }

        it("replaces its vertices on each set") {
            val triangle = cone()
            triangle.setVertices(
                ax = 10f,
                ay = 11f,
                bx = 14f,
                by = 12f,
                cx = 14f,
                cy = 10f
            )
            triangle.getVertexCount() shouldBe 3
            triangle.vertices() shouldBe listOf(10f, 11f, 14f, 12f, 14f, 10f)
        }

        it("moves its vertices with its position") {
            val triangle = cone()
            triangle.setPosition(
                x = 5f,
                y = 6f
            )
            triangle.vertices() shouldBe listOf(5f, 7f, 9f, 8f, 9f, 6f)
        }

        it("gives the bounding rectangle of its vertices") {
            val bounds = cone().getBoundingRectangle(GameRectangle())
            bounds.getX() shouldBe 0f
            bounds.getY() shouldBe 0f
            bounds.getWidth() shouldBe 4f
            bounds.getHeight() shouldBe 2f
        }

        it("contains a point inside it and not a point outside it") {
            val triangle = cone()
            triangle.contains(Vector2(3f, 1f)) shouldBe true
            triangle.contains(Vector2(0.5f, 0.2f)) shouldBe false
        }

        it("copies as a triangle with the same vertices and position") {
            val triangle = cone()
            triangle.setPosition(
                x = 1f,
                y = 1f
            )
            val copy = triangle.copy()
            copy.shouldBeInstanceOf<Triangle>()
            copy.vertices() shouldBe triangle.vertices()
        }

        it("takes the vertices and position of another triangle with setTo") {
            val target = Triangle()
            val source = cone()
            source.setPosition(
                x = 2f,
                y = 0f
            )
            target.setTo(source)
            target.vertices() shouldBe source.vertices()
        }

        describe("overlaps each shape, both ways") {
            val triangle = cone()

            val hits = listOf<Pair<String, IGameShape2D>>(
                "rectangle over the base" to GameRectangle(
                    x = 3.5f,
                    y = 0.5f,
                    width = 2f,
                    height = 1f
                ),
                "circle on the tip" to GameCircle(
                    x = -0.2f,
                    y = 1f,
                    radius = 0.5f
                ),
                "line through the middle" to GameLine(
                    x1 = 2f,
                    y1 = -1f,
                    x2 = 2f,
                    y2 = 3f
                ),
                "polygon over the base" to GamePolygon(floatArrayOf(3.5f, 0.5f, 6f, 0.5f, 6f, 1.5f, 3.5f, 1.5f)),
                "triangle over the base" to Triangle().setVertices(
                    ax = 3f,
                    ay = 1f,
                    bx = 6f,
                    by = 2f,
                    cx = 6f,
                    cy = 0f
                )
            )
            for ((name, shape) in hits) {
                it("overlaps a $name") {
                    triangle.overlaps(shape) shouldBe true
                    shape.overlaps(triangle) shouldBe true
                }
            }

            val misses = listOf<Pair<String, IGameShape2D>>(
                "rectangle above the tip" to GameRectangle(
                    x = 0f,
                    y = 1.6f,
                    width = 0.5f,
                    height = 0.3f
                ),
                "circle below the tip" to GameCircle(
                    x = 0.3f,
                    y = 0f,
                    radius = 0.3f
                ),
                "line past the base" to GameLine(
                    x1 = 4.5f,
                    y1 = -1f,
                    x2 = 4.5f,
                    y2 = 3f
                ),
                "polygon below the tip" to GamePolygon(floatArrayOf(0f, -1f, 1f, -1f, 1f, 0.2f, 0f, 0.2f)),
                "triangle above the tip" to Triangle().setVertices(
                    ax = 0f,
                    ay = 2f,
                    bx = 1f,
                    by = 2.5f,
                    cx = 0.2f,
                    cy = 3f
                )
            )
            for ((name, shape) in misses) {
                it("does not overlap a $name") {
                    triangle.overlaps(shape) shouldBe false
                    shape.overlaps(triangle) shouldBe false
                }
            }
        }
    }
})
