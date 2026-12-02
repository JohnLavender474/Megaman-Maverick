package com.megaman.maverick.game.players

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.megaman.maverick.game.MegaServices

class TestPlayerCharacter(override val name: String) : IPlayerCharacter {

    companion object {
        val DEFAULT = TestPlayerCharacter("TEST")
    }

    override val loadout: CharacterLoadout<*> = CharacterLoadout<MegaPlayer>(OrderedMap(), ObjectMap(), Array())

    override fun create(services: MegaServices): MegaPlayer =
        throw UnsupportedOperationException("a test character builds no player; build the test player directly")

    override fun toString() = name
}
