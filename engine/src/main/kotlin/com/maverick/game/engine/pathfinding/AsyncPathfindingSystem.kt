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
    diagnostics: RuntimeDiagnostics? = null,
    pathDebugConsumer: ((Any) -> Unit)? = null
) : AbstractPathfindingSystem(diagnostics, pathDebugConsumer) {

    companion object {
        const val TAG = "PathfindingSystem"
        const val DEFAULT_TIMEOUT = 500L
        val DEFAULT_TIMEOUT_UNIT = TimeUnit.MILLISECONDS
    }

    private val executors = Executors.newCachedThreadPool()
    private val futureMap = OrderedMap<PathfindingComponent<*>, PathSearch<*>>()
    private val submitTimeMap = OrderedMap<PathfindingComponent<*>, Long>()
    private val completedComponents = Queue<PathfindingComponent<*>>()

    private val timeoutMillis
        get() = timeoutParams.timeoutUnit.toMillis(timeoutParams.timeout)

    override fun shouldPerformPathfinding(component: PathfindingComponent<*>) = !futureMap.containsKey(component)

    override fun onEntityLeft(entity: IGameEntity) {
        val component = entity.getComponent(PathfindingComponent::class) ?: return
        futureMap.remove(component)?.cancel()
        submitTimeMap.remove(component)
    }

    override fun handleSearches(searches: Array<PathSearch<*>>) {
        diagnostics?.beginEntry("AsyncPathfindingSystem.handleEntries")

        searches.forEach { search ->
            val component = search.component
            when {
                search.runsInline -> search.runNow()
                !futureMap.containsKey(component) -> {
                    search.submit(executors)
                    futureMap.put(component, search)
                    submitTimeMap.put(component, System.currentTimeMillis())
                }
            }
        }

        futureMap.forEach {
            val component = it.key
            val search = it.value
            when {
                search.isDone -> {
                    try {
                        search.applyResult()
                    } catch (e: Exception) {
                        search.cancel()
                        GameLogger.error(TAG, "Exception occurred while processing future task: ${e.message}")
                    } finally {
                        submitTimeMap.remove(component)
                        completedComponents.addLast(component)
                    }
                }
                // TODO: the timeout and the apply frame use the wall clock and thread speed, not the tick (item 010)
                System.currentTimeMillis() - (submitTimeMap[component] ?: 0L) > timeoutMillis -> {
                    search.cancel()
                    submitTimeMap.remove(component)
                    completedComponents.addLast(component)
                }
            }
        }

        while (!completedComponents.isEmpty) {
            val completedComponent = completedComponents.removeFirst()
            futureMap.remove(completedComponent)
        }

        diagnostics?.endEntry()
    }

    override fun dispose() {
        if (!executors.isShutdown) executors.shutdown()
    }
}

