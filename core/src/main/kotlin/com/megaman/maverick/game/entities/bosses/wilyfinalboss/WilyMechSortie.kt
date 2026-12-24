package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The head's sortie in stage 3 of phase 3: with the jaw plate open, the head shakes on the dock as its tell
 * ([SHAKE_DUR]), leaves it to one side ([DETACH_DUR]), swings down through that half of the room to its middle and back,
 * low enough to hit from the floor ([SWEEP_DUR]), and flies back onto the neck ([REDOCK_DUR]). The side is the one with
 * no fist: the punch that opens the card has left it and sticks in the other wall, and the other fist is parked over
 * that wall ([WilyMechFistMotion.SORTIE_AWAY_X]). The swing turns under the dock, so the head never reaches either fist.
 * It comes back a little higher than it went out, and the ways out and back are curves that meet it at its speed and in
 * its direction, so the head never stops in the air. Places are the head's body center, in tiles from the room's bottom
 * left.
 */
object WilyMechSortie {

    const val SHAKE_DUR = 0.3f
    const val DETACH_DUR = 0.5f
    const val SWEEP_DUR = 3.5f
    const val REDOCK_DUR = 0.8f
    const val DURATION = SHAKE_DUR + DETACH_DUR + SWEEP_DUR + REDOCK_DUR

    /** The swing starts and ends this many tiles beside the room's center and over the room's bottom. */
    const val SWEEP_END_OFFSET_X = 5f
    private const val SWEEP_END_Y = 8f

    /**
     * How deep the swing goes, and how far the way out is under the way back, in tiles. Together they bring the head 3
     * tiles down, to 5 over the room's bottom: a lower one would burn a standing Mega Man.
     */
    private const val SWEEP_DEPTH = 2.84f
    private const val SWEEP_LOOP = 0.5f

    /** Tiles per second at which the head goes down into the swing at its start, and up out of it at its end. */
    private const val SWEEP_START_SPEED = (SWEEP_DEPTH + 2f * SWEEP_LOOP) * MathUtils.PI / SWEEP_DUR
    private const val SWEEP_END_SPEED = (SWEEP_DEPTH - 2f * SWEEP_LOOP) * MathUtils.PI / SWEEP_DUR

    private const val SHAKE_ART_PX = 2
    private const val SHAKE_INTERVAL = 0.05f

    /**
     * Puts in [out] the head's body center (game px) at [time] into the sortie, for the boss [room] and its [dock].
     * [fliesLeft]: the head flies in the left half of the room.
     */
    fun center(time: Float, room: GameRectangle, dock: Vector2, fliesLeft: Boolean, out: Vector2): Vector2 {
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
                fliesLeft = fliesLeft,
                out = out
            )
            val p = t / DETACH_DUR
            val ratio = Interpolation.smooth.apply(p)
            val pull = -SWEEP_START_SPEED * DETACH_DUR * ConstVals.PPM * p * p * (p - 1f)
            return out.set(dock.x + (out.x - dock.x) * ratio, dock.y + (out.y - dock.y) * ratio + pull)
        }
        if (t < DETACH_DUR + SWEEP_DUR) return sweepPoint(
            s = (t - DETACH_DUR) / SWEEP_DUR,
            room = room,
            fliesLeft = fliesLeft,
            out = out
        )
        sweepPoint(
            s = 1f,
            room = room,
            fliesLeft = fliesLeft,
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
     * True in the swing, when the head draws over the open jaw plate. No drawn pixel of the head, its barrels and its
     * flames touches the plate where the swing starts and ends, so the draw order changes there with no pop; a change
     * of the path or of that art keeps this so.
     */
    fun sweeps(time: Float) = time >= SHAKE_DUR + DETACH_DUR && time < SHAKE_DUR + DETACH_DUR + SWEEP_DUR

    /** The point [s] (0 to 1) along the swing, from its end beside the dock down to the room's middle and back. */
    private fun sweepPoint(s: Float, room: GameRectangle, fliesLeft: Boolean, out: Vector2): Vector2 {
        val ppm = ConstVals.PPM
        val side = if (fliesLeft) -1f else 1f
        val turn = 2f * MathUtils.PI * s
        val offsetX = SWEEP_END_OFFSET_X * (1f + MathUtils.cos(turn)) / 2f
        val drop = SWEEP_DEPTH * MathUtils.sin(MathUtils.PI * s) + SWEEP_LOOP * MathUtils.sin(turn)
        return out.set(
            room.getX() + room.getWidth() / 2f + side * offsetX * ppm,
            room.getY() + (SWEEP_END_Y - drop) * ppm
        )
    }
}
