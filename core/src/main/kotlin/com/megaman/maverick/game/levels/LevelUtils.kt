package com.megaman.maverick.game.levels

import com.megaman.maverick.game.state.GameState

object LevelUtils {

    fun isInfernoManLevelFrozen(state: GameState) = state.isLevelCompleted(MaverickLevels.GLACIER_MAN) &&
        !state.isLevelCompleted(MaverickLevels.INFERNO_MAN)
}
