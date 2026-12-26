package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleWalkGait
import kotlin.math.abs

/**
 * The tip's way from the bite of a Wily capsule claw's stab back to its idle point, as one curve (owner, 2026-12-22:
 * "think of a snake"), in game px; the sizes here are in tiles. The curve is a uniform cubic B-spline in time, so the
 * tip's place, velocity and acceleration are continuous. It starts at the bite with the velocity that the tip has
 * there, and its last three controls are the live idle point, so the tip slows into the idle drift and meets it exactly.
 *
 * The tip never leaves the hull of its controls and is never faster than their widest gap per [segmentTime]: the
 * controls alone keep it inside the bounds, over the floor and under the peak speed.
 */
class WilyCapsuleTentacleRecoilPath {

    companion object {
        /** A sweep reaches this far to the side of the bite. */
        const val SWEEP_DISTANCE = 6f

        /** The curl keeps this far from Mega Man's x at the bite. */
        const val CURL_CLEAR_X = 2f
        const val CURL_WIDTH = 2.5f

        /** The least room to the side for a sweep; with less, the sweep goes the other way. */
        const val MIN_SWEEP_DISTANCE = 3f

        /** The least height of a curl, up or down. */
        const val MIN_CURL_HEIGHT = 1.5f

        /** Mega Man is below the bite when his center is more than this far under it. */
        const val BELOW_MARGIN = 0.5f
        private const val TIP_HALF_WIDTH = 0.5f

        /** The tip first draws back up its body this far. */
        private const val DRAW_BACK = 0.9f

        /** A lingering tip draws back twice as far, and this far away from the sweep: the load of the whip. */
        private const val LINGER_SIDE = 0.5f

        /** Seconds from one control to the next, at least. */
        private const val SWEEP_SEGMENT_TIME = 0.28f
        private const val PLAIN_SEGMENT_TIME = 0.22f

        private const val LEAD_IN_CONTROLS = 2
        private const val HOME_CONTROLS = 3
        private const val MAX_CONTROLS = 12
    }

    private val controls = Array<Vector2>(MAX_CONTROLS)
    private var controlCount = 0
    private var progress = 0f
    private var sweepEnd = 0f
    private var segmentTime = SWEEP_SEGMENT_TIME

    init {
        for (i in 0 until MAX_CONTROLS) controls.add(Vector2())
    }

    val done: Boolean
        get() = progress >= controlCount - HOME_CONTROLS

    /** Whether the tip still sweeps or curls; after it, the tip only goes home. */
    val sweeping: Boolean
        get() = progress < sweepEnd

    /**
     * Starts a recoil that sweeps sideways past the bite at [from], toward [sweepDirection] or the other way when that
     * side has no room, and curls up, or down when Mega Man is below, before it goes home.
     *
     * @param body the unit direction of the body at the bite, from the anchor to the tip.
     * @param lingers whether the tip loads its sweep for one more [segmentTime] (a pin).
     * @param peakSpeed in tiles per second.
     */
    fun beginSweep(
        from: Vector2,
        velocity: Vector2,
        body: Vector2,
        home: Vector2,
        megaman: Vector2,
        sweepDirection: Float,
        lingers: Boolean,
        bounds: GameRectangle,
        grounds: Array<GameRectangle>,
        peakSpeed: Float
    ) {
        val tile = ConstVals.PPM.toFloat()
        val preferredX = curlX(
            fromX = from.x,
            megamanX = megaman.x,
            direction = sweepDirection,
            bounds = bounds
        )
        val otherX = curlX(
            fromX = from.x,
            megamanX = megaman.x,
            direction = -sweepDirection,
            bounds = bounds
        )
        val farX = if (preferredX.isNaN() && !otherX.isNaN()) otherX
        else if (preferredX.isNaN()) (from.x + sweepDirection * SWEEP_DISTANCE * tile)
            .coerceIn(bounds.getX(), bounds.getMaxX())
        else preferredX
        val hasClearSide = !preferredX.isNaN() || !otherX.isNaN()
        val direction = if (farX >= from.x) 1f else -1f
        val reach = abs(farX - from.x)
        val drop = if (hasClearSide && megaman.y < from.y - BELOW_MARGIN * tile) dropAt(
            fromY = from.y,
            farX = farX,
            direction = direction,
            grounds = grounds
        ) else 0f

        controlCount = LEAD_IN_CONTROLS
        val backX = from.x - body.x * DRAW_BACK * tile
        val backY = from.y - body.y * DRAW_BACK * tile
        addControl(
            x = backX,
            y = backY
        )
        if (lingers) addControl(
            x = backX - body.x * DRAW_BACK * tile - direction * LINGER_SIDE * tile,
            y = backY - body.y * DRAW_BACK * tile
        )
        addControl(
            x = from.x + direction * reach * 0.2f,
            y = from.y + DRAW_BACK * tile
        )
        if (drop > 0f) {
            addControl(
                x = farX - direction * minOf(CURL_WIDTH * tile, reach * 0.5f),
                y = from.y + 0.2f * tile
            )
            addControl(
                x = farX - direction * minOf(CURL_WIDTH * tile, reach * 0.5f) * 0.6f,
                y = from.y - drop
            )
            addControl(
                x = farX,
                y = from.y - drop * 0.6f
            )
        } else {
            val rise = maxOf(home.y - from.y, MIN_CURL_HEIGHT * tile)
            addControl(
                x = from.x + direction * reach * 0.65f,
                y = from.y + 0.2f * tile
            )
            addControl(
                x = farX,
                y = from.y + 0.3f * tile
            )
            addControl(
                x = farX,
                y = from.y + rise * 0.6f
            )
        }
        sweepEnd = controlCount - 2f
        val last = controls[controlCount - 1]
        addControl(
            x = (last.x + home.x) / 2f,
            y = maxOf((last.y + home.y) / 2f - 0.8f * tile, minOf(from.y + tile, home.y))
        )
        start(
            from = from,
            velocity = velocity,
            home = home,
            minSegmentTime = SWEEP_SEGMENT_TIME,
            peakSpeed = peakSpeed
        )
    }

    /** Starts a recoil with no sweep: the tip draws back up its body and goes home on an S. */
    fun beginPlain(from: Vector2, velocity: Vector2, body: Vector2, home: Vector2, peakSpeed: Float) {
        val dx = home.x - from.x
        val dy = home.y - from.y
        val scale = minOf(1f, from.dst(home) / (5f * ConstVals.PPM))
        val length = maxOf(from.dst(home), 0.001f)
        val upward = if (dx >= 0f) 1f else -1f
        val sideX = -dy / length * upward * scale * ConstVals.PPM
        val sideY = dx / length * upward * scale * ConstVals.PPM
        val back = DRAW_BACK * scale * ConstVals.PPM
        controlCount = LEAD_IN_CONTROLS
        addControl(
            x = from.x - body.x * back,
            y = from.y - body.y * back
        )
        addControl(
            x = from.x + dx * 0.4f + sideX * 1.4f,
            y = from.y + dy * 0.4f + sideY * 1.4f
        )
        addControl(
            x = from.x + dx * 0.8f - sideX * 1.2f,
            y = from.y + dy * 0.8f - sideY * 1.2f
        )
        sweepEnd = 0f
        start(
            from = from,
            velocity = velocity,
            home = home,
            minSegmentTime = PLAIN_SEGMENT_TIME,
            peakSpeed = peakSpeed
        )
    }

    /** Moves the tip on by [delta] and writes its place to [out]; [home] is the idle point of this frame. */
    fun update(delta: Float, home: Vector2, out: Vector2): Vector2 {
        progress += delta / segmentTime
        if (done) return out.set(home)
        for (i in controlCount - HOME_CONTROLS until controlCount) controls[i].set(home)
        val segment = progress.toInt()
        val t = progress - segment
        val s = 1f - t
        return out.setZero()
            .mulAdd(controls[segment], s * s * s / 6f)
            .mulAdd(controls[segment + 1], (3f * t * t * t - 6f * t * t + 4f) / 6f)
            .mulAdd(controls[segment + 2], (3f * s * s * s - 6f * s * s + 4f) / 6f)
            .mulAdd(controls[segment + 3], t * t * t / 6f)
    }

    private fun addControl(x: Float, y: Float) {
        controls[controlCount++].set(x, y)
    }

    /** Sets the time per segment, and the two lead-in controls that start the curve at [from] with [velocity]. */
    private fun start(from: Vector2, velocity: Vector2, home: Vector2, minSegmentTime: Float, peakSpeed: Float) {
        repeat(HOME_CONTROLS) {
            addControl(
                x = home.x,
                y = home.y
            )
        }
        var widestGap = 0f
        for (i in LEAD_IN_CONTROLS until controlCount - 1)
            widestGap = maxOf(widestGap, controls[i].dst(controls[i + 1]))
        segmentTime = maxOf(minSegmentTime, widestGap / (peakSpeed * ConstVals.PPM))
        val first = controls[LEAD_IN_CONTROLS]
        controls[0].set(first).mulAdd(velocity, -2f * segmentTime)
        controls[1].set(from).scl(1.5f).mulAdd(first, -0.5f).mulAdd(velocity, segmentTime / 2f)
        progress = 0f
    }

    /**
     * The far x of a curl toward [direction], [SWEEP_DISTANCE] past the bite, or moved off Mega Man: past him, else
     * short of him. NaN when that side has no such place inside [bounds].
     */
    private fun curlX(fromX: Float, megamanX: Float, direction: Float, bounds: GameRectangle): Float {
        val tile = ConstVals.PPM.toFloat()
        val preferred = (fromX + direction * SWEEP_DISTANCE * tile).coerceIn(bounds.getX(), bounds.getMaxX())
        if (direction * (preferred - fromX) < MIN_SWEEP_DISTANCE * tile) return Float.NaN
        val nearSide = direction * (megamanX - preferred)
        if (nearSide < -(CURL_WIDTH + CURL_CLEAR_X) * tile || nearSide > CURL_CLEAR_X * tile) return preferred
        val past = megamanX + direction * (CURL_WIDTH + CURL_CLEAR_X) * tile
        if (past in bounds.getX()..bounds.getMaxX() && direction * (past - fromX) <= SWEEP_DISTANCE * tile) return past
        val short = megamanX - direction * CURL_CLEAR_X * tile
        return if (direction * (short - fromX) >= MIN_SWEEP_DISTANCE * tile) short else Float.NaN
    }

    /** How far a downward curl goes under the bite, to a floor stab's height over the ground; 0 with too little room. */
    private fun dropAt(fromY: Float, farX: Float, direction: Float, grounds: Array<GameRectangle>): Float {
        val tile = ConstVals.PPM.toFloat()
        val floorY = WilyCapsuleWalkGait.floorTopAt(
            x = farX - direction * CURL_WIDTH / 2f * tile,
            grounds = grounds,
            halfWidth = CURL_WIDTH / 2f + TIP_HALF_WIDTH
        )
        val drop = fromY - floorY - WilyCapsuleTentacle.FLOOR_TIP_HEIGHT * tile
        return if (drop >= MIN_CURL_HEIGHT * tile) drop else 0f
    }
}
