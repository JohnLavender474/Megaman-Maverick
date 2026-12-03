package com.megaman.maverick.game.entities.sensors

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.megaman.maverick.game.levels.MaverickLevels
import com.maverick.game.engine.utils.extensions.getRotatedBounds
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.entities.sensors.Death

class InfernoDeath(services: MegaServices) : Death(services) {

    companion object {
        const val TAG = "InfernoDeath"
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false
        if (services.gameState.isLevelCompleted(MaverickLevels.INFERNO_MAN)) return true
        return !services.gameState.isLevelCompleted(MaverickLevels.GLACIER_MAN)
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.INSTANT, true)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
    }

    override fun isActive() = body.getBounds().overlaps(services.gameCamera.getRotatedBounds())
}
