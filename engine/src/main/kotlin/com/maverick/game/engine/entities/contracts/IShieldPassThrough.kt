package com.maverick.game.engine.entities.contracts

interface IShieldPassThrough {

    fun letsShotThroughShield(shot: IProjectileEntity): Boolean
}
