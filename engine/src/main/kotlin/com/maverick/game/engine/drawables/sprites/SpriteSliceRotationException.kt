package com.maverick.game.engine.drawables.sprites

class SpriteSliceRotationException(rotation: Float) : IllegalStateException(
    "A SlicedGameSprite with slice offsets can only draw at a rotation that is a multiple of 90 degrees, not " +
        "$rotation. Clear the slice offsets or turn the sprite in 90-degree steps."
)
