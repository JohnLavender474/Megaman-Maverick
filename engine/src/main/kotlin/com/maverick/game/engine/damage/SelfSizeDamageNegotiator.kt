package com.megaman.maverick.game.damage

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import kotlin.reflect.KClass

class SelfSizeDamageNegotiator<T>(
    private val entity: T,
    var overrides: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?> = ObjectMap()
) : IDamageNegotiator where T : MegaGameEntity, T : ISizable {

    override fun get(damager: IDamagerEntity): Int {
        val key = damager::class
        return when {
            overrides.containsKey(key) -> overrides[key]?.get(damager) ?: 0
            else -> entity.services.sizeDamage.get(entity.size, damager)
        }
    }
}
