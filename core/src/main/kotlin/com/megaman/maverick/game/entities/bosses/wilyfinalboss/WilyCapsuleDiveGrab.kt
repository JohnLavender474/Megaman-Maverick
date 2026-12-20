package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * Where the claws of the phase 2 dive grab the floor before they pull the hull down, in game px; the sizes here are
 * in tiles. Each claw grabs out on its own side of the hull, toward its wall, and never within [CLEARANCE] of Mega Man,
 * so a grab never lands on him.
 */
object WilyCapsuleDiveGrab {

    /** A claw grabs this far from the hull center, on its side, when Mega Man is clear of that spot. */
    const val OFFSET = 4f

    /** A grab stays at least this far out from the hull center, past the claw's anchor (1.5 tiles out). */
    const val MIN_OFFSET = 2f

    /** A grab stays this far from each side of the room, so the sole (1 tile to each side) misses the wall steps. */
    const val WALL_MARGIN = 2f

    /** A grab stays at least this far from Mega Man's center: the claw's sole (1 tile) and half his width, and room. */
    const val CLEARANCE = 2f

    /**
     * The x where the claw on the [leftClaw] side grabs, or `Float.NaN` when no spot on that side is clear of Mega Man
     * at [megamanX] (the claw then hangs and does not grab). The spot lies between [MIN_OFFSET] out from [hullX] and
     * [WALL_MARGIN] from the room's side; it is [OFFSET] out where that is clear of him,
     * else the nearest spot to it that is [CLEARANCE] from him.
     */
    fun grabX(leftClaw: Boolean, hullX: Float, megamanX: Float, room: GameRectangle): Float {
        val side = if (leftClaw) -1f else 1f
        val inner = hullX + side * MIN_OFFSET * ConstVals.PPM
        val wall = if (leftClaw) room.getX() + WALL_MARGIN * ConstVals.PPM
        else room.getMaxX() - WALL_MARGIN * ConstVals.PPM
        if (side * (wall - inner) < 0f) return Float.NaN
        val lowest = minOf(inner, wall)
        val highest = maxOf(inner, wall)
        val clearance = CLEARANCE * ConstVals.PPM
        val preferred = (hullX + side * OFFSET * ConstVals.PPM).coerceIn(lowest, highest)
        if (abs(preferred - megamanX) >= clearance) return preferred
        var best = Float.NaN
        for (candidate in 0 until 2) {
            val x = (if (candidate == 0) megamanX + clearance else megamanX - clearance).coerceIn(lowest, highest)
            if (abs(x - megamanX) < clearance - 0.001f) continue
            if (best.isNaN() || abs(x - preferred) < abs(best - preferred)) best = x
        }
        return best
    }
}
