package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.maverick.game.engine.world.body.FixtureLabel
import com.maverick.game.engine.world.body.Receivers
import com.maverick.game.engine.world.body.setReceiver
import com.maverick.game.engine.entities.blocks.Block

class AsteroidSpawnersBlock(services: MegaServices) : Block(services) {

    companion object {
        const val TAG = "AsteroidSpawnersBlock"
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(
            ConstKeys.FIXTURE_LABELS, objectSetOf(
                FixtureLabel.NO_PROJECTILE_COLLISION, FixtureLabel.NO_SIDE_TOUCHIE
            )
        )
        spawnProps.put(ConstKeys.BLOCK_FILTERS, objectSetOf(Asteroid.TAG))
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        blockFixture.setReceiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION) { projectile, _ ->
            isExceptionForNoProjectileCollision(projectile)
        }
    }

    private fun isExceptionForNoProjectileCollision(projectile: IProjectileEntity) = projectile is MoonScythe
}
