package com.maverick.game.engine.players

import com.maverick.game.engine.entities.IGameEntity

/**
 * Can be a player. The PlayerComponent of a registered slot makes it a player now: test that with isPlayer, never with
 * `is IPlayer`.
 */
interface IPlayer : IGameEntity {

    val slot: PlayerSlot
        get() = playerSlot ?: throw PlayerNotRegisteredException(this)
}
