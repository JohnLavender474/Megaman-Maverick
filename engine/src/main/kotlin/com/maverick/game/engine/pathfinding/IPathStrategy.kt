package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable

interface IPathStrategy {

    val runsInline: Boolean
        get() = false

    fun search(): Callable<IPathWriter>
}
