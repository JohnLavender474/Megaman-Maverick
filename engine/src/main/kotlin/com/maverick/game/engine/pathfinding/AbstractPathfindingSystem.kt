package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem

abstract class AbstractPathfindingSystem(
    protected val diagnostics: RuntimeDiagnostics? = null,
    private val pathDebugConsumer: ((Any) -> Unit)? = null
): GameSystem(PathfindingComponent::class) {

    companion object {
        const val TAG = "AbstractPathfindingSystem"
    }

    private val searches = Array<PathSearch<*>>()

    internal abstract fun handleSearches(searches: Array<PathSearch<*>>)

    protected open fun shouldPerformPathfinding(component: PathfindingComponent<*>) = true

    final override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        if (!on) return

        diagnostics?.beginEntry("AbstractPathfindingSystem")

        searches.clear()
        entities.forEach { entity ->
            try {
                val component = entity.getComponent(PathfindingComponent::class) ?: return@forEach

                val currentPath = component.consumeCurrentPath()
                if (currentPath != null) pathDebugConsumer?.invoke(currentPath)

                val updateIntervalTimer = component.intervalTimer
                updateIntervalTimer.update(delta)
                if (!updateIntervalTimer.isFinished()) return@forEach
                updateIntervalTimer.reset()

                if (!component.doUpdate()) return@forEach
                if (!shouldPerformPathfinding(component)) return@forEach

                searches.add(component.startSearch())
            } catch (e: Exception) {
                throw Exception("Exception occurred while processing pathfinding for entity: $entity", e)
            }
        }

        handleSearches(searches)
        searches.clear()

        diagnostics?.endEntry()
    }
}
