package com.megaman.maverick.game.pathfinding

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

class PathDebugShapes(private val skip: (MegaGameEntity) -> Boolean) {

    companion object {
        private val FLY_COLOR = Color.RED
        private val WALK_COLOR = Color.GREEN
        private val FALL_COLOR = Color.ORANGE
    }

    private val lines = Array<GameLine>()
    private var lineCount = 0
    private var out: Array<IDrawableShape>? = null
    private val addEntityShapes: (MegaGameEntity) -> Unit = { entity ->
        if (!skip(entity)) entity.getComponent(PathfindingComponent::class)?.result?.let { addPathShapes(it, out!!) }
    }

    fun addShapes(out: Array<IDrawableShape>) {
        lineCount = 0
        this.out = out
        MegaGameEntities.forEach(addEntityShapes)
        this.out = null
    }

    private fun addPathShapes(result: PathResult, out: Array<IDrawableShape>) {
        for (i in 0 until result.size - 1) {
            val from = result[i]
            val to = result[i + 1]
            if (lines.size <= lineCount) lines.add(GameLine())
            val line = lines[lineCount++]
            line.set(
                position(cell = from.column, anchor = result.stepAnchor),
                position(cell = from.row, anchor = result.stepAnchor),
                position(cell = to.column, anchor = result.stepAnchor),
                position(cell = to.row, anchor = result.stepAnchor)
            )
            line.drawingColor = colorOf(from.move)
            out.add(line)
        }
    }

    private fun colorOf(move: PathMove) = when (move) {
        PathMove.WALK -> WALK_COLOR
        PathMove.FALL -> FALL_COLOR
        PathMove.FLY, PathMove.NONE -> FLY_COLOR
    }

    private fun position(cell: Int, anchor: Float) = (cell + anchor) * ConstVals.PPM
}
