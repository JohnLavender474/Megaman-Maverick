package com.megaman.maverick.game.entities.factories.impl

import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.factories.EntityFactory

class AnimatedMocksFactory(private val services: MegaServices) : EntityFactory() {

    override fun init(vararg params: Any) {
        // TODO
    }

    override fun fetch(key: Any?): MegaGameEntity? {
        // TODO
        return null
    }
}
