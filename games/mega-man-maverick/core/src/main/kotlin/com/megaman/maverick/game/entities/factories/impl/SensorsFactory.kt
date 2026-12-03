package com.megaman.maverick.game.entities.factories.impl

import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.factories.EntityFactory
import com.maverick.game.engine.entities.factories.GameEntityPoolCreator
import com.maverick.game.engine.entities.sensors.Death
import com.maverick.game.engine.entities.sensors.Gate

class SensorsFactory(private val services: MegaServices) : EntityFactory() {

    companion object {
        const val TAG = "SensorsFactory"
        const val GATE = "Gate"
        const val DEATH = "Death"
    }

    override fun init(vararg params: Any) {
        pools.put(GATE, GameEntityPoolCreator.create { Gate(services) })
        pools.put(DEATH, GameEntityPoolCreator.create { Death(services) })
    }

    override fun fetch(key: Any?) = pools.get(key)?.fetch()
}
