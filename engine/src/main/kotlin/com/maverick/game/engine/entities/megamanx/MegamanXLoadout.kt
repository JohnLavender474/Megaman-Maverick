package com.maverick.game.engine.entities.megamanx

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.players.CharacterLoadout

val MEGAMAN_X_LOADOUT: CharacterLoadout<MegamanX> = CharacterLoadout(
    looksInSelectOrder = OrderedMap(),
    rewards = ObjectMap(),
    pauseGridRows = Array()
)
