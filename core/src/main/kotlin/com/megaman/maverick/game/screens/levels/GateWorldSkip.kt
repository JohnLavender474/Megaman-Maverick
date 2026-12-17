package com.megaman.maverick.game.screens.levels

import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem
import com.megaman.maverick.game.entities.isDecoration

/**
 * While a gate runs, the world skips every entity but decorations, so the rain keeps falling and splashing. [end]
 * clears only this rule: a boss fill that set its own rule during the gate keeps it.
 */
object GateWorldSkip {

    private val skippedDuringGate: (IGameEntity) -> Boolean = { !it.isDecoration }

    fun begin(world: GameSystem) {
        if (world.isEntitySkipped == null) world.isEntitySkipped = skippedDuringGate
    }

    fun end(world: GameSystem) {
        if (world.isEntitySkipped === skippedDuringGate) world.isEntitySkipped = null
    }
}
