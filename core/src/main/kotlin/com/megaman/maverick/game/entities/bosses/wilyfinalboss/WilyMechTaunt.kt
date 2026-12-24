package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals

/**
 * The taunt of phase 3 ([WilyMechCard.TAUNT]): with the jaw plate open, the head comes straight down off its dock
 * ([DOWN_DUR]), hovers where a jump from the floor can shoot it and laughs at Mega Man ([HOVER_DUR]), and goes back up
 * ([UP_DUR]). It attacks with nothing, and the times are the same in both modes: it is a punish window.
 */
object WilyMechTaunt {

    const val DOWN_DUR = 0.7f

    /** Two whole bobs, so that the hover ends where it starts. Three hits fit, with 1.25 s between two of them. */
    const val HOVER_DUR = 3.2f
    const val UP_DUR = 0.7f
    const val DURATION = DOWN_DUR + HOVER_DUR + UP_DUR

    /**
     * How far the head hovers under its dock, in art px. The part of the enclosure that no whole side barrel covers is
     * then at art y 143 to 158, in the upper half of the shots of a floor jump (141 to 197). Mega Man (24 tall, on the
     * floor at art y 208) walks under the hull (165), and slides under the bottom barrel of hard mode (189).
     */
    const val DROP = 64f

    private const val BOB = 2f
    private const val BOB_DUR = HOVER_DUR / 2f

    /** Puts in [out] the head's body center (game px) at [time] into the taunt, for its [dock]. */
    fun center(time: Float, dock: Vector2, out: Vector2): Vector2 {
        val hoverTime = time - DOWN_DUR
        val drop = when {
            hoverTime < 0f -> DROP * Interpolation.smooth.apply(time / DOWN_DUR)
            hoverTime < HOVER_DUR -> DROP + BOB * MathUtils.sin(MathUtils.PI2 * hoverTime / BOB_DUR)
            else -> DROP * (1f - Interpolation.smooth.apply(((hoverTime - HOVER_DUR) / UP_DUR).coerceAtMost(1f)))
        }
        return out.set(dock.x, dock.y - drop * ConstVals.GAME_PX_PER_NES_PX)
    }

    /** True on the way back up: the thrusters burn higher then. */
    fun boosts(time: Float) = time >= DOWN_DUR + HOVER_DUR
}
