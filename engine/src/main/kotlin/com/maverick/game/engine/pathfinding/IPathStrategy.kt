package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable

interface IPathStrategy {

    fun search(): Callable<IPathWriter>
}
