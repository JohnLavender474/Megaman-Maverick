package com.megaman.maverick.game.audio

import com.megaman.maverick.game.ConstVals

class ProximityGain(private val nearTiles: Float, private val farTiles: Float) {

    init {
        require(farTiles > nearTiles) { "ProximityGain: farTiles ($farTiles) must be greater than nearTiles ($nearTiles)" }
    }

    fun gainAt(distance: Float): Float {
        val ratio = (distance / ConstVals.PPM - nearTiles) / (farTiles - nearTiles)
        return 1f - ratio.coerceIn(0f, 1f)
    }
}
