package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.behaviors.AbstractBehaviorImpl
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megamanx.MegamanX
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense

enum class PlayerPlace { WALL, AIR, GROUND, LADDER }

/** The player of [MetRig] is not in its engine: it stays where a test puts it, and no contact hits it. */
class MetWallPlayer(private val rig: MetRig) {

    private class HeldBehavior(private val isHeld: () -> Boolean) : AbstractBehaviorImpl() {
        override fun isActive() = isHeld()
        override fun evaluate(delta: Float) = isHeld()
    }

    private var player = rig.player

    var place = PlayerPlace.GROUND
        set(value) {
            field = value
            player.body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = value == PlayerPlace.GROUND
            )
        }
    val width = player.body.getWidth() / MET_PPM
    val centerX: Float
        get() = player.body.getX() / MET_PPM + width / 2f
    val feetY: Float
        get() = player.body.getY() / MET_PPM

    init {
        addBehaviors()
        place = PlayerPlace.GROUND
    }

    fun moveTo(centerX: Float, feetY: Float) {
        player.body.setX((centerX - width / 2f) * MET_PPM)
        player.body.setY(feetY * MET_PPM)
    }

    fun replaceWithOtherPlayer() {
        val oldX = centerX
        val oldY = feetY
        rig.players.unregister(PlayerSlot(0))
        player = MegamanX(rig.services)
        player.existenceState = EntityExistenceState.LIVE
        player.addComponent(player.defineBodyComponent())
        player.addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
        rig.players.register(
            slot = PlayerSlot(0),
            entity = player
        )
        addBehaviors()
        place = place
        moveTo(
            centerX = oldX,
            feetY = oldY
        )
    }

    fun touches(met: Met) = player.body.getBounds(GameRectangle()).overlaps(met.body.getBounds(GameRectangle()))

    private fun addBehaviors() {
        val behaviors = BehaviorsComponent()
        behaviors.addBehavior(
            key = BehaviorType.WALL_SLIDING,
            behavior = HeldBehavior { place == PlayerPlace.WALL }
        )
        behaviors.addBehavior(
            key = BehaviorType.CLIMBING,
            behavior = HeldBehavior { place == PlayerPlace.LADDER }
        )
        player.addComponent(behaviors)
    }
}
