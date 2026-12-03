package com.maverick.game.engine.entities.hazards

import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.AbstractBoss
import com.maverick.game.engine.entities.contracts.IHazard
import com.maverick.game.engine.entities.contracts.MegaGameEntity

class ViewEdgeHazard(services: MegaServices) : MegaGameEntity(services), IHazard, IDamagerEntity {

    companion object {
        const val TAG = "ViewEdgeHazard"
    }

    var damage = 0

    override fun getDamageToMegaman() = damage

    override fun onBossDefeated(boss: AbstractBoss) {}

    override fun getType() = EntityType.HAZARD
}
