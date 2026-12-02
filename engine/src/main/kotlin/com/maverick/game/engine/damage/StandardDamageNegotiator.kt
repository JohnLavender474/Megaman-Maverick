package com.megaman.maverick.game.damage

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.MegaServices
import kotlin.reflect.KClass

class StandardDamageNegotiator(
    private val services: MegaServices,
    val overrides: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?> = ObjectMap()
) : IDamageNegotiator {

    override fun get(damager: IDamagerEntity): Int {
        val key = damager::class
        return when {
            overrides.containsKey(key) -> overrides[key]?.get(damager) ?: 0
            damager is ISizable -> services.sizeDamage.get(damager.size, damager)
            else -> 0
        }
    }
}
