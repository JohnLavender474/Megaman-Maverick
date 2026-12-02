package com.megaman.maverick.game.entities.protoman

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.players.CharacterLoadout

val PROTOMAN_LOADOUT: CharacterLoadout<Protoman> = CharacterLoadout(
    looksInSelectOrder = OrderedMap(),
    rewards = ObjectMap(),
    pauseGridRows = Array()
)
