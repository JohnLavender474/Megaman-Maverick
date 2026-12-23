package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.Array

/** @param frameTime the time of each frame in seconds; 0 for a kind with one still frame. */
class BlownDustKind(
    val width: Float,
    val height: Float,
    val minSpeed: Float,
    val maxSpeed: Float,
    val share: Float,
    val frameTime: Float
)

class BlownDustDef(
    val minInterval: Float,
    val maxInterval: Float,
    val minRiseSpeed: Float,
    val maxRiseSpeed: Float,
    val kinds: Array<BlownDustKind>
) {
    val shareTotal: Float = run {
        var total = 0f
        for (i in 0 until kinds.size) total += kinds[i].share
        total
    }
}
