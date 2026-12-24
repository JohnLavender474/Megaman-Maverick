package com.megaman.maverick.game.grains

/**
 * The shape and the shades of the piles that a [GrainPileBuilder] builds. Widths are shares of the pile width,
 * rises shares of the pile height, other sizes in cells.
 */
class GrainPileDef(
    val maxMounds: Int,
    val minMoundHalfWidth: Float,
    val maxMoundHalfWidth: Float,
    val minMoundRise: Float,
    val maxLean: Float,
    val roughness: Float,
    val noiseColumns: Int,
    val bandRows: Int,
    val bandWobble: Int,
    val baseRows: Int
)
