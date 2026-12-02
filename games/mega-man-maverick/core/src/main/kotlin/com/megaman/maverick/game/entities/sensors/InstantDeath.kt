package com.megaman.maverick.game.entities.sensors

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.sensors.Death

class InstantDeath(services: MegaServices): Death(services) {

    companion object {
        const val TAG = "InstantDeath"
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.INSTANT, true)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
    }
}
