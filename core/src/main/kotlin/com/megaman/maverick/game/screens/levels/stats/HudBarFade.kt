package com.megaman.maverick.game.screens.levels.stats

import kotlin.math.max
import kotlin.math.min

class HudBarFade {

    companion object {
        const val FADED_ALPHA = 0.35f
        const val FADE_TIME = 0.15f
    }

    var alpha = 1f
        private set

    fun update(delta: Float, covered: Boolean) {
        val step = (1f - FADED_ALPHA) * delta / FADE_TIME
        alpha = if (covered) max(FADED_ALPHA, alpha - step) else min(1f, alpha + step)
    }
}
