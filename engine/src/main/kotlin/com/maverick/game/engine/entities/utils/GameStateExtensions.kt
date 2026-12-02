package com.maverick.game.engine.entities.utils

import com.maverick.game.engine.difficulty.DifficultyMode
import com.maverick.game.engine.state.GameState

val GameState.hardMode: Boolean
    get() = getDifficultyMode() == DifficultyMode.HARD
