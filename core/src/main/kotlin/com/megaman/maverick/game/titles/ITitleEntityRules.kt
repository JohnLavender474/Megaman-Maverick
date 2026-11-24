package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

interface ITitleEntityRules {

    fun addPlayerDamage(
        services: MegaServices,
        fallbackDamage: (MegaGameEntity) -> Int,
        out: ObjectMap<String, DamageNegotiation>
    )
}
