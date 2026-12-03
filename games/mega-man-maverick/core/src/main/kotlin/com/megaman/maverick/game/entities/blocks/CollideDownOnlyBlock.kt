package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.world.body.BodyLabel
import com.maverick.game.engine.world.body.FixtureLabel
import com.maverick.game.engine.entities.blocks.Block

class CollideDownOnlyBlock(services: MegaServices): Block(services) {

    companion object {
        const val TAG = "CollideDownOnlyBlock"

        private val BODY_LABELS = objectSetOf(
            BodyLabel.COLLIDE_DOWN_ONLY
        )

        private val FIXTURE_LABELS = objectSetOf(
            FixtureLabel.NO_SIDE_TOUCHIE,
            FixtureLabel.NO_PROJECTILE_COLLISION,
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.BODY_LABELS, BODY_LABELS)
        spawnProps.put(ConstKeys.FIXTURE_LABELS, FIXTURE_LABELS)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
    }
}
