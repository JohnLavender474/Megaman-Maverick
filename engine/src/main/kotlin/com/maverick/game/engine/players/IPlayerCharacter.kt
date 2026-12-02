package com.maverick.game.engine.players

import com.maverick.game.engine.MegaServices

interface IPlayerCharacter {

    val name: String

    val loadout: CharacterLoadout<*>

    fun create(services: MegaServices): MegaPlayer
}
