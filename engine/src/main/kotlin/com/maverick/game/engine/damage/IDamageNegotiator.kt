package com.maverick.game.engine.damage

import com.maverick.game.engine.damage.IDamagerEntity

interface IDamageNegotiator {

    fun get(damager: IDamagerEntity): Int
}
