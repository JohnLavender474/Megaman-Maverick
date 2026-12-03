package com.maverick.game.engine.players

import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.IFreezerEntity
import com.maverick.game.engine.entities.contracts.IOwnable
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.state.FreezeComponent
import com.maverick.game.engine.entities.state.IThawRule
import com.maverick.game.engine.entities.state.PlayPhase
import com.maverick.game.engine.entities.state.PlayPhaseComponent
import com.maverick.game.engine.entities.state.StunComponent
import com.maverick.game.engine.locks.MegaLockGroup

class TestHealthPlayer(services: MegaServices) : TestMegaPlayer(services) {

    val recovery = damageRecovery
    val stun = StunComponent(1f, { true }, {})
    val freeze = FreezeComponent(NeverThaw, {})

    init {
        facing = Facing.RIGHT
        addComponent(defineTagsComponent())
        addComponent(BodyComponent(Body(BodyType.DYNAMIC, width = 32f, height = 48f)))
        addComponent(recovery)
        addComponent(LocksComponent(MegaLockGroup.entries.size))
        addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
        addComponent(stun)
        addComponent(freeze)
        addComponent(definePointsComponent())
        addComponent(AudioComponent())
        damageTimer.setToEnd()
    }

    fun startDamage() = damageTimer.reset()
}

object NeverThaw : IThawRule {
    override fun shouldThaw(delta: Float) = false
    override fun reset() {}
}

class TestFreezer(services: MegaServices) : MegaGameEntity(services), IDamagerEntity, IFreezerEntity {
    override fun getType() = EntityType.PROJECTILE
}

class TestOwnedDamager(services: MegaServices, override var owner: IGameEntity?) : MegaGameEntity(services),
    IOwnable<IGameEntity>, IDamagerEntity {

    init {
        init()
    }

    override fun getType() = EntityType.EXPLOSION
}
