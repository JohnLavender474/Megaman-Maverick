package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array

class PathResult {

    private val steps = Array<PathStep>()

    var size = 0
        private set
    var searchCount = 0
        internal set
    var goalColumn = 0
    var goalRow = 0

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
    }
}
