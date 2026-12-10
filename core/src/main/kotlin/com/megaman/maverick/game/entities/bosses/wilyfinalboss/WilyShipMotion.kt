package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.time.Timer
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * The whole-hull motion of the Wily ship (phase 1): one vertical draw offset in game px, always a whole number of NES
 * px, made of a hover bob and a short recoil kick. The ship sprite, its overlays and its spawn points (pellet mouth,
 * missile holes, bomb hatch, lazor beams) add [offsetY]; the body and its fixtures do not move.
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
        const val RECOIL_DUR = 0.12f
    }

    var offsetY = 0f
        private set

    private var bobClock = 0f
    private var bobWeight = 0f
    private var recoilKickNesPx = 0
    private val recoilTimer = Timer(RECOIL_DUR).setToEnd()

    /** The bob clock runs on while [bobOn] is false, so the bob comes back in step; only its weight eases. */
    fun update(delta: Float, bobOn: Boolean) {
        bobClock = (bobClock + delta) % BOB_PERIOD
        val weightStep = delta / BOB_EASE_DUR
        bobWeight = if (bobOn) minOf(1f, bobWeight + weightStep) else maxOf(0f, bobWeight - weightStep)
        recoilTimer.update(delta)
        offsetY = (bobOffsetNesPx() + recoilOffsetNesPx()) * ConstVals.GAME_PX_PER_NES_PX
    }

    /**
     * Starts a recoil of [nesPx] NES px (positive is up), which steps back to 0 in whole px over [RECOIL_DUR]. It
     * shows from the next [update], so a spawn point read in the same frame still matches the drawn ship.
     */
    fun kick(nesPx: Int) {
        recoilKickNesPx = nesPx
        recoilTimer.reset()
    }

    fun reset() {
        offsetY = 0f
        bobClock = 0f
        bobWeight = 0f
        recoilKickNesPx = 0
        recoilTimer.setToEnd()
    }

    private fun bobOffsetNesPx(): Int {
        val eased = bobWeight * bobWeight * (3f - 2f * bobWeight)
        return (BOB_AMPLITUDE_NES_PX * eased * MathUtils.sin(MathUtils.PI2 * bobClock / BOB_PERIOD)).roundToInt()
    }

    private fun recoilOffsetNesPx(): Int {
        if (recoilTimer.isFinished()) return 0
        val remaining = ceil(abs(recoilKickNesPx) * (1f - recoilTimer.getRatio())).toInt()
        return remaining * recoilKickNesPx.sign
    }
}
