package com.megaman.maverick.game.entities.contracts

interface IShieldPassThrough {

    fun letsShotThroughShield(shot: IProjectileEntity): Boolean
}
