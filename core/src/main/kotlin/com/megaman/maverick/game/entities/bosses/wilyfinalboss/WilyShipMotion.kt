package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.megaman.maverick.game.ConstVals
import kotlin.math.roundToInt

/**
 * The whole-hull motion of the Wily ship (phase 1): one vertical draw offset in game px, always a whole number of NES
 * px, made of a hover bob. The ship sprite, its overlays and its spawn points (pellet mouth, missile holes, bomb
 * hatch, lazor beams) add [offsetY]; the body and its fixtures do not move.
 *
 * Art rule (item 077j): every ship frame keeps the hull registered (top row 75, cols 5-251 in the 256 px frames) and
 * animates only local parts (jaw, hatch, flames). Whole-hull motion comes from this class, never from the frames: a
 * new animation key restarts its animation, and per-frame attachment points would drift from the spawn points.
 */
class WilyShipMotion {

    companion object {
        const val BOB_AMPLITUDE_NES_PX = 2f
        const val BOB_PERIOD = 1.4f
        const val BOB_EASE_DUR = 0.25f
    }

    var offsetY = 0f
        private set

    private var bobClock = 0f
    private var bobWeight = 0f

    /** The bob clock runs on while [bobOn] is false, so the bob comes back in step; only its weight eases. */
    fun update(delta: Float, bobOn: Boolean) {
        bobClock = (bobClock + delta) % BOB_PERIOD
        val weightStep = delta / BOB_EASE_DUR
        bobWeight = if (bobOn) minOf(1f, bobWeight + weightStep) else maxOf(0f, bobWeight - weightStep)
        offsetY = bobOffsetNesPx() * ConstVals.GAME_PX_PER_NES_PX
    }

    fun reset() {
        offsetY = 0f
        bobClock = 0f
        bobWeight = 0f
    }

    private fun bobOffsetNesPx(): Int {
        val eased = Interpolation.smooth.apply(bobWeight)
        return (BOB_AMPLITUDE_NES_PX * eased * MathUtils.sin(MathUtils.PI2 * bobClock / BOB_PERIOD)).roundToInt()
    }
}
