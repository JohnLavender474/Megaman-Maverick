package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.objects.Properties
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.addFixtureLabel
import com.megaman.maverick.game.world.body.setReceiver

class BossArenaWall(services: MegaServices) : Block(services) {

    companion object {
        const val TAG = "BossArenaWall"
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        blockFixture.addFixtureLabel(FixtureLabel.NO_PROJECTILE_COLLISION)
        blockFixture.setReceiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION) { projectile, _ ->
            projectile.owner !is AbstractBoss
        }
    }
}
