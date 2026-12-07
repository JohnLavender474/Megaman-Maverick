package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.entities.IGameEntity
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class TimeoutParams(val timeout: Long, val timeoutUnit: TimeUnit)

class AsyncPathfindingSystem(
    private val timeoutParams: TimeoutParams = TimeoutParams(
        DEFAULT_TIMEOUT,
        DEFAULT_TIMEOUT_UNIT
    ),
    diagnostics: RuntimeDiagnostics? = null
) : AbstractPathfindingSystem(diagnostics) {

    companion object {
        const val TAG = "PathfindingSystem"
        const val DEFAULT_TIMEOUT = 500L
        val DEFAULT_TIMEOUT_UNIT = TimeUnit.MILLISECONDS
    }

    private val executors = Executors.newCachedThreadPool()
    private val futureMap = OrderedMap<IPathSearchTarget, PathSearch>()
    private val submitTimeMap = OrderedMap<IPathSearchTarget, Long>()
    private val completedTargets = Queue<IPathSearchTarget>()

    private val timeoutMillis
        get() = timeoutParams.timeoutUnit.toMillis(timeoutParams.timeout)

    override fun shouldPerformPathfinding(component: PathfindingComponent) = !futureMap.containsKey(component)

    override fun onEntityLeft(entity: IGameEntity) {
        val component = entity.getComponent(PathfindingComponent::class) ?: return
        futureMap.remove(component)?.cancel()
        submitTimeMap.remove(component)
    }

    override fun handleSearches(searches: Array<PathSearch>) {
        diagnostics?.beginEntry("AsyncPathfindingSystem.handleEntries")

        searches.forEach { search ->
            val target = search.target
            if (!futureMap.containsKey(target)) {
                search.submit(executors)
                futureMap.put(target, search)
                submitTimeMap.put(target, System.currentTimeMillis())
            }
        }

        futureMap.forEach {
            val target = it.key
            val search = it.value
            when {
                search.isDone -> {
                    try {
                        search.applyResult()
                    } catch (e: Exception) {
                        search.cancel()
                        GameLogger.error(TAG, "Exception occurred while processing future task: ${e.message}")
                    } finally {
                        submitTimeMap.remove(target)
                        completedTargets.addLast(target)
                    }
                }
                // TODO: the timeout and the apply frame use the wall clock and thread speed, not the tick (item 010)
                System.currentTimeMillis() - (submitTimeMap[target] ?: 0L) > timeoutMillis -> {
                    search.cancel()
                    submitTimeMap.remove(target)
                    completedTargets.addLast(target)
                }
            }
        }

        while (!completedTargets.isEmpty) {
            val completedTarget = completedTargets.removeFirst()
            futureMap.remove(completedTarget)
        }

        diagnostics?.endEntry()
    }

    override fun dispose() {
        if (!executors.isShutdown) executors.shutdown()
    }
}

