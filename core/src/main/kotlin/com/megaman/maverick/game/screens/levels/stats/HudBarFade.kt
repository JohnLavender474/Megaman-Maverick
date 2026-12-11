package com.megaman.maverick.game.screens.levels.stats

import kotlin.math.max
import kotlin.math.min

class HudBarFade {

    companion object {
        const val FADED_ALPHA = 0.1f
        const val FADE_OUT_TIME = 0.15f
        const val HOLD_TIME = 0.75f
        const val FADE_IN_TIME = 0.4f
    }

    var alpha = 1f
        private set

    private var timeUncovered = HOLD_TIME

    fun update(delta: Float, covered: Boolean) {
        if (covered) {
            timeUncovered = 0f
            alpha = max(FADED_ALPHA, alpha - (1f - FADED_ALPHA) * delta / FADE_OUT_TIME)
            return
        }

        timeUncovered += delta
        if (timeUncovered < HOLD_TIME) return
        alpha = min(1f, alpha + (1f - FADED_ALPHA) * delta / FADE_IN_TIME)
    }
}
