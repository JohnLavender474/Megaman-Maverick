package com.megaman.maverick.game.screens.levels.stats

import com.maverick.game.engine.common.extensions.stepped
import kotlin.math.max
import kotlin.math.min

class HudBarFade {

    companion object {
        const val FADED_ALPHA = 0.1f
        const val FADE_STEPS = 3
        const val FADE_OUT_TIME = 0.15f
        const val HOLD_TIME = 0.75f
        const val FADE_IN_TIME = 0.4f
    }

    val alpha: Float
        get() = 1f - (1f - FADED_ALPHA) * fadeRatio.stepped(FADE_STEPS)

    private var fadeRatio = 0f
    private var timeUncovered = HOLD_TIME

    /** @param playerNear keeps a bar that has started to fade faded, so a player near it sees no flicker. */
    fun update(delta: Float, covered: Boolean, playerNear: Boolean) {
        if (covered || (playerNear && fadeRatio > 0f)) {
            timeUncovered = 0f
            fadeRatio = min(1f, fadeRatio + delta / FADE_OUT_TIME)
            return
        }

        timeUncovered += delta
        if (timeUncovered < HOLD_TIME) return
        fadeRatio = max(0f, fadeRatio - delta / FADE_IN_TIME)
    }
}
