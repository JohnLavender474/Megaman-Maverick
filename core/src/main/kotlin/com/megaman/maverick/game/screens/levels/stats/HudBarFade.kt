package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.extensions.stepped
import kotlin.math.max
import kotlin.math.min

class HudBarFade {

    companion object {
        const val FADED_ALPHA = 0.1f
        const val FADE_STEPS = 3
        const val FADE_OUT_TIME = 0.15f
        const val MIN_HOLD_TIME = 0.25f
        const val MAX_HOLD_TIME = 0.75f
        const val FADE_IN_TIME = 0.4f
    }

    val alpha: Float
        get() = 1f - (1f - FADED_ALPHA) * fadeRatio.stepped(FADE_STEPS)

    private var fadeRatio = 0f
    private var timeUncovered = 0f

    // Counts until the bar is fully back, so a new cover during the hold or the fade in adds to it.
    private var timeCovered = 0f

    /**
     * After the last cover, the bar holds faded for as long as it was covered, clamped to MIN_HOLD_TIME and
     * MAX_HOLD_TIME, then fades in.
     *
     * @param playerNear keeps a bar that has started to fade faded, so a player near it sees no flicker.
     */
    fun update(delta: Float, covered: Boolean, playerNear: Boolean) {
        if (covered || (playerNear && fadeRatio > 0f)) {
            timeCovered += delta
            timeUncovered = 0f
            fadeRatio = min(1f, fadeRatio + delta / FADE_OUT_TIME)
            return
        }

        timeUncovered += delta
        if (timeUncovered < MathUtils.clamp(timeCovered, MIN_HOLD_TIME, MAX_HOLD_TIME)) return
        fadeRatio = max(0f, fadeRatio - delta / FADE_IN_TIME)
        if (fadeRatio == 0f) timeCovered = 0f
    }
}
