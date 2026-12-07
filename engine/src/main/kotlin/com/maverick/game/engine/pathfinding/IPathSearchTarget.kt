package com.maverick.game.engine.pathfinding

fun interface IPathSearchTarget {

    fun apply(writer: IPathWriter)
}
