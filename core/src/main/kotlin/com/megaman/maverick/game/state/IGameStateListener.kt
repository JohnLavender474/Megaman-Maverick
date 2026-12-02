package com.megaman.maverick.game.state

import com.megaman.maverick.game.state.MegaEnhancement
import com.megaman.maverick.game.state.MegaHealthTank
import com.megaman.maverick.game.state.MegaHeartTank
import com.megaman.maverick.game.levels.LevelDefinition

interface IGameStateListener {

    fun onAddLevelCompleted(level: LevelDefinition) {}

    fun onRemoveLevelCompleted(level: LevelDefinition) {}

    fun onAddHeartTank(heartTank: MegaHeartTank) {}

    fun onRemoveHeartTank(heartTank: MegaHeartTank) {}

    fun onPutHealthTank(healthTank: MegaHealthTank) {}

    fun onRemoveHealthTank(healthTank: MegaHealthTank) {}

    fun onAddHealthToHealthTank(healthTank: MegaHealthTank, value: Int) {}

    fun onRemoveHealthFromHealthTank(healthTank: MegaHealthTank, value: Int) {}

    fun onAddEnhancement(enhancement: MegaEnhancement) {}

    fun onRemoveEnhancement(enhancement: MegaEnhancement) {}

    fun onAddCurrency(value: Int) {}

    fun onRemoveCurrency(value: Int) {}
}
