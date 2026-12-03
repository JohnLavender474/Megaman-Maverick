package com.maverick.game.engine.entities.contracts

import com.maverick.game.engine.entities.IGameEntity

interface ILaserEntity : IGameEntity {

    fun isLaserIgnoring(entity: IGameEntity): Boolean
}
