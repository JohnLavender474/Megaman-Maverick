package com.megaman.maverick.game.entities.contracts

import com.maverick.game.engine.common.shapes.GameRectangle

interface IFlattenable {

    fun flattenUnder(flattener: GameRectangle): Float
}
