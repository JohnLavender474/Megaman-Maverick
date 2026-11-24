package com.maverick.game.engine.pathfinding

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics

class SimplePathfindingSystem(
    diagnostics: RuntimeDiagnostics? = null,
    pathDebugConsumer: ((Any) -> Unit)? = null
) : AbstractPathfindingSystem(diagnostics, pathDebugConsumer) {

    override fun handleSearches(searches: Array<PathSearch<*>>) {
        diagnostics?.beginEntry("SimplePathfindingSystem.handleEntries")

        searches.forEach { it.runNow() }

        diagnostics?.endEntry()
    }
}
