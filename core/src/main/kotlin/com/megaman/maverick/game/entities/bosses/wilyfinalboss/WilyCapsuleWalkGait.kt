package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * Where the feet of the phase 2 claw walk go, in game px; the sizes here are in tiles. The two claws plant on the
 * grounds of the room (the floor, its bumps); the hull hangs level over the lowest floor, between the feet. Each step
 * comes down on Mega Man when the gap rules let it reach him. The left foot stays left of the right one.
 */
object WilyCapsuleWalkGait {

    const val MIN_FOOT_GAP = 4f
    const val MAX_FOOT_GAP = 8f
    const val START_FOOT_GAP = 6f

    /** A foot stays this far from each side of the room, so the wall steps (1 tile wide) are out of its reach. */
    const val FOOT_WALL_MARGIN = 3f

    /** Half the width of the claw's sole, which the plant art draws on its bottom row. */
    const val SOLE_HALF_WIDTH = 1f

    /** The claw's center above its floor when planted: the plant art puts the soles on its bottom row. */
    const val PLANT_HEIGHT = 1f

    /** The claw's center above its floor while it hangs over Mega Man before a stamp: 1 tile over his head. */
    const val HANG_HEIGHT = 3.5f

    /** The hull center above the lowest floor; the hull bottom (2 tiles below it) is 1 tile over Mega Man's head. */
    const val HULL_HEIGHT = 4.5f

    /** The start feet come down at least this far from Mega Man's center. */
    const val START_FOOT_CLEARANCE = 1.5f

    /** The top of the lowest ground: the floor that the hull walks over. */
    fun baseFloorY(grounds: Array<GameRectangle>): Float {
        var lowest = Float.MAX_VALUE
        for (i in 0 until grounds.size) lowest = minOf(lowest, grounds[i].getMaxY())
        return lowest
    }

    /** The top of the highest ground under a sole centered on [x], [halfWidth] (tiles) to each side. */
    fun floorTopAt(x: Float, grounds: Array<GameRectangle>, halfWidth: Float = SOLE_HALF_WIDTH): Float {
        val soleLeft = x - halfWidth * ConstVals.PPM
        val soleRight = x + halfWidth * ConstVals.PPM
        var top = -Float.MAX_VALUE
        for (i in 0 until grounds.size) {
            val ground = grounds[i]
            if (ground.getX() < soleRight && ground.getMaxX() > soleLeft) top = maxOf(top, ground.getMaxY())
        }
        if (top == -Float.MAX_VALUE) throw IllegalStateException("WilyCapsuleWalkGait: no ground under x=$x")
        return top
    }

    /** Mega Man's x, kept within the gap rules from the planted foot at [otherFootX] and off the room's sides. */
    fun stepTargetX(otherFootX: Float, stepsLeftFoot: Boolean, megamanX: Float, room: GameRectangle): Float {
        val nearest = MIN_FOOT_GAP * ConstVals.PPM
        val farthest = MAX_FOOT_GAP * ConstVals.PPM
        val x = if (stepsLeftFoot) megamanX.coerceIn(otherFootX - farthest, otherFootX - nearest)
        else megamanX.coerceIn(otherFootX + nearest, otherFootX + farthest)
        val margin = FOOT_WALL_MARGIN * ConstVals.PPM
        return x.coerceIn(room.getX() + margin, room.getMaxX() - margin)
    }

    /**
     * The hull x at the start of a walk, so that both start feet ([START_FOOT_GAP] apart) come down at least
     * [START_FOOT_CLEARANCE] from Mega Man: the current x where it can, else the nearest fit.
     */
    fun startHullX(megamanX: Float, currentX: Float, room: GameRectangle): Float {
        val half = START_FOOT_GAP / 2f * ConstVals.PPM
        val lowest = room.getX() + FOOT_WALL_MARGIN * ConstVals.PPM + half
        val highest = room.getMaxX() - FOOT_WALL_MARGIN * ConstVals.PPM - half
        val away = (START_FOOT_CLEARANCE + START_FOOT_GAP / 2f) * ConstVals.PPM

        var best = Float.NaN
        for (candidate in 0 until 4) {
            val hullX = when (candidate) {
                0 -> currentX
                1 -> megamanX
                2 -> megamanX + away
                else -> megamanX - away
            }.coerceIn(lowest, highest)
            val nearestFoot = minOf(abs(hullX - half - megamanX), abs(hullX + half - megamanX))
            if (nearestFoot < START_FOOT_CLEARANCE * ConstVals.PPM - 0.001f) continue
            if (best.isNaN() || abs(hullX - currentX) < abs(best - currentX)) best = hullX
        }
        if (best.isNaN()) throw IllegalStateException("WilyCapsuleWalkGait: no start for Mega Man at x=$megamanX")
        return best
    }
}
