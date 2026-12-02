package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import kotlin.reflect.KClass

interface ITitleEntityRules {

    fun addPlayerDamage(
        services: MegaServices,
        fallbackDamage: (MegaGameEntity) -> Int,
        out: ObjectMap<String, DamageNegotiation>
    )

    fun addBossDamage(out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>)
}
