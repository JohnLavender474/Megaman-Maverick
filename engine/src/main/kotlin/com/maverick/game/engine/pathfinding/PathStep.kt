package com.maverick.game.engine.pathfinding

class PathStep {

    var column = 0
    var row = 0
    var move = PathMove.NONE

    fun set(column: Int, row: Int, move: PathMove): PathStep {
        this.column = column
        this.row = row
        this.move = move
        return this
    }
}
