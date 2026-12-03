package com.maverick.game.engine.players

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.AbstractHealthEntity
import com.maverick.game.engine.entities.state.DamageRecoveryComponent
import com.maverick.game.engine.entities.state.FreezeComponent
import com.maverick.game.engine.entities.state.IThawRule
import com.maverick.game.engine.entities.state.PlayPhase
import com.maverick.game.engine.entities.state.PlayPhaseComponent
import com.maverick.game.engine.entities.state.StunComponent
import com.maverick.game.engine.locks.MegaLockGroup

class TestBodyPlayer(services: MegaServices) : AbstractHealthEntity(services), IBodyEntity, IFaceable,
    IEventListener, IPlayer {

    override val damageNegotiator = PlayerDamageNegotiator(this)
    override val eventKeyMask = objectSetOf<Any>()
    override var facing = Facing.RIGHT

    val recovery = DamageRecoveryComponent(1f, 0.1f)
    val stun = StunComponent(1f, { true }, {})
    val freeze = FreezeComponent(NeverThaw, {})

    init {
        addComponent(BodyComponent(Body(BodyType.DYNAMIC, width = 32f, height = 48f)))
        addComponent(recovery)
        addComponent(LocksComponent(MegaLockGroup.entries.size))
        addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
        addComponent(stun)
        addComponent(freeze)
        addComponent(definePointsComponent())
        damageTimer.setToEnd()
    }

    fun startDamage() = damageTimer.reset()

    override fun onEvent(event: Event) {}

    override fun getType() = EntityType.MEGAMAN
}
