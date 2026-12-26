package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * Where a fist comes home from: a place near its home ([STRAIGHT]), the far wall, or the ground.
 * [FROM_WALL_UNDER_CEILING] is the way from the wall over another fist that comes home at the same time.
 */
enum class WilyMechFistReturnRoute { STRAIGHT, FROM_WALL, FROM_WALL_UNDER_CEILING, FROM_GROUND }

/**
 * The way of a phase 3 fist back to its rest place, in art px ([WilyMechFistMotion]). A solid fist pushes
 * and squeezes, so from a wall or the ground it goes over the players on the floor: it climbs, crosses at
 * [WilyMechFistMotion.CROSSING_CENTER_Y] and comes down at 45 degrees to its rest place, with rounded corners. From the
 * ground it climbs straight up; from a wall at 45 degrees, so that its knuckles do not drag through the wall. From a
 * landing near its rest place it climbs only as high as the way down needs. Under the ceiling it crosses at the height of
 * a moved-away fist, and comes down along its own wall as that one does. The home of a fist can also be its moved-away
 * place, for a card that starts from there: then it climbs to it on its own side of the room.
 */
class WilyMechFistReturn {

    companion object {
        /** Art px per second at its fastest: a return across the room takes about 1.6 s. */
        private const val SPEED = 13f * ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX

        /** From the moved-away place to the rest place: down, and to the wall. */
        private const val REST_DROP = WilyMechFistMotion.REST_Y - WilyMechFistMotion.MOVE_AWAY_Y
        private const val REST_SHIFT = WilyMechFistMotion.MOVE_AWAY_X - WilyMechFistMotion.REST_X

        /** A corner is rounded from this many art px before it to as many after it. */
        private const val CORNER_LEG = 24f
    }

    /** The start, the two corners and the rest place; on a straight way both corners are at the start. */
    private val points = Array(4) { Vector2() }
    private val lengths = FloatArray(points.size - 1)

    fun start(from: Vector2, toX: Float, toY: Float, route: WilyMechFistReturnRoute) {
        points[0].set(from)
        points[3].set(toX, toY)
        if (route == WilyMechFistReturnRoute.STRAIGHT) {
            points[1].set(from)
            points[2].set(from)
        } else if (route == WilyMechFistReturnRoute.FROM_WALL_UNDER_CEILING) {
            val towardHome = if (toX < from.x) -1f else 1f
            val crossingY = WilyMechFistMotion.MOVE_AWAY_Y
            points[1].set(from.x + towardHome * (from.y - crossingY), crossingY)
            points[2].set(
                toX - towardHome * maxOf(0f, toY - crossingY) / REST_DROP * REST_SHIFT,
                crossingY
            )
        } else if (toY < WilyMechFistMotion.CROSSING_CENTER_Y) {
            val towardHome = if (toX < from.x) -1f else 1f
            val crossingY = WilyMechFistMotion.CROSSING_CENTER_Y
            val climbX = if (route == WilyMechFistReturnRoute.FROM_WALL) towardHome * (from.y - crossingY) else 0f
            val rise = minOf(crossingY - toY, abs(toX - from.x - climbX))
            points[1].set(from.x + climbX, crossingY)
            points[2].set(toX - towardHome * rise, crossingY)
        } else {
            val towardHome = if (toX < from.x) -1f else 1f
            val drop = minOf(toY - WilyMechFistMotion.CROSSING_CENTER_Y, abs(toX - from.x))
            val crossingY = toY - drop
            val climbX = if (route == WilyMechFistReturnRoute.FROM_WALL) towardHome * (from.y - crossingY) else 0f
            points[1].set(from.x + climbX, crossingY)
            points[2].set(toX - towardHome * drop, crossingY)
        }
        for (i in lengths.indices) lengths[i] = points[i].dst(points[i + 1])
    }

    /** Seconds that the whole way takes. */
    fun duration(): Float {
        val length = lengths.sum()
        return if (length <= 0f) 0f else WilyMechFistCurves.returnDuration(
            length = length,
            speed = SPEED
        )
    }

    /** Puts the fist's place after [time] seconds in [out]; true when it is at the rest place. */
    fun placeAt(time: Float, out: Vector2): Boolean {
        val length = lengths.sum()
        if (length <= 0f || time >= WilyMechFistCurves.returnDuration(
            length = length,
            speed = SPEED
        )) {
            out.set(points.last())
            return true
        }
        var distance = WilyMechFistCurves.returnDistance(
            time = time,
            length = length,
            speed = SPEED
        )
        for (i in lengths.indices) {
            val legBefore = if (i > 0) cornerLeg(i) else 0f
            val legAfter = if (i < lengths.lastIndex) cornerLeg(i + 1) else 0f
            when {
                distance < legBefore -> {
                    placeInCorner(
                        corner = i,
                        leg = legBefore,
                        ratio = (distance + legBefore) / (2f * legBefore),
                        out = out
                    )
                    return false
                }

                distance < lengths[i] - legAfter -> {
                    out.set(points[i]).lerp(points[i + 1], distance / lengths[i])
                    return false
                }

                distance < lengths[i] -> {
                    placeInCorner(
                        corner = i + 1,
                        leg = legAfter,
                        ratio = (distance - lengths[i] + legAfter) / (2f * legAfter),
                        out = out
                    )
                    return false
                }
            }
            distance -= lengths[i]
        }
        out.set(points.last())
        return false
    }

    /** The two corners share the line between them, so each takes at most half of a line. */
    private fun cornerLeg(corner: Int) = minOf(CORNER_LEG, lengths[corner - 1] / 2f, lengths[corner] / 2f)

    /** A quadratic curve with its bend point on the corner: it meets both lines in their directions and speeds. */
    private fun placeInCorner(corner: Int, leg: Float, ratio: Float, out: Vector2) {
        val bend = points[corner]
        val before = points[corner - 1]
        val after = points[corner + 1]
        val startShare = (1f - ratio) * (1f - ratio) * leg / lengths[corner - 1]
        val endShare = ratio * ratio * leg / lengths[corner]
        out.set(
            bend.x + (before.x - bend.x) * startShare + (after.x - bend.x) * endShare,
            bend.y + (before.y - bend.y) * startShare + (after.y - bend.y) * endShare
        )
    }
}
