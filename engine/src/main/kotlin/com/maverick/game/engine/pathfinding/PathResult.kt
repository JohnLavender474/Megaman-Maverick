package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array

class PathResult {

    companion object {
        private const val CELL_CENTER = 0.5f
    }

    private val steps = Array<PathStep>()

    var size = 0
        private set
    var searchCount = 0
        internal set
    var goalColumn = 0
    var goalRow = 0

    /** The point of a step in its cell, as a part of the cell size: the center, or 0 for the lower left corner. */
    var stepAnchor = CELL_CENTER

    operator fun get(index: Int): PathStep {
        if (index < 0 || index >= size) throw IndexOutOfBoundsException("Step index $index is outside 0 until $size")
        return steps[index]
    }

    fun addStep(column: Int, row: Int, move: PathMove) {
        if (steps.size <= size) steps.add(PathStep())
        steps[size++].set(column, row, move)
    }

    fun clear() {
        size = 0
        stepAnchor = CELL_CENTER
    }
}
