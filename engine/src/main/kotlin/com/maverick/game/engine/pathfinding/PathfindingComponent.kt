package com.maverick.game.engine.pathfinding

import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.components.IGameComponent

class PathfindingComponent<R : Any>(
    var strategy: IPathStrategy<R>,
    var consumer: (R) -> Unit,
    var doUpdate: () -> Boolean = { true },
    var intervalTimer: Timer = Timer(DEFAULT_UPDATE_INTERVAL)
) : IGameComponent {

    companion object {
        const val DEFAULT_UPDATE_INTERVAL = 0.1f
    }

    internal var currentPath: R? = null

    internal fun consumeCurrentPath(): R? {
        val path = currentPath ?: return null
        consumer(path)
        return path
    }

    internal fun startSearch() = PathSearch(this, strategy.search())

    override fun reset() {
        currentPath = null
        intervalTimer.reset()
    }
}
