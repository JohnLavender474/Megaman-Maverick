package com.maverick.game.engine.entities.megamanx

import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.players.CharacterLoadout
import com.maverick.game.engine.players.IPlayerCharacter

object MegamanXCharacter : IPlayerCharacter {

    override val name = "X"

    override val loadout: CharacterLoadout<*>
        get() = MEGAMAN_X_LOADOUT

    override fun create(services: MegaServices) = MegamanX(services)

    override fun toString() = name
}
