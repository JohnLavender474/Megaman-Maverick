package com.megaman.maverick.game.entities.contracts

import com.maverick.game.engine.common.shapes.GameRectangle

interface IFlattenable {

    /**
     * Call it each update while [drum] presses on this entity. Gives the rest height of the drum over the floor in
     * world units, 0 when this entity does not flatten.
     */
    fun flattenUnder(drum: GameRectangle): Float
}
