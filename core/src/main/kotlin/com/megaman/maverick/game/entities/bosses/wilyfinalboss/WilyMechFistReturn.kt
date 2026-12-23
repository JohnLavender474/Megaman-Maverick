package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * The way of a phase 3 fist back to its rest place, in art px ([WilyMechFistMotion]): a straight line, or after a dive
 * first a climb to the rest height at 45 degrees and then level, with a rounded corner. A straight line from there would
 * sweep the floor on the side that Mega Man may have fled to.
 */
class WilyMechFistReturn {

    companion object {
        /** Art px per second at its fastest: a return across the room takes as long as at a steady 10 tiles per second. */
        private const val SPEED = 13.5f * ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX

        /** The corner is rounded from this many art px before it to as many after it. */
        private const val CORNER_LEG = 24f
        private const val SQRT_2 = 1.4142135f
    }

    private val from = Vector2()
    private val corner = Vector2()
    private val to = Vector2()
    private var climbLength = 0f
    private var levelLength = 0f

    fun start(from: Vector2, toX: Float, toY: Float, climbs: Boolean) {
        this.from.set(from)
        to.set(toX, toY)
        val rise = from.y - toY
        val climbsFirst = climbs && rise > 0f && abs(toX - from.x) > rise
        if (climbsFirst) corner.set(from.x + if (toX < from.x) -rise else rise, toY) else corner.set(from)
        climbLength = if (climbsFirst) rise * SQRT_2 else 0f
        levelLength = corner.dst(to)
    }

    /** Puts the fist's place after [time] seconds in [out]; true when it is at the rest place. */
    fun placeAt(time: Float, out: Vector2): Boolean {
        val length = climbLength + levelLength
        if (length <= 0f || time >= WilyMechFistCurves.returnDuration(length = length, speed = SPEED)) {
            out.set(to)
            return true
        }
        val distance = WilyMechFistCurves.returnDistance(
            time = time,
            length = length,
            speed = SPEED
        )
        val leg = minOf(CORNER_LEG, climbLength, levelLength)
        val pastCorner = distance - climbLength
        when {
            leg > 0f && abs(pastCorner) < leg -> placeInCorner(
                ratio = (pastCorner + leg) / (2f * leg),
                leg = leg,
                out = out
            )

            pastCorner < 0f -> out.set(from).lerp(corner, distance / climbLength)
            else -> out.set(corner).lerp(to, pastCorner / levelLength)
        }
        return false
    }

    /** A quadratic curve with its bend point on the corner: it meets both lines in their directions and speeds. */
    private fun placeInCorner(ratio: Float, leg: Float, out: Vector2) {
        val startShare = (1f - ratio) * (1f - ratio) * leg / climbLength
        val endShare = ratio * ratio * leg / levelLength
        out.set(
            corner.x + (from.x - corner.x) * startShare + (to.x - corner.x) * endShare,
            corner.y + (from.y - corner.y) * startShare + (to.y - corner.y) * endShare
        )
    }
}
