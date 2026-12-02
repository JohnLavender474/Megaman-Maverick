package com.megaman.maverick.game.entities.megamanx

import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.players.CharacterLoadout
import com.megaman.maverick.game.players.IPlayerCharacter

object MegamanXCharacter : IPlayerCharacter {

    override val name = "X"

    override val loadout: CharacterLoadout<*>
        get() = MEGAMAN_X_LOADOUT

    override fun create(services: MegaServices) = MegamanX(services)

    override fun toString() = name
}
