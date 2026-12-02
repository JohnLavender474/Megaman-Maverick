package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.sensors.Death
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class GroundPathStrategyTest : DescribeSpec({

    val cell = ConstVals.PPM.toFloat()

    fun graph(vararg rowsTopFirst: String): GroundGraph {
        val layers = MapLayers()
        val blocks = MapLayer()
        blocks.name = ConstKeys.BLOCKS
        layers.add(blocks)
        val sensors = MapLayer()
        sensors.name = ConstKeys.SENSORS
        layers.add(sensors)
        val height = rowsTopFirst.size
        rowsTopFirst.forEachIndexed { index, row ->
            val y = height - 1 - index
            row.forEachIndexed { x, char ->
                val mapObject = RectangleMapObject(x * cell, y * cell, cell, cell)
                when (char) {
                    '#' -> {
                        mapObject.name = null
                        blocks.objects.add(mapObject)
                    }
                    'x' -> {
                        mapObject.name = Death.TAG
                        sensors.objects.add(mapObject)
                    }
                    '.' -> Unit
                    else -> throw IllegalArgumentException("unknown map char: $char")
                }
            }
        }
        return GroundGraphBuilder.build(
            layers, rowsTopFirst[0].length, height, cell, MegamanValues.GROUND_MOVE_PROFILE, GroundGraphObjectNames.NONE
        )
    }

    val from = Vector2()
    val to = Vector2()

    fun search(graph: GroundGraph?, fromX: Float, fromY: Float, toX: Float, toY: Float): PathResult {
        from.set(fromX * cell, fromY * cell)
        to.set(toX * cell, toY * cell)
        val result = PathResult()
        GroundPathStrategy(graphSupplier = { graph }, from = { from }, to = { to }).search().call().writeTo(result)
        return result
    }

    fun PathResult.steps() = (0 until size - 1).map { Triple(get(it).move, get(it + 1).column, get(it + 1).row) }

    describe("GroundPathStrategy") {

        it("searches from the positions and the graph read when the search starts") {
            val graph = graph("......", "......", "......", "######")
            var current: GroundGraph? = graph
            from.set(0.5f * cell, 1f * cell)
            to.set(4.5f * cell, 1f * cell)
            val strategy = GroundPathStrategy(graphSupplier = { current }, from = { from }, to = { to })
            val call = strategy.search()
            from.set(4.5f * cell, 1f * cell)
            to.set(0.5f * cell, 1f * cell)
            current = null
            val writer = call.call()
            strategy.resultGraph.shouldBeNull()

            val result = PathResult()
            writer.writeTo(result)

            strategy.resultGraph shouldBeSameInstanceAs graph
            result[0].column shouldBe 0
            result[result.size - 1].column shouldBe 4
            result.goalColumn shouldBe 4
        }

        it("walks straight along a flat floor, also from a start in the air") {
            val graph = graph("......", "......", "......", "######")
            val result = search(graph, 0.5f, 1.4f, 4.5f, 1f)

            result[0].column shouldBe 0
            result[0].row shouldBe 1
            result[result.size - 1].move shouldBe PathMove.NONE
            result.goalColumn shouldBe 4
            result.goalRow shouldBe 1
            result.steps() shouldContainExactly listOf(
                Triple(PathMove.WALK, 1, 1),
                Triple(PathMove.WALK, 2, 1),
                Triple(PathMove.WALK, 3, 1),
                Triple(PathMove.WALK, 4, 1)
            )
        }

        it("drops down a ledge to a goal below") {
            val graph = graph("......", "......", "......", "###...", "######")

            search(graph, 0.5f, 2f, 5.5f, 1f).steps() shouldContainExactly listOf(
                Triple(PathMove.WALK, 1, 2),
                Triple(PathMove.WALK, 2, 2),
                Triple(PathMove.FALL, 3, 1),
                Triple(PathMove.WALK, 4, 1),
                Triple(PathMove.WALK, 5, 1)
            )
        }

        it("takes the long way round when the short drop lands in a death pit") {
            val graph = graph(
                "...........",
                "...####....",
                "...........",
                ".......xx..",
                "###########"
            )

            search(graph, 6.5f, 4f, 6.5f, 1f).steps() shouldContainExactly listOf(
                Triple(PathMove.WALK, 5, 4),
                Triple(PathMove.WALK, 4, 4),
                Triple(PathMove.WALK, 3, 4),
                Triple(PathMove.FALL, 2, 1),
                Triple(PathMove.WALK, 3, 1),
                Triple(PathMove.WALK, 4, 1),
                Triple(PathMove.WALK, 5, 1),
                Triple(PathMove.WALK, 6, 1)
            )
        }

        it("takes the short drop when no death pit is under it") {
            val graph = graph(
                "...........",
                "...####....",
                "...........",
                "...........",
                "###########"
            )

            search(graph, 6.5f, 4f, 6.5f, 1f).steps() shouldContainExactly listOf(
                Triple(PathMove.FALL, 7, 1),
                Triple(PathMove.WALK, 6, 1)
            )
        }

        it("ends at the reachable node nearest to a goal it cannot reach") {
            val graph = graph(
                "........",
                "........",
                "....##..",
                "....##..",
                "....##..",
                "########"
            )

            val result = search(graph, 0.5f, 1f, 4.5f, 4f)

            result.steps() shouldContainExactly listOf(
                Triple(PathMove.WALK, 1, 1),
                Triple(PathMove.WALK, 2, 1),
                Triple(PathMove.WALK, 3, 1)
            )
        }

        it("gives an empty path with no graph or with no node under the start") {
            search(null, 0.5f, 1f, 4.5f, 1f).size shouldBe 0

            val graph = graph("....", "....", "##..")
            search(graph, 3.5f, 1f, 0.5f, 1f).size shouldBe 0
        }
    }
})
