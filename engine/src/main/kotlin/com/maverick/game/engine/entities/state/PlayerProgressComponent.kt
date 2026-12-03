package com.maverick.game.engine.entities.state

import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.state.MegaHeartTank
import com.maverick.game.engine.state.IGameStateListener

class PlayerProgressComponent(
    private val onHeartTanksChanged: () -> Unit,
    private val onCurrencyAdded: () -> Unit
) : IGameComponent, IGameStateListener {

    override fun onAddHeartTank(heartTank: MegaHeartTank) = onHeartTanksChanged()

    override fun onRemoveHeartTank(heartTank: MegaHeartTank) = onHeartTanksChanged()

    override fun onAddCurrency(value: Int) = onCurrencyAdded()
}
