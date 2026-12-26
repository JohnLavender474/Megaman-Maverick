package com.megaman.maverick.game.screens.levels.tiled.layers

import com.megaman.maverick.game.ConstKeys

class InvalidBlackHoleOutletException(objectId: Any?, problem: String) : RuntimeException(
    "Black hole outlet (id=$objectId, layer '${ConstKeys.BLACK_HOLE_OUTLETS}'): $problem. In Tiled, set its " +
        "'${ConstKeys.CHECKPOINT}' property (type 'object') to a spawn of the '${ConstKeys.PLAYER}' layer in the same room."
)
