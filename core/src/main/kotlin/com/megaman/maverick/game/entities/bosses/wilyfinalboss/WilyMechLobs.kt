package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Where the lobbed burst orbs of the phase 3 mouth land, in art px from the room's left, and the arc that takes them
 * there. The orbs are `WilyMechBurstOrb`.
 */
object WilyMechLobs {

    /** The centers of the landed orbs stay between these: clear of the walls at 4 and 252. */
    const val MIN_X = 20f
    const val MAX_X = 236f

    /** The two orbs of a pair land at least this far apart. */
    private const val PAIR_MIN_DISTANCE = 96f

    private const val WALK_MIN_X = 30f
    private const val WALK_MAX_X = 226f

    /** How far from the big orb its two orbs land. */
    private const val SPLIT_DISTANCE = 64f

    private const val MIDDLE_X = (MIN_X + MAX_X) / 2f

    /** The first orb of a pair lands on Mega Man, the second one on the other side of the room. */
    fun pairX(playerX: Float, second: Boolean): Float {
        val aimed = playerX.coerceIn(MIN_X, MAX_X)
        if (!second) return aimed
        val mirrored = 2f * MIDDLE_X - aimed
        return when {
            abs(mirrored - aimed) >= PAIR_MIN_DISTANCE -> mirrored
            aimed <= MIDDLE_X -> aimed + PAIR_MIN_DISTANCE
            else -> aimed - PAIR_MIN_DISTANCE
        }
    }

    /** The orbs of a walk land one step apart, from wall to wall. */
    fun walkX(orb: Int, orbs: Int, fromLeft: Boolean): Float {
        val step = (WALK_MAX_X - WALK_MIN_X) / (orbs - 1)
        return if (fromLeft) WALK_MIN_X + orb * step else WALK_MAX_X - orb * step
    }

    /** The two orbs of a big orb at [x] land on both sides of it; near a wall, both on the open side. */
    fun splitX(x: Float, second: Boolean): Float {
        val left = x - SPLIT_DISTANCE
        val right = x + SPLIT_DISTANCE
        return when {
            left < MIN_X -> if (second) right + SPLIT_DISTANCE else right
            right > MAX_X -> if (second) left - SPLIT_DISTANCE else left
            else -> if (second) right else left
        }
    }

    /**
     * Puts into [velocity] the launch that rises [rise] and comes down [dx] to the side and [dy] up after [duration]
     * seconds; returns the downward acceleration of that arc.
     */
    fun arc(dx: Float, dy: Float, rise: Float, duration: Float, velocity: Vector2): Float {
        val root = (sqrt(2f * rise) + sqrt(2f * (rise - dy))) / duration
        val gravity = root * root
        velocity.set(dx / duration, sqrt(2f * gravity * rise))
        return gravity
    }
}
