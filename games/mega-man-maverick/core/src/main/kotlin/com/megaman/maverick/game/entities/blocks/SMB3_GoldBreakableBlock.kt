package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices

class SMB3_GoldBreakableBlock(services: MegaServices): BreakableBlock(services) {

    companion object {
        const val TAG = "SMB3_GoldBreakableBlock"
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.TYPE, SMB3_GOLD_TYPE)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
    }
}
