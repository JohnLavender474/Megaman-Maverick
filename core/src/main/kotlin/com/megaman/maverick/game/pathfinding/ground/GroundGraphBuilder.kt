package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.PolygonMapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.IntArray as GdxIntArray
import com.maverick.game.engine.common.extensions.objectSetOf
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.CeilingPolygonBlock
import com.megaman.maverick.game.entities.blocks.CollideDownOnlyBlock
import com.megaman.maverick.game.entities.blocks.IceBlock
import com.megaman.maverick.game.entities.blocks.LadderTop
import com.megaman.maverick.game.entities.hazards.Lava
import com.megaman.maverick.game.entities.hazards.LavaRiver
import com.megaman.maverick.game.entities.hazards.PreciousSpike
import com.megaman.maverick.game.entities.hazards.RisingLavaRiver
import com.megaman.maverick.game.entities.hazards.Spike
import com.megaman.maverick.game.entities.sensors.Death
import com.megaman.maverick.game.entities.sensors.InfernoDeath
import com.megaman.maverick.game.entities.sensors.InstantDeath
import com.megaman.maverick.game.entities.sensors.PlayerDeath
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.world.body.BodyLabel
import kotlin.math.sqrt

object GroundGraphBuilder {

    private const val EDGE_EPSILON = 0.01f

    private val SOLID_BLOCKS = objectSetOf(Block.TAG, IceBlock.TAG, CeilingPolygonBlock.TAG)
    private val ONE_WAY_BLOCKS = objectSetOf(LadderTop.TAG, CollideDownOnlyBlock.TAG)
    private val DEATH_SENSORS = objectSetOf(Death.TAG, InstantDeath.TAG, PlayerDeath.TAG, InfernoDeath.TAG)
    private val DEATH_HAZARDS =
        objectSetOf(Spike.TAG, Lava.TAG, LavaRiver.TAG, RisingLavaRiver.TAG, PreciousSpike.TAG)

    private class Cells(val width: Int, val height: Int) {
        val solid = BooleanArray(width * height)
        val oneWay = BooleanArray(width * height)
        val death = BooleanArray(width * height)

        fun inBounds(x: Int, y: Int) = x in 0 until width && y in 0 until height

        fun isSolid(x: Int, y: Int) = inBounds(x, y) && solid[x + y * width]

        fun isOneWay(x: Int, y: Int) = inBounds(x, y) && oneWay[x + y * width]

        fun isDeath(x: Int, y: Int) = inBounds(x, y) && death[x + y * width]

        fun isFloor(x: Int, y: Int) = isSolid(x, y) || isOneWay(x, y)
    }

    fun build(
        layers: MapLayers,
        worldWidth: Int,
        worldHeight: Int,
        cellSize: Float,
        profile: GroundMoveProfile
    ): GroundGraph {
        val cells = Cells(worldWidth, worldHeight)
        val bounds = Rectangle()
        layers.forEach { layer ->
            if (!layer.isVisible) return@forEach
            val layerKey = MegaMapLayerBuilders.getLayerKey(layer.name)
            layer.objects.forEach { mapObject ->
                val grid = when (layerKey) {
                    ConstKeys.BLOCKS -> blockGrid(cells, mapObject)
                    ConstKeys.SENSORS -> if (DEATH_SENSORS.contains(mapObject.name)) cells.death else null
                    ConstKeys.HAZARDS -> if (DEATH_HAZARDS.contains(mapObject.name)) cells.death else null
                    else -> null
                }
                if (grid != null) markObject(cells, grid, mapObject, cellSize, bounds)
            }
        }
        return buildGraph(cells, cellSize, profile)
    }

    private fun blockGrid(cells: Cells, mapObject: MapObject): BooleanArray? {
        val name = mapObject.name ?: Block.TAG
        // TODO: moving, toggled, breakable and sinking blocks (178k)
        return when {
            ONE_WAY_BLOCKS.contains(name) -> cells.oneWay
            SOLID_BLOCKS.contains(name) -> if (hasCollideDownOnlyLabel(mapObject)) cells.oneWay else cells.solid
            else -> null
        }
    }

    private fun hasCollideDownOnlyLabel(mapObject: MapObject): Boolean {
        val labels = mapObject.properties.get(ConstKeys.BODY_LABELS, String::class.java) ?: return false
        return labels.split(",").any { it.trim().equals(BodyLabel.COLLIDE_DOWN_ONLY.name, ignoreCase = true) }
    }

    private fun markObject(cells: Cells, grid: BooleanArray, mapObject: MapObject, cellSize: Float, bounds: Rectangle) {
        when (mapObject) {
            is RectangleMapObject -> bounds.set(mapObject.rectangle)
            is PolygonMapObject -> bounds.set(mapObject.polygon.boundingRectangle)
            else -> return
        }
        val minX = MathUtils.floor(bounds.x / cellSize + EDGE_EPSILON).coerceAtLeast(0)
        val maxX =
            (MathUtils.ceil((bounds.x + bounds.width) / cellSize - EDGE_EPSILON) - 1).coerceAtMost(cells.width - 1)
        val minY = MathUtils.floor(bounds.y / cellSize + EDGE_EPSILON).coerceAtLeast(0)
        val maxY =
            (MathUtils.ceil((bounds.y + bounds.height) / cellSize - EDGE_EPSILON) - 1).coerceAtMost(cells.height - 1)
        for (x in minX..maxX) for (y in minY..maxY) grid[x + y * cells.width] = true
    }

    private fun buildGraph(cells: Cells, cellSize: Float, profile: GroundMoveProfile): GroundGraph {
        val headRoom = MathUtils.ceil(profile.bodyHeight - EDGE_EPSILON)
        val nodeIndexByCell = IntArray(cells.width * cells.height) { GroundGraph.NO_NODE }
        val nodeXs = GdxIntArray()
        val nodeYs = GdxIntArray()
        for (x in 0 until cells.width) for (y in 1 until cells.height) {
            if (!isStandingCell(cells, x, y, headRoom)) continue
            nodeIndexByCell[x + y * cells.width] = nodeXs.size
            nodeXs.add(x)
            nodeYs.add(y)
        }

        val links = Array<GroundLink>()
        val linkStarts = IntArray(nodeXs.size + 1)
        for (node in 0 until nodeXs.size) {
            linkStarts[node] = links.size
            val x = nodeXs[node]
            val y = nodeYs[node]
            addWalkLink(cells, nodeIndexByCell, links, node, x - 1, y)
            addWalkLink(cells, nodeIndexByCell, links, node, x + 1, y)
            addFallLinks(cells, nodeIndexByCell, links, profile, headRoom, node, x, y, -1)
            addFallLinks(cells, nodeIndexByCell, links, profile, headRoom, node, x, y, 1)
        }
        linkStarts[nodeXs.size] = links.size

        return GroundGraph(
            width = cells.width,
            height = cells.height,
            cellSize = cellSize,
            nodeXs = nodeXs.toArray(),
            nodeYs = nodeYs.toArray(),
            nodeIndexByCell = nodeIndexByCell,
            links = links,
            linkStarts = linkStarts
        )
    }

    private fun isStandingCell(cells: Cells, x: Int, y: Int, headRoom: Int): Boolean {
        if (!cells.isFloor(x, y - 1) || cells.isDeath(x, y - 1)) return false
        for (row in y until y + headRoom) if (cells.isSolid(x, row) || cells.isDeath(x, row)) return false
        return true
    }

    private fun addWalkLink(
        cells: Cells,
        nodeIndexByCell: IntArray,
        links: Array<GroundLink>,
        from: Int,
        x: Int,
        y: Int
    ) {
        if (!cells.inBounds(x, y)) return
        val to = nodeIndexByCell[x + y * cells.width]
        if (to == GroundGraph.NO_NODE) return
        links.add(GroundLink(GroundLinkKind.WALK, from, to, landingColumn = x, cost = 1))
    }

    private fun addFallLinks(
        cells: Cells,
        nodeIndexByCell: IntArray,
        links: Array<GroundLink>,
        profile: GroundMoveProfile,
        headRoom: Int,
        from: Int,
        x: Int,
        y: Int,
        side: Int
    ) {
        val dropColumn = x + side
        if (!cells.inBounds(dropColumn, y) || cells.isFloor(dropColumn, y - 1)) return
        if (!isSweepFree(cells, dropColumn, dropColumn, y, y + headRoom - 1)) return

        for (offset in 0..profile.maxFallDriftColumns) {
            val column = dropColumn + side * offset
            if (!cells.inBounds(column, y)) return
            if (cells.isFloor(column, y - 1)) return

            val landingRow = findLandingRow(cells, column, y)
            if (landingRow < 0) continue
            if (offset > maxDriftColumns(profile, y - landingRow)) continue

            val minColumn = minOf(dropColumn, column)
            val maxColumn = maxOf(dropColumn, column)
            if (!isSweepFree(cells, minColumn, maxColumn, landingRow, y + headRoom - 1)) continue

            val to = nodeIndexByCell[column + landingRow * cells.width]
            if (to == GroundGraph.NO_NODE) continue
            links.add(
                GroundLink(
                    GroundLinkKind.FALL,
                    from,
                    to,
                    landingColumn = column,
                    cost = offset + 1 + (y - landingRow)
                )
            )
        }
    }

    private fun findLandingRow(cells: Cells, column: Int, fromRow: Int): Int {
        for (row in fromRow - 1 downTo 0) {
            if (cells.isDeath(column, row)) return -1
            if (cells.isFloor(column, row)) return row + 1
        }
        return -1
    }

    private fun isSweepFree(cells: Cells, minColumn: Int, maxColumn: Int, minRow: Int, maxRow: Int): Boolean {
        for (column in minColumn..maxColumn) for (row in minRow..maxRow)
            if (cells.isFloor(column, row) || cells.isDeath(column, row)) return false
        return true
    }

    private fun maxDriftColumns(profile: GroundMoveProfile, fallRows: Int): Int {
        val fallTime = sqrt(2f * fallRows / profile.fallAcceleration)
        return minOf(profile.maxFallDriftColumns, MathUtils.floor(profile.runSpeed * fallTime))
    }
}
