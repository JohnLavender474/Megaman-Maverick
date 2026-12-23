package com.megaman.maverick.game.audio

import kotlin.math.roundToInt

private const val MAX_VOLUME_TENTHS = 10

fun volumeTenths(volume: Float) = (volume * MAX_VOLUME_TENTHS).roundToInt()

fun volumeStepDown(volume: Float): Float {
    val tenths = volumeTenths(volume)
    return (if (tenths <= 0) MAX_VOLUME_TENTHS else tenths - 1) / MAX_VOLUME_TENTHS.toFloat()
}

fun volumeStepUp(volume: Float): Float {
    val tenths = volumeTenths(volume)
    return (if (tenths >= MAX_VOLUME_TENTHS) 0 else tenths + 1) / MAX_VOLUME_TENTHS.toFloat()
}
