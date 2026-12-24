package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The head's sortie in stage 3 of phase 3: with the jaw plate open, the head shakes on the dock as its tell
 * ([SHAKE_DUR]), leaves it to one side ([DETACH_DUR]), sweeps a U through the room low enough to hit from the floor
 * ([SWEEP_DUR]), and flies back onto the neck ([REDOCK_DUR]). The ways out and back are curves that meet the U at its
 * speed and in its direction, so the head never stops in the air. Places are the head's body center, in tiles from
 * the room's bottom left.
 */
object WilyMechSortie {

    const val SHAKE_DUR = 0.3f
    const val DETACH_DUR = 0.5f
    const val SWEEP_DUR = 3.5f
    const val REDOCK_DUR = 0.8f
    const val DURATION = SHAKE_DUR + DETACH_DUR + SWEEP_DUR + REDOCK_DUR

    /** The U: its ends [SWEEP_HALF_WIDTH] tiles left and right of the room's center, [SWEEP_RISE] over its bottom. */
    const val SWEEP_HALF_WIDTH = 5f
    const val SWEEP_BOTTOM_Y = 5f
    const val SWEEP_RISE = 3f

    /** Tiles per second at which the head goes down into the U at its start, and up out of it at its end. */
    private const val SWEEP_END_SPEED = SWEEP_RISE * MathUtils.PI / SWEEP_DUR

    private const val SHAKE_ART_PX = 2
    private const val SHAKE_INTERVAL = 0.05f

    /**
     * Puts in [out] the head's body center (game px) at [time] into the sortie, for the boss [room] and its [dock].
     * [startsLeft] is read only after the shake: the caller can choose it as the head leaves.
     */
    fun center(time: Float, room: GameRectangle, dock: Vector2, startsLeft: Boolean, out: Vector2): Vector2 {
        val sortieTime = time.coerceIn(0f, DURATION)
        if (sortieTime < SHAKE_DUR) {
            val sign = if ((sortieTime / SHAKE_INTERVAL).toInt() % 2 == 0) 1 else -1
            return out.set(dock.x + sign * SHAKE_ART_PX * ConstVals.GAME_PX_PER_NES_PX, dock.y)
        }
        val t = sortieTime - SHAKE_DUR
        if (t < DETACH_DUR) {
            sweepPoint(
                s = 0f,
                room = room,
                startsLeft = startsLeft,
                out = out
            )
            val p = t / DETACH_DUR
            val ratio = Interpolation.smooth.apply(p)
            val pull = -SWEEP_END_SPEED * DETACH_DUR * ConstVals.PPM * p * p * (p - 1f)
            return out.set(dock.x + (out.x - dock.x) * ratio, dock.y + (out.y - dock.y) * ratio + pull)
        }
        if (t < DETACH_DUR + SWEEP_DUR) return sweepPoint(
            s = (t - DETACH_DUR) / SWEEP_DUR,
            room = room,
            startsLeft = startsLeft,
            out = out
        )
        sweepPoint(
            s = 1f,
            room = room,
            startsLeft = startsLeft,
            out = out
        )
        val endX = out.x
        val endY = out.y
        val p = (t - DETACH_DUR - SWEEP_DUR) / REDOCK_DUR
        val ratio = Interpolation.smooth.apply(p)
        val pull = SWEEP_END_SPEED * REDOCK_DUR * ConstVals.PPM * p * (p - 1f) * (p - 1f)
        return out.set(endX + (dock.x - endX) * ratio, endY + (dock.y - endY) * ratio + pull)
    }

    /** True while the head flies away from the dock or back to it at [time]: its thrusters burn higher then. */
    fun boosts(time: Float) = time >= SHAKE_DUR &&
        (time < SHAKE_DUR + DETACH_DUR || time >= SHAKE_DUR + DETACH_DUR + SWEEP_DUR)

    /**
     * True in the U, when the head draws over the open jaw plate. No drawn pixel of the head, its barrels and its flames
     * touches the plate at the U's two ends, so the draw order changes there with no pop; a change of the path or of
     * that art keeps this so.
     */
    fun sweeps(time: Float) = time >= SHAKE_DUR + DETACH_DUR && time < SHAKE_DUR + DETACH_DUR + SWEEP_DUR

    /** The point [s] (0 to 1) along the U, from its start end down through its bottom to its other end. */
    private fun sweepPoint(s: Float, room: GameRectangle, startsLeft: Boolean, out: Vector2): Vector2 {
        val ppm = ConstVals.PPM
        val startSide = if (startsLeft) -1f else 1f
        val x = room.getX() + room.getWidth() / 2f +
            startSide * SWEEP_HALF_WIDTH * ppm * MathUtils.cos(MathUtils.PI * s)
        val y = room.getY() + (SWEEP_BOTTOM_Y + SWEEP_RISE * (1f - MathUtils.sin(MathUtils.PI * s))) * ppm
        return out.set(x, y)
    }
}
