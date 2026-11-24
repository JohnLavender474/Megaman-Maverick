package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable

interface IPathStrategy<R : Any> {

    val runsInline: Boolean
        get() = false

    fun search(): Callable<R>
}
