package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.drawables.shapes.IDrawableShape

interface IPathDebugLines {

    fun addPathDebugLines(cellSize: Float, out: Array<IDrawableShape>)
}
