package com.megaman.maverick.game.grains

/**
 * How the grains of a [GrainField] fly and settle. Gravity in cells per second squared; see [GrainParticles.update]
 * for the wind pull and the wall bounce. The grid settles once per [settleStep] seconds, at most [maxSettleTicks]
 * times per update.
 */
class GrainFlightDef(
    val gravity: Float,
    val windPull: Float,
    val wallBounce: Float,
    val settleStep: Float,
    val maxSettleTicks: Int
)
