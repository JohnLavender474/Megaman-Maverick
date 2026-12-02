package com.megaman.maverick.game.entities

import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

interface EntityKey<T : MegaGameEntity> {

    fun create(services: MegaServices): T
}
