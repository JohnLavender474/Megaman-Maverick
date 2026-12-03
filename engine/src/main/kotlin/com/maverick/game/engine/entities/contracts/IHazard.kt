package com.maverick.game.engine.entities.contracts

interface IHazard : IBossListener {

    fun getDamageToMegaman(): Int = 3
}
