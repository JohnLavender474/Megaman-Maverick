package com.maverick.game.engine.entities

import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.contracts.MegaGameEntity

interface EntityKey<T : MegaGameEntity> {

    fun create(services: MegaServices): T
}
