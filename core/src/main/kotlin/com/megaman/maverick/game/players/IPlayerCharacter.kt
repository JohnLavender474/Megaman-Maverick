package com.megaman.maverick.game.players

import com.megaman.maverick.game.MegaServices

interface IPlayerCharacter {

    val name: String

    val loadout: CharacterLoadout<*>

    fun create(services: MegaServices): MegaPlayer
}
