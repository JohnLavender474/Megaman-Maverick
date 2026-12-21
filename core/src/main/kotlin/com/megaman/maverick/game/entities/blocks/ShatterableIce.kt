package com.megaman.maverick.game.entities.blocks

import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.explosions.IceShard
import com.megaman.maverick.game.entities.explosions.SeaMineBlast
import com.megaman.maverick.game.entities.projectiles.SubmarineMissile
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setReceiver

abstract class ShatterableIce(services: MegaServices) : IceBlock(services), ISpritesEntity, IAudioEntity {

    companion object {
        const val TAG = "ShatterableIce"
    }

    override fun init(vararg params: Any) {
        super.init()
        addComponent(AudioComponent())
    }

    protected abstract fun hitByOtherProjectile(projectile: IProjectileEntity)

    protected fun shatter() {
        if (!existenceState.liveAfterUpdate) return
        GameLogger.debug(TAG, "shatter()")
        IceShard.spawn5(body.getCenter())
        destroy()
    }

    override fun defineBodyComponent(): BodyComponent {
        val component = super.defineBodyComponent()
        component.body.forEachFixture { fixture ->
            if (fixture.getType() == FixtureType.SHIELD) fixture.setReceiver(Receivers.HIT_BY_PROJECTILE) {
                if (it is SubmarineMissile) shatter() else hitByOtherProjectile(it)
            }
        }
        blockFixture.setReceiver(Receivers.HIT_BY_EXPLOSION) { if (it is SeaMineBlast) shatter() }
        return component
    }
}
