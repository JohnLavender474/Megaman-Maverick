package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.pathfinding.IPathDebugLines

class GroundPath : IPathDebugLines {

    val links = Array<GroundLink>()

    internal var graph: GroundGraph? = null

    var searchCount = 0
        internal set
    var goalColumn = 0
        internal set
    var goalRow = 0
        internal set

    private val debugLines = Array<GameLine>()

    override fun addPathDebugLines(cellSize: Float, out: Array<IDrawableShape>) {
        val graph = graph ?: return
        val halfCell = cellSize / 2f
        for (i in 0 until links.size) {
            val link = links[i]
            if (debugLines.size <= i) debugLines.add(GameLine())
            val line = debugLines[i]
            line.set(
                graph.nodeX(link.from) * cellSize + halfCell,
                graph.nodeY(link.from) * cellSize + halfCell,
                graph.nodeX(link.to) * cellSize + halfCell,
                graph.nodeY(link.to) * cellSize + halfCell
            )
            line.drawingColor = when (link.kind) {
                GroundLinkKind.WALK -> Color.GREEN
                GroundLinkKind.FALL -> Color.ORANGE
            }
            out.add(line)
        }
    }
}
