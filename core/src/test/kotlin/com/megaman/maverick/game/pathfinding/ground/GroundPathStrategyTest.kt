package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.sensors.Death
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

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
            layers, rowsTopFirst[0].length, height, cell, MegamanValues.GROUND_MOVE_PROFILE
        )
    }

    val from = Vector2()
    val to = Vector2()

    fun search(graph: GroundGraph?, fromX: Float, fromY: Float, toX: Float, toY: Float): GroundPath {
        from.set(fromX * cell, fromY * cell)
        to.set(toX * cell, toY * cell)
        return GroundPathStrategy(graphSupplier = { graph }, from = { from }, to = { to }).search().call()
    }

    fun GroundPath.steps(graph: GroundGraph) =
        (0 until links.size).map { Triple(links[it].kind, graph.nodeX(links[it].to), graph.nodeY(links[it].to)) }

    describe("GroundPathStrategy") {

        it("runs inline") {
            GroundPathStrategy(graphSupplier = { null }, from = { from }, to = { to }).runsInline shouldBe true
        }

        it("walks straight along a flat floor, also from a start in the air") {
            val graph = graph("......", "......", "......", "######")

            search(graph, 0.5f, 1.4f, 4.5f, 1f).steps(graph) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 1, 1),
                Triple(GroundLinkKind.WALK, 2, 1),
                Triple(GroundLinkKind.WALK, 3, 1),
                Triple(GroundLinkKind.WALK, 4, 1)
            )
        }

        it("drops down a ledge to a goal below") {
            val graph = graph("......", "......", "......", "###...", "######")

            search(graph, 0.5f, 2f, 5.5f, 1f).steps(graph) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 1, 2),
                Triple(GroundLinkKind.WALK, 2, 2),
                Triple(GroundLinkKind.FALL, 3, 1),
                Triple(GroundLinkKind.WALK, 4, 1),
                Triple(GroundLinkKind.WALK, 5, 1)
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

            search(graph, 6.5f, 4f, 6.5f, 1f).steps(graph) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 5, 4),
                Triple(GroundLinkKind.WALK, 4, 4),
                Triple(GroundLinkKind.WALK, 3, 4),
                Triple(GroundLinkKind.FALL, 2, 1),
                Triple(GroundLinkKind.WALK, 3, 1),
                Triple(GroundLinkKind.WALK, 4, 1),
                Triple(GroundLinkKind.WALK, 5, 1),
                Triple(GroundLinkKind.WALK, 6, 1)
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

            search(graph, 6.5f, 4f, 6.5f, 1f).steps(graph) shouldContainExactly listOf(
                Triple(GroundLinkKind.FALL, 7, 1),
                Triple(GroundLinkKind.WALK, 6, 1)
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

            search(graph, 0.5f, 1f, 4.5f, 4f).steps(graph) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 1, 1),
                Triple(GroundLinkKind.WALK, 2, 1),
                Triple(GroundLinkKind.WALK, 3, 1)
            )
        }

        it("gives an empty path with no graph or with no node under the start") {
            search(null, 0.5f, 1f, 4.5f, 1f).links.shouldBeEmpty()

            val graph = graph("....", "....", "##..")
            search(graph, 3.5f, 1f, 0.5f, 1f).links.shouldBeEmpty()
        }
    }
})
