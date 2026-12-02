package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.entities.isAnyBehaviorActive
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.behaviors.BehaviorType
import com.maverick.game.engine.controllers.MegaControllerButton
import com.maverick.game.engine.entities.blocks.AbstractBlock

class GroundSlideBlocker(services: MegaServices): AbstractBlock(services) {

    companion object {
        const val TAG = "GroundSlideBlock"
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

    override fun defineBodyComponent(): BodyComponent {
        val component = super.defineBodyComponent()
        component.body.preProcess.put(ConstKeys.ACTIVE) {
            val active = isActive()
            body.physics.collisionOn = active
            body.forEachFixture { it.setActive(active) }
        }
        return component
    }

    // TODO: a slide by one player turns the block off for all players; a rule for each player is not done (item 047)
    private fun isActive() = !players.anyLive {
        it.isAnyBehaviorActive(BehaviorType.GROUND_SLIDING, BehaviorType.CROUCHING) ||
            it.input.isPressed(MegaControllerButton.DOWN)
    }
}
