package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * The points where the phase 2 capsule parks between its hops: three high ones (left, center, right) and two mid
 * ones. Each is the hull center in tiles from the bottom left corner of the room (`wily_room`, 16 x 14 tiles). The
 * mid ones stay clear of the side platforms (cols 2-4 and 12-14, top at 7 tiles), so a Mega Man who stands there is
 * not under the hull.
 */
object WilyCapsuleStations {

    private val X = floatArrayOf(4.5f, 8f, 11.5f, 6.5f, 9.5f)
    private val Y = floatArrayOf(11f, 11.25f, 11f, 9.5f, 9.5f)
    private const val HIGH_COUNT = 3

    val COUNT = X.size

    fun isHigh(station: Int) = station < HIGH_COUNT

    fun position(station: Int, room: GameRectangle, out: Vector2): Vector2 =
        out.set(room.getX() + X[station] * ConstVals.PPM, room.getY() + Y[station] * ConstVals.PPM)

    /**
     * The station of the next hop: for a dive, the high station nearest Mega Man (which can be the current one), so
     * that the dive comes down near him; for any other card, a random station other than [current] (-1 for none).
     */
    fun next(current: Int, card: WilyCapsuleCard, megamanX: Float, room: GameRectangle, random: GameRandom): Int {
        if (card == WilyCapsuleCard.DIVE) {
            var nearest = 0
            for (station in 1 until HIGH_COUNT) {
                val distance = abs(room.getX() + X[station] * ConstVals.PPM - megamanX)
                if (distance < abs(room.getX() + X[nearest] * ConstVals.PPM - megamanX)) nearest = station
            }
            return nearest
        }
        if (current < 0) return random.nextInt(0, COUNT - 1)
        val pick = random.nextInt(0, COUNT - 2)
        return if (pick >= current) pick + 1 else pick
    }
}
