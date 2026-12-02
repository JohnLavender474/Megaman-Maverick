package com.maverick.game.engine.screens.levels.events

import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.contracts.AbstractBoss

class BossSpawnEventHandler(private val game: MegamanMaverickGame) {

    companion object {
        const val TAG = "BossSpawnEventHandler"
    }

    fun init(bossName: String, bossSpawnProps: Properties): AbstractBoss {
        val boss = MegaEntityFactory.fetch(game.services.entityClassResolver.resolve(EntityType.BOSS, bossName))!! as AbstractBoss

        boss.spawn(bossSpawnProps)

        return boss
    }
}
