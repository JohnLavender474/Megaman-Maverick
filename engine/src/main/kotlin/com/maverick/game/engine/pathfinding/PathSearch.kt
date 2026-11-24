package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

internal class PathSearch(
    val component: PathfindingComponent,
    private val callable: Callable<IPathWriter>
) {

    private var future: Future<IPathWriter>? = null

    val runsInline: Boolean
        get() = component.strategy.runsInline

    val isDone: Boolean
        get() = future!!.isDone

    fun runNow() {
        component.apply(callable.call())
    }

    fun submit(executor: ExecutorService) {
        future = executor.submit(callable)
    }

    fun applyResult() {
        component.apply(future!!.get())
    }

    fun cancel() {
        future?.cancel(true)
    }
}
