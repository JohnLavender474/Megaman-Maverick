package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.state.MudReaction
import com.megaman.maverick.game.entities.state.mudReaction
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.addBlockFilter
import com.megaman.maverick.game.world.body.addBodyLabel
import com.megaman.maverick.game.world.body.addFixtureLabel
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver

/** The top of a `Mud` that only skaters (`MudReaction.SKATE`) stand on; every other entity passes through it. */
class MudSurface(services: MegaServices) : Block(services) {

    companion object {
        const val TAG = "MudSurface"
    }

    private val skipNonSkater: (IGameEntity, IGameEntity) -> Boolean = { entity, _ -> entity.mudReaction != MudReaction.SKATE }
    private val contactOnlySkater: (IFixture) -> Boolean = { it.getEntity().mudReaction == MudReaction.SKATE }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.addBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)
        blockFixture.addFixtureLabel(FixtureLabel.NO_PROJECTILE_COLLISION)
        body.addBlockFilter(skipNonSkater)
        blockFixture.setReceiver(Receivers.FILTER, contactOnlySkater)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        blockFixture.removeProperty(Receivers.FILTER)
    }
}
