package com.maverick.game.engine.pathfinding

import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.components.IGameComponent

class PathfindingComponent(
    var strategy: IPathStrategy,
    var consumer: (PathResult) -> Unit,
    var doUpdate: () -> Boolean = { true },
    var intervalTimer: Timer = Timer(DEFAULT_UPDATE_INTERVAL)
) : IGameComponent, IPathSearchTarget {

    companion object {
        const val DEFAULT_UPDATE_INTERVAL = 0.1f
    }

    private val currentResult = PathResult()
    private var hasResult = false

    val result: PathResult?
        get() = if (hasResult) currentResult else null

    override fun apply(writer: IPathWriter) {
        currentResult.clear()
        writer.writeTo(currentResult)
        currentResult.searchCount++
        hasResult = true
    }

    internal fun consumeCurrentPath() {
        if (hasResult) consumer(currentResult)
    }

    internal fun startSearch() = PathSearch(this, strategy.search())

    override fun reset() {
        hasResult = false
        currentResult.clear()
        intervalTimer.reset()
    }
}
