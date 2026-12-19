package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The head's sortie in stage 3 of phase 3: with the jaw plate open, the head leaves the dock ([DETACH_DUR]), sweeps a
 * U through the room low enough to hit from the floor ([SWEEP_DUR]), and flies back onto the neck ([REDOCK_DUR]). The
 * veins stretch after it as tethers. Places are the head's body center, in tiles from the room's bottom left.
 */
object WilyMechSortie {

    const val DETACH_DUR = 0.5f
    const val SWEEP_DUR = 3.5f
    const val REDOCK_DUR = 0.8f
    const val DURATION = DETACH_DUR + SWEEP_DUR + REDOCK_DUR

    /** The U: its ends [SWEEP_HALF_WIDTH] tiles left and right of the room's center, [SWEEP_RISE] over its bottom. */
    const val SWEEP_HALF_WIDTH = 5f
    const val SWEEP_BOTTOM_Y = 5f
    const val SWEEP_RISE = 3f

    /** Puts in [out] the head's body center (game px) at [time] into the sortie, for the boss [room] and its [dock]. */
    fun center(time: Float, room: GameRectangle, dock: Vector2, out: Vector2): Vector2 {
        val t = time.coerceIn(0f, DURATION)
        if (t < DETACH_DUR) {
            sweepPoint(s = 0f, room = room, out = out)
            return lerp(from = dock, toX = out.x, toY = out.y, ratio = eased(t / DETACH_DUR), out = out)
        }
        if (t < DETACH_DUR + SWEEP_DUR) return sweepPoint(s = (t - DETACH_DUR) / SWEEP_DUR, room = room, out = out)
        sweepPoint(s = 1f, room = room, out = out)
        val endX = out.x
        val endY = out.y
        val ratio = eased((t - DETACH_DUR - SWEEP_DUR) / REDOCK_DUR)
        return out.set(endX + (dock.x - endX) * ratio, endY + (dock.y - endY) * ratio)
    }

    /** The point [s] (0 to 1) along the U, from its left end down through its bottom to its right end. */
    private fun sweepPoint(s: Float, room: GameRectangle, out: Vector2): Vector2 {
        val ppm = ConstVals.PPM
        val x = room.getX() + room.getWidth() / 2f - SWEEP_HALF_WIDTH * ppm * MathUtils.cos(MathUtils.PI * s)
        val y = room.getY() + (SWEEP_BOTTOM_Y + SWEEP_RISE * (1f - MathUtils.sin(MathUtils.PI * s))) * ppm
        return out.set(x, y)
    }

    private fun lerp(from: Vector2, toX: Float, toY: Float, ratio: Float, out: Vector2) =
        out.set(from.x + (toX - from.x) * ratio, from.y + (toY - from.y) * ratio)

    private fun eased(p: Float) = p * p * (3f - 2f * p)
}
