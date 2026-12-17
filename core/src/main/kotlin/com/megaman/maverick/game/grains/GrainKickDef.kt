package com.megaman.maverick.game.grains

/** How a toucher kicks the grains of a [GrainField]. Speeds in cells per second, chances per grain and kick. */
class GrainKickDef(
    val minSpeed: Float,
    val landingSpeed: Float,
    val carry: Float,
    val spread: Float,
    val minLift: Float,
    val maxLift: Float,
    val liftPerSpeed: Float,
    val landingMinSpeedX: Float,
    val landingMaxSpeedX: Float,
    val landingLiftBoost: Float,
    val vibrationChance: Float,
    val vibrationSpeed: Float
)
