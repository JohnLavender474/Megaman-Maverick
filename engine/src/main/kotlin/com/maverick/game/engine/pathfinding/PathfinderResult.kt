package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.interfaces.IPropertizable
import com.maverick.game.engine.common.objects.IntPair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.drawables.shapes.IDrawableShape

data class PathfinderResult(
    val path: Array<IntPair>?,
    override val properties: Properties = Properties()
) : IPropertizable, IPathDebugLines {

    override fun addPathDebugLines(cellSize: Float, out: Array<IDrawableShape>) {
        val path = path ?: return
        val halfCell = cellSize / 2f
        for (i in 0 until path.size - 1) {
            val node1 = path[i]
            val node2 = path[i + 1]
            out.add(
                GameLine(
                    node1.x * cellSize + halfCell,
                    node1.y * cellSize + halfCell,
                    node2.x * cellSize + halfCell,
                    node2.y * cellSize + halfCell
                )
            )
        }
    }
}
