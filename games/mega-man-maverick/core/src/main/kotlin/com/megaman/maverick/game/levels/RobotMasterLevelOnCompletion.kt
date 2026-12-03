package com.megaman.maverick.game.levels

import com.megaman.maverick.game.screens.ScreenEnum
import com.maverick.game.engine.levels.LevelState

object RobotMasterLevelOnCompletion : (LevelState) -> String {

    override fun invoke(levelState: LevelState) =
        if (levelState.weaponsAttained != null) ScreenEnum.GET_WEAPONS_SCREEN.name
        else ScreenEnum.SAVE_GAME_SCREEN.name
}
