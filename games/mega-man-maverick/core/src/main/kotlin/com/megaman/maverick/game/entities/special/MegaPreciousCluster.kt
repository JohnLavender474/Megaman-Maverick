package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.state.TagsComponent

// I was kinda dumb when writing the code for PreciousGemCluster, and I ended up writing a lot of the logic so that it
// is tightly coupled to Precious Woman. Rather than try to refactor that class to be more reusable, instead I've opted
// to write this new class which will be used by Megaman.
class MegaPreciousCluster(services: MegaServices): MegaGameEntity(services) {

    companion object {
        const val TAG = "PreciousCluster"
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    override fun getType() = EntityType.SPECIAL

    override fun defineTagsComponent() = TagsComponent(TAG)
}
