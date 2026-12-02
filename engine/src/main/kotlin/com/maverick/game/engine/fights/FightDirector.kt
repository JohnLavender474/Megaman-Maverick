package com.maverick.game.engine.fights

import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.entities.contracts.AbstractBoss
import com.maverick.game.engine.screens.levels.stats.BossHealthHandler

class FightDirector {

    val active: Boolean
        get() = fight != null

    private var fight: Fight? = null

    fun start(
        boss: AbstractBoss,
        plan: FightPlan,
        services: MegaServices,
        bar: BossHealthHandler,
        levelMusic: () -> IMusicAsset?
    ) {
        fight = Fight(boss, plan, services, bar, levelMusic)
    }

    fun update(delta: Float) {
        val fight = fight ?: return
        fight.update(delta)
        if (fight.closed) this.fight = null
    }

    fun cancel() {
        fight?.cancel()
        fight = null
    }
}
