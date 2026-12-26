package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/**
 * The points where the phase 2 capsule parks between its hops: three high ones (left, center, right) and two mid
 * ones, and the two midair platforms they keep clear of. Each point is in tiles from the bottom left corner of the
 * room (`wily_room`, 16 x 14 tiles); a station is the hull center. The high side stations hang the claw tips at a
 * platform's inner edge, not over it; the mid ones keep the hull off the platforms (cols 2-4 and 12-14, top at 7
 * tiles), so a Mega Man who stands there is not under the hull.
 */
object WilyCapsuleStations {

    const val CENTER = 1

    /** The rest drift: the hull swings this far (tiles) over this period (seconds) while it rests. */
    const val REST_DRIFT_AMPLITUDE = 1f
    const val REST_DRIFT_PERIOD = 3.5f

    private val X = floatArrayOf(5.5f, 8f, 10.5f, 6.5f, 9.5f)
    private val Y = floatArrayOf(11f, 11.25f, 11f, 9.5f, 9.5f)
    private const val HIGH_COUNT = 3
    private const val ROOM_CENTER_X = 8f
    private const val ROOM_WIDTH = 16f

    private val PLATFORM_LEFT_X = floatArrayOf(2f, 12f)
    private const val PLATFORM_WIDTH = 2f
    const val PLATFORM_TOP = 7f

    /** Where Mega Man is over a platform: half his width past each edge, and his height above the top. */
    private const val STANDING_HALF_WIDTH = 0.5f
    private const val STANDING_HEIGHT = 1.5f

    /** Feet this far under a platform top or more are on the floor, a step or in a jump from the floor. */
    private const val BELOW_PLATFORMS_GAP = 0.5f

    /** The cannon orbs pause at least this far (tiles) from the side walls, and this far past a platform's edge. */
    private const val ORB_PAUSE_WALL_GAP = 1.5f
    private const val ORB_PAUSE_PLATFORM_GAP = 0.5f

    val COUNT = X.size

    val PLATFORM_COUNT = PLATFORM_LEFT_X.size

    fun isHigh(station: Int) = station < HIGH_COUNT

    fun position(station: Int, room: GameRectangle, out: Vector2): Vector2 =
        out.set(room.getX() + X[station] * ConstVals.PPM, room.getY() + Y[station] * ConstVals.PPM)

    /**
     * The station of the next hop: for a dive, the high station nearest Mega Man (which can be the current one), so
     * that the dive comes down near him; for a slingshot, the center station; for any other card, a random station
     * other than [current] (-1 for none).
     */
    fun next(current: Int, card: WilyCapsuleCard, megamanX: Float, room: GameRectangle, random: GameRandom): Int {
        if (card == WilyCapsuleCard.SLINGSHOT) return CENTER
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

    /**
     * The x offset (tiles) of the resting hull from [station] after [time] seconds of rest: a sine swing that starts
     * at the station with no jump. A side station swings toward the room center and back, so that it never carries
     * the hull or the claws toward the near platform; the center station swings to both sides.
     */
    fun restDriftX(station: Int, time: Float): Float {
        val angle = MathUtils.PI2 * time / REST_DRIFT_PERIOD
        if (X[station] == ROOM_CENTER_X) return REST_DRIFT_AMPLITUDE * MathUtils.sin(angle)
        val inward = if (X[station] < ROOM_CENTER_X) 1f else -1f
        return inward * REST_DRIFT_AMPLITUDE * (1f - MathUtils.cos(angle))
    }

    /**
     * Whether the segment from ([fromX], [fromY]) to ([toX], [toY]) (tiles), widened by [margin] on each side,
     * passes the space where Mega Man stands on a platform: from half his width past each edge, and from the top to
     * his head. A point is a segment of length zero.
     */
    fun crossesPlatformSpace(fromX: Float, fromY: Float, toX: Float, toY: Float, margin: Float): Boolean {
        for (i in PLATFORM_LEFT_X.indices) {
            val minX = PLATFORM_LEFT_X[i] - STANDING_HALF_WIDTH - margin
            val maxX = PLATFORM_LEFT_X[i] + PLATFORM_WIDTH + STANDING_HALF_WIDTH + margin
            val minY = PLATFORM_TOP - margin
            val maxY = PLATFORM_TOP + STANDING_HEIGHT + margin
            if (segmentHitsBox(fromX, fromY, toX, toY, minX, minY, maxX, maxY)) return true
        }
        return false
    }

    /**
     * The space where Mega Man stands on platform [index] (0 left, 1 right), widened by [margin] on each side: from
     * half his width past each edge, and from the top to his head; in tiles from the room's bottom left.
     */
    fun platformSpace(index: Int, margin: Float, out: GameRectangle): GameRectangle = out.set(
        PLATFORM_LEFT_X[index] - STANDING_HALF_WIDTH - margin,
        PLATFORM_TOP - margin,
        PLATFORM_WIDTH + 2f * (STANDING_HALF_WIDTH + margin),
        STANDING_HEIGHT + 2f * margin
    )

    /** Whether feet at [feetY] (tiles) are below the platforms: on the floor, a step, or in a jump from there. */
    fun feetBelowPlatforms(feetY: Float) = feetY < PLATFORM_TOP - BELOW_PLATFORMS_GAP

    /** Whether a Mega Man centered on [x] with his feet at [feetY] (tiles) stands on a platform or falls onto one. */
    fun overPlatform(x: Float, feetY: Float) = !feetBelowPlatforms(feetY) && PLATFORM_LEFT_X.any {
        x > it - STANDING_HALF_WIDTH && x < it + PLATFORM_WIDTH + STANDING_HALF_WIDTH
    }

    /**
     * Where a cannon orb that flies out toward [x] (tiles) pauses: inside the room, and never over a platform. A point
     * over a platform moves to the platform's wall side, so the orb pauses beside the platform, not above it.
     */
    fun orbPauseX(x: Float): Float {
        var pause = x.coerceIn(ORB_PAUSE_WALL_GAP, ROOM_WIDTH - ORB_PAUSE_WALL_GAP)
        for (i in PLATFORM_LEFT_X.indices) {
            val minX = PLATFORM_LEFT_X[i] - ORB_PAUSE_PLATFORM_GAP
            val maxX = PLATFORM_LEFT_X[i] + PLATFORM_WIDTH + ORB_PAUSE_PLATFORM_GAP
            if (pause < minX || pause > maxX) continue
            pause = if (PLATFORM_LEFT_X[i] < ROOM_CENTER_X) minX else maxX
        }
        return pause.coerceIn(ORB_PAUSE_WALL_GAP, ROOM_WIDTH - ORB_PAUSE_WALL_GAP)
    }

    private fun segmentHitsBox(
        fromX: Float,
        fromY: Float,
        toX: Float,
        toY: Float,
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float
    ): Boolean {
        var enter = 0f
        var exit = 1f
        val dx = toX - fromX
        val dy = toY - fromY
        if (abs(dx) < MathUtils.FLOAT_ROUNDING_ERROR) {
            if (fromX < minX || fromX > maxX) return false
        } else {
            var near = (minX - fromX) / dx
            var far = (maxX - fromX) / dx
            if (near > far) near = far.also { far = near }
            enter = maxOf(enter, near)
            exit = minOf(exit, far)
        }
        if (abs(dy) < MathUtils.FLOAT_ROUNDING_ERROR) {
            if (fromY < minY || fromY > maxY) return false
        } else {
            var near = (minY - fromY) / dy
            var far = (maxY - fromY) / dy
            if (near > far) near = far.also { far = near }
            enter = maxOf(enter, near)
            exit = minOf(exit, far)
        }
        return enter <= exit
    }
}
