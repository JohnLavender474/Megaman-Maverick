package com.megaman.maverick.game.players

import com.maverick.game.engine.MegaServices
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.entities.protoman.PROTOMAN_LOADOUT
import com.megaman.maverick.game.entities.protoman.Protoman
import com.maverick.game.engine.players.CharacterLoadout
import com.maverick.game.engine.players.IPlayerCharacter

enum class MaverickCharacter : IPlayerCharacter {
    MEGAMAN {
        override val loadout: CharacterLoadout<*>
            get() = MEGAMAN_LOADOUT

        override fun create(services: MegaServices) = Megaman(services)
    },
    PROTOMAN {
        override val loadout: CharacterLoadout<*>
            get() = PROTOMAN_LOADOUT

        override fun create(services: MegaServices) = Protoman(services)
    }
}
