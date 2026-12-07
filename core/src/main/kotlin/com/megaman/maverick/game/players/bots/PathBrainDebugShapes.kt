package com.megaman.maverick.game.players.bots

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathStep
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.pathfinding.ground.GroundLinkKind

class PathBrainDebugShapes(private val brain: PathBrain, private val context: PathBrainContext) {

    companion object {
        const val GRAPH_RADIUS = 4
        const val NODE_SIZE = 0.25f
        const val PATH_THICKNESS = 2f
        const val CURRENT_LINK_THICKNESS = 4f

        private val GRAPH_WALK_COLOR = Color.FOREST
        private val GRAPH_FALL_COLOR = Color.BROWN
        private val NODE_COLOR = Color.GRAY
        private val PATH_WALK_COLOR = Color.GREEN
        private val PATH_FALL_COLOR = Color.ORANGE
        private val CURRENT_LINK_COLOR = Color.MAGENTA
    }

    private val nodes = Array<GameRectangle>()
    private val lines = Array<GameLine>()
    private var nodeCount = 0
    private var lineCount = 0
    private val feet = Vector2()

    fun addShapes(out: Array<IDrawableShape>) {
        if (!context.botLive) return
        val path = context.path ?: return
        val graph = context.graph ?: return
        nodeCount = 0
        lineCount = 0

        context.botFeet(feet)
        val column = MathUtils.floor(feet.x / graph.cellSize)
        val row = MathUtils.floor(feet.y / graph.cellSize)
        for (x in column - GRAPH_RADIUS..column + GRAPH_RADIUS) for (y in row - GRAPH_RADIUS..row + GRAPH_RADIUS) {
            val node = graph.nodeAt(x, y)
            if (node == GroundGraph.NO_NODE) continue
            out.add(nextNode(graph, node))
            for (linkIndex in graph.firstLinkOf(node) until graph.endLinkOf(node)) {
                val link = graph.links[linkIndex]
                val color = if (link.kind == GroundLinkKind.WALK) GRAPH_WALK_COLOR else GRAPH_FALL_COLOR
                out.add(
                    nextLine(
                        graph.nodeX(link.from),
                        graph.nodeY(link.from),
                        graph.nodeX(link.to),
                        graph.nodeY(link.to),
                        graph,
                        color,
                        thickness = null
                    )
                )
            }
        }

        for (i in 0 until path.size - 1) {
            val from = path[i]
            val color = if (from.move == PathMove.WALK) PATH_WALK_COLOR else PATH_FALL_COLOR
            out.add(nextLine(from, path[i + 1], graph, color, PATH_THICKNESS))
        }

        if (!brain.hasLink) return
        out.add(
            nextLine(brain.currentLinkStart, brain.currentLinkEnd, graph, CURRENT_LINK_COLOR, CURRENT_LINK_THICKNESS)
        )
    }

    private fun nextNode(graph: GroundGraph, node: Int): GameRectangle {
        if (nodes.size <= nodeCount) nodes.add(GameRectangle())
        val rectangle = nodes[nodeCount++]
        val size = NODE_SIZE * graph.cellSize
        rectangle.setSize(size, size)
        rectangle.setCenter(centerX(graph, graph.nodeX(node)), centerY(graph, graph.nodeY(node)))
        rectangle.drawingColor = NODE_COLOR
        return rectangle
    }

    private fun nextLine(from: PathStep, to: PathStep, graph: GroundGraph, color: Color, thickness: Float?) =
        nextLine(from.column, from.row, to.column, to.row, graph, color, thickness)

    private fun nextLine(
        fromColumn: Int,
        fromRow: Int,
        toColumn: Int,
        toRow: Int,
        graph: GroundGraph,
        color: Color,
        thickness: Float?
    ): GameLine {
        if (lines.size <= lineCount) lines.add(GameLine())
        val line = lines[lineCount++]
        line.set(centerX(graph, fromColumn), centerY(graph, fromRow), centerX(graph, toColumn), centerY(graph, toRow))
        line.drawingColor = color
        if (thickness == null) line.drawingRenderType = GameLine.GameLineRenderingType.LINE
        else {
            line.drawingRenderType = GameLine.GameLineRenderingType.RECT_LINE
            line.drawingThickness = thickness
        }
        return line
    }

    private fun centerX(graph: GroundGraph, column: Int) = (column + 0.5f) * graph.cellSize

    private fun centerY(graph: GroundGraph, row: Int) = (row + 0.5f) * graph.cellSize
}
