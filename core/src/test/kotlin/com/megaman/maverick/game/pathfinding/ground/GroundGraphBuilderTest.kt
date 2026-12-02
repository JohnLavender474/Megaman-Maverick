package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.objects.PolygonMapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.extensions.objectSetOf
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.CeilingPolygonBlock
import com.megaman.maverick.game.entities.blocks.LadderTop
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.sensors.Death
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class GroundGraphBuilderTest : DescribeSpec({

    val cell = ConstVals.PPM.toFloat()
    val profile = MegamanValues.GROUND_MOVE_PROFILE
    val titleHazard = "TitleHazard"
    val titleNames = GroundGraphObjectNames(deathHazards = objectSetOf(titleHazard))

    class TestMap(val layers: MapLayers, val width: Int, val height: Int)

    fun layer(layers: MapLayers, name: String): MapLayer {
        val existing = layers.get(name)
        if (existing != null) return existing
        val layer = MapLayer()
        layer.name = name
        layers.add(layer)
        return layer
    }

    fun addRect(layers: MapLayers, layerName: String, objectName: String?, x: Int, y: Int) {
        val mapObject = RectangleMapObject(x * cell, y * cell, cell, cell)
        mapObject.name = objectName
        layer(layers, layerName).objects.add(mapObject)
    }

    fun map(vararg rowsTopFirst: String): TestMap {
        val layers = MapLayers()
        val height = rowsTopFirst.size
        val width = rowsTopFirst[0].length
        rowsTopFirst.forEachIndexed { index, row ->
            val y = height - 1 - index
            row.forEachIndexed { x, char ->
                when (char) {
                    '#' -> addRect(layers, ConstKeys.BLOCKS, null, x, y)
                    '=' -> addRect(layers, ConstKeys.BLOCKS, LadderTop.TAG, x, y)
                    'x' -> addRect(layers, ConstKeys.SENSORS, Death.TAG, x, y)
                    '^' -> addRect(layers, ConstKeys.HAZARDS, titleHazard, x, y)
                    '.' -> Unit
                    else -> throw IllegalArgumentException("unknown map char: $char")
                }
            }
        }
        return TestMap(layers, width, height)
    }

    fun build(map: TestMap) = GroundGraphBuilder.build(map.layers, map.width, map.height, cell, profile, titleNames)

    fun GroundGraph.nodeCells() = (0 until nodeCount).map { nodeX(it) to nodeY(it) }

    fun GroundGraph.linksFrom(x: Int, y: Int): List<Triple<GroundLinkKind, Pair<Int, Int>, Int>> {
        val node = nodeAt(x, y)
        node shouldNotBe GroundGraph.NO_NODE
        return (firstLinkOf(node) until endLinkOf(node)).map { index ->
            val link = links[index]
            Triple(link.kind, nodeX(link.to) to nodeY(link.to), link.landingColumn)
        }
    }

    describe("GroundGraphBuilder") {

        it("puts a node on each cell of a flat floor and walk links between neighbours") {
            val graph = build(map("....", "....", "####"))

            graph.nodeCells() shouldContainExactly listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
            graph.linksFrom(0, 1) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 1 to 1, 1))
            graph.linksFrom(1, 1) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 0 to 1, 0),
                Triple(GroundLinkKind.WALK, 2 to 1, 2)
            )
            graph.links.size shouldBe 6
        }

        it("sorts the nodes by column, then by row") {
            val graph = build(map("......", "......", "#.....", "#.....", "######"))

            graph.nodeCells() shouldContainExactly listOf(
                0 to 3, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 5 to 1
            )
        }

        it("gives a fall link down a ledge and no link back up") {
            val graph = build(map("......", "......", "......", "###...", "######"))

            graph.linksFrom(2, 2) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 1 to 2, 1),
                Triple(GroundLinkKind.FALL, 3 to 1, 3)
            )
            graph.linksFrom(3, 1) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 4 to 1, 4))
        }

        it("lets a fall drift further forward only when the fall is long enough") {
            val rows = Array(12) { "......" }
            for (row in 3 until 11) rows[row] = "#....."
            rows[11] = "######"
            val graph = build(map(*rows))

            graph.linksFrom(0, 9).filter { it.first == GroundLinkKind.FALL }.map { it.third } shouldContainExactly
                listOf(1, 2, 3)
        }

        it("gives no node and no fall link over a death pit") {
            val graph = build(map("......", "......", "##xx##", "######"))

            graph.nodeAt(2, 2) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(3, 2) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(2, 1) shouldBe GroundGraph.NO_NODE
            graph.linksFrom(1, 2) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 0 to 2, 0))
            graph.linksFrom(4, 2) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 5 to 2, 5))
        }

        it("gives no fall link through a death area in the fall column") {
            val graph = build(map("......", "......", "###x..", "###...", "###...", "######"))

            graph.nodeAt(3, 1) shouldNotBe GroundGraph.NO_NODE
            graph.linksFrom(2, 4) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 1 to 4, 1))
        }

        it("skips unnamed objects in the sensors and hazards layers") {
            val map = map("...", "...", "###")
            addRect(map.layers, ConstKeys.SENSORS, null, 0, 1)
            addRect(map.layers, ConstKeys.HAZARDS, null, 1, 1)
            val graph = build(map)

            graph.nodeAt(0, 1) shouldNotBe GroundGraph.NO_NODE
            graph.nodeAt(1, 1) shouldNotBe GroundGraph.NO_NODE
        }

        it("gives no node on a spike") {
            val graph = build(map("...", "...", ".^.", "###"))

            graph.nodeAt(1, 1) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(1, 2) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(0, 1) shouldNotBe GroundGraph.NO_NODE
        }

        it("gives no fall link where the fall is open to the map bottom") {
            val graph = build(map("....", "....", "##.."))

            graph.linksFrom(1, 1) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 0 to 1, 0))
        }

        it("lets a body stand on a one-way floor and walk under it") {
            val graph = build(map("....", ".==.", "....", "####"))

            graph.nodeAt(1, 3) shouldNotBe GroundGraph.NO_NODE
            graph.nodeAt(2, 3) shouldNotBe GroundGraph.NO_NODE
            graph.nodeAt(1, 1) shouldNotBe GroundGraph.NO_NODE
            graph.linksFrom(2, 3) shouldContainExactly listOf(
                Triple(GroundLinkKind.WALK, 1 to 3, 1),
                Triple(GroundLinkKind.FALL, 3 to 1, 3)
            )
        }

        it("reads body_labels=collide_down_only as a one-way floor") {
            val layers = MapLayers()
            for (x in 0 until 3) addRect(layers, ConstKeys.BLOCKS, null, x, 0)
            val label = RectangleMapObject(1 * cell, 1 * cell, cell, cell)
            label.name = null
            label.properties.put(ConstKeys.BODY_LABELS, "collide_down_only")
            layer(layers, ConstKeys.BLOCKS).objects.add(label)
            val graph = GroundGraphBuilder.build(layers, 3, 5, cell, profile, titleNames)

            graph.nodeAt(1, 1) shouldNotBe GroundGraph.NO_NODE
            graph.nodeAt(1, 2) shouldNotBe GroundGraph.NO_NODE
        }

        it("stops a walk at a wall") {
            val graph = build(map(".....", ".....", "..#..", "..#..", "#####"))

            graph.nodeAt(2, 1) shouldBe GroundGraph.NO_NODE
            graph.linksFrom(1, 1) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 0 to 1, 0))
            graph.linksFrom(3, 1) shouldContainExactly listOf(Triple(GroundLinkKind.WALK, 4 to 1, 4))
            graph.nodeAt(2, 3) shouldNotBe GroundGraph.NO_NODE
        }

        it("gives no node under a ceiling lower than the body") {
            val graph = build(map(".#..", "....", "####"))

            graph.nodeAt(1, 1) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(0, 1) shouldNotBe GroundGraph.NO_NODE
            graph.nodeAt(2, 1) shouldNotBe GroundGraph.NO_NODE
            graph.linksFrom(0, 1) shouldContainExactly emptyList()
        }

        it("reads blocks_* layers, skips hidden layers and other block classes") {
            val layers = MapLayers()
            for (x in 0 until 4) addRect(layers, "${ConstKeys.BLOCKS}_floor", null, x, 0)
            addRect(layers, "hidden", null, 1, 1)
            layer(layers, "hidden").isVisible = false
            layer(layers, "hidden").name = ConstKeys.BLOCKS
            addRect(layers, "${ConstKeys.BLOCKS}_moving", "Lift", 2, 1)
            val graph = GroundGraphBuilder.build(layers, 4, 4, cell, profile, titleNames)

            graph.nodeCells() shouldContainExactly listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
        }

        it("treats a ceiling polygon as solid by its bounding box") {
            val layers = MapLayers()
            for (x in 0 until 4) addRect(layers, ConstKeys.BLOCKS, null, x, 0)
            val polygon = PolygonMapObject(floatArrayOf(0f, 0f, cell, 0f, cell, cell))
            polygon.polygon.setPosition(1 * cell, 2 * cell)
            polygon.name = CeilingPolygonBlock.TAG
            layer(layers, ConstKeys.BLOCKS).objects.add(polygon)
            val graph = GroundGraphBuilder.build(layers, 4, 4, cell, profile, titleNames)

            graph.nodeAt(1, 1) shouldBe GroundGraph.NO_NODE
            graph.nodeAt(2, 1) shouldNotBe GroundGraph.NO_NODE
        }
    }
})
