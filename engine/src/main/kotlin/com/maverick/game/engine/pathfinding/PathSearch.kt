package com.maverick.game.engine.pathfinding

import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

internal class PathSearch(
    val target: IPathSearchTarget,
    private val callable: Callable<IPathWriter>
) {

    private var future: Future<IPathWriter>? = null

    val isDone: Boolean
        get() = future!!.isDone

    fun runNow() {
        target.apply(callable.call())
    }

    fun submit(executor: ExecutorService) {
        future = executor.submit(callable)
    }

    fun applyResult() {
        target.apply(future!!.get())
    }

    fun cancel() {
        future?.cancel(true)
    }
}
