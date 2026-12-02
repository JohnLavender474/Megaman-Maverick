package com.megaman.maverick.game.levels

import com.maverick.game.engine.state.GameState

object LevelUtils {

    fun isInfernoManLevelFrozen(state: GameState) = state.isLevelCompleted(MaverickLevels.GLACIER_MAN) &&
        !state.isLevelCompleted(MaverickLevels.INFERNO_MAN)
}
