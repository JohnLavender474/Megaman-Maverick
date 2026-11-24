package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

internal class PathSearch<R : Any>(
    val component: PathfindingComponent<R>,
    private val callable: Callable<R>
) {

    private var future: Future<R>? = null

    val runsInline: Boolean
        get() = component.strategy.runsInline

    val isDone: Boolean
        get() = future!!.isDone

    fun runNow() {
        component.currentPath = callable.call()
    }

    fun submit(executor: ExecutorService) {
        future = executor.submit(callable)
    }

    fun applyResult() {
        component.currentPath = future!!.get()
    }

    fun cancel() {
        future?.cancel(true)
    }
}
