package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The tip's path in a Wily capsule claw's lash, in game px; the sizes here are in tiles. A lash is a swing:
 * - the windup: the tip eases back [WINDUP_DISTANCE] from the stab, at the stab's height, in [WINDUP_TIME] (the cue,
 *   the same in both modes);
 * - the swing: the tip sweeps forward at the stab's height, curves up on a quarter ellipse [ARC_RADIUS_X] wide and
 *   up to [ARC_RADIUS_Y] tall, then goes straight up to its rise top, over the anchor's height; one ease (slow start,
 *   fast middle) carries it the whole way and [OVERSHOOT] past the top;
 * - the settle: the tip eases back down to the top in [SETTLE_TIME].
 *
 * The swing's ends come from Mega Man's place at its start ([beginSwing]): the arc rises [SWEEP_DISTANCE] past the
 * stab, or, when he stands within [RISE_CLEAR_X] of the arc's span, [RISE_CLEAR_X] past him, or else
 * [RISE_CLEAR_X] short of him, so the rise never comes up under him. Every x stays inside the bounds.
 */
class WilyCapsuleTentacleLashPath {

    companion object {
        const val WINDUP_DISTANCE = 1f
        const val WINDUP_TIME = 0.4f
        const val SWEEP_DISTANCE = 6f
        const val ARC_RADIUS_X = 2.5f
        const val ARC_RADIUS_Y = 4f
        const val OVERSHOOT = 0.75f
        const val SETTLE_TIME = 0.25f
        const val RISE_CLEAR_X = 2f

        /** The rise top is at least this far (tiles) over the stab, also for a stab at or over the anchor's height. */
        const val MIN_RISE = 1f

        /** The swing's peak speed is this many times the lash speed; the ease's average is 2 / pi of the peak. */
        const val PEAK_SPEED_SCALE = 2f

        private const val ARC_SAMPLES = 24
    }

    enum class LashPathPhase { WINDUP, SWING, SETTLE, DONE }

    var phase = LashPathPhase.DONE
        private set

    private var direction = 1f

    private var stabX = 0f
    private var stabY = 0f
    private var windupX = 0f
    private var minX = 0f
    private var maxX = 0f

    private var sweepLength = 0f
    private var arcStartX = 0f
    private var arcRadiusX = 0f
    private var riseHeight = 0f
    private var arcHeight = 0f
    private var pathLength = 0f
    private var swingDuration = 0f
    private val arcLengths = FloatArray(ARC_SAMPLES + 1)

    private var time = 0f

    /**
     * Starts the windup from the stab at ([fromX], [fromY]) for a sweep toward [sweepDirection], inside [boundsMinX]
     * to [boundsMaxX].
     */
    fun beginWindup(fromX: Float, fromY: Float, sweepDirection: Float, boundsMinX: Float, boundsMaxX: Float) {
        stabX = fromX
        stabY = fromY
        direction = sweepDirection
        minX = boundsMinX
        maxX = boundsMaxX
        windupX = (stabX - direction * WINDUP_DISTANCE * ConstVals.PPM).coerceIn(minX, maxX)
        time = 0f
        phase = LashPathPhase.WINDUP
    }

    /**
     * Plans the swing from the windup's end, with its rise top at [anchorY] (at least [MIN_RISE] over the stab) and
     * clear of Mega Man at [megamanX], and starts it at [lashSpeed] (tiles per second).
     */
    fun beginSwing(anchorY: Float, megamanX: Float, lashSpeed: Float) {
        val tile = ConstVals.PPM.toFloat()
        riseHeight = maxOf(anchorY - stabY, MIN_RISE * tile)
        arcHeight = minOf(riseHeight, ARC_RADIUS_Y * tile)
        val riseX = riseTopX(megamanX)
        arcRadiusX = minOf(ARC_RADIUS_X * tile, abs(riseX - windupX))
        arcStartX = riseX - direction * arcRadiusX
        sweepLength = abs(arcStartX - windupX)
        fillArcLengths()
        pathLength = sweepLength + arcLengths[ARC_SAMPLES] + riseHeight - arcHeight
        val peakSpeed = PEAK_SPEED_SCALE * lashSpeed * tile
        swingDuration = (pathLength + OVERSHOOT * tile) * MathUtils.PI / (2f * peakSpeed)
        time = 0f
        phase = LashPathPhase.SWING
    }

    /** Advances the lash; a finished windup waits in [LashPathPhase.WINDUP] at its end until [beginSwing]. */
    fun update(delta: Float) {
        if (phase == LashPathPhase.DONE) return
        time += delta
        when (phase) {
            LashPathPhase.WINDUP -> time = minOf(time, WINDUP_TIME)
            LashPathPhase.SWING -> if (time >= swingDuration) {
                time = 0f
                phase = LashPathPhase.SETTLE
            }

            LashPathPhase.SETTLE -> if (time >= SETTLE_TIME) {
                time = SETTLE_TIME
                phase = LashPathPhase.DONE
            }

            LashPathPhase.DONE -> Unit
        }
    }

    val windupDone: Boolean
        get() = phase == LashPathPhase.WINDUP && time >= WINDUP_TIME

    /** The tip's place now. After the settle it stays at the rise top. */
    fun tip(out: Vector2): Vector2 {
        val tile = ConstVals.PPM.toFloat()
        return when (phase) {
            LashPathPhase.WINDUP -> out.set(MathUtils.lerp(stabX, windupX, ease(time / WINDUP_TIME)), stabY)
            LashPathPhase.SWING ->
                pointAt(distance = (pathLength + OVERSHOOT * tile) * ease(time / swingDuration), out = out)

            LashPathPhase.SETTLE ->
                pointAt(distance = pathLength + OVERSHOOT * tile * (1f - ease(time / SETTLE_TIME)), out = out)

            LashPathPhase.DONE -> pointAt(distance = pathLength, out = out)
        }
    }

    /** The x of the rise top: [SWEEP_DISTANCE] past the stab, moved off Mega Man (see the class doc). */
    private fun riseTopX(megamanX: Float): Float {
        val tile = ConstVals.PPM.toFloat()
        val clear = RISE_CLEAR_X * tile
        val preferred = (stabX + direction * SWEEP_DISTANCE * tile).coerceIn(minX, maxX)
        if (!nearArc(riseX = preferred, megamanX = megamanX)) return preferred
        val past = megamanX + direction * (clear + ARC_RADIUS_X * tile)
        if (past in minX..maxX) return past
        val short = megamanX - direction * clear
        if (direction * (short - windupX) > 0f) return short
        return if (abs(windupX - megamanX) > abs(preferred - megamanX)) windupX else preferred
    }

    /** Whether Mega Man at [megamanX] is within [RISE_CLEAR_X] of the span of an arc that rises at [riseX]. */
    private fun nearArc(riseX: Float, megamanX: Float): Boolean {
        val clear = RISE_CLEAR_X * ConstVals.PPM
        val arcStart = riseX - direction * minOf(ARC_RADIUS_X * ConstVals.PPM, abs(riseX - windupX))
        val low = minOf(arcStart, riseX) - clear
        val high = maxOf(arcStart, riseX) + clear
        return megamanX in low..high
    }

    /** The point at [distance] (game px) along the path from the windup's end; past the top it goes straight up. */
    private fun pointAt(distance: Float, out: Vector2): Vector2 {
        if (distance <= sweepLength) return out.set(windupX + direction * distance, stabY)
        val alongArc = distance - sweepLength
        val arcLength = arcLengths[ARC_SAMPLES]
        if (alongArc >= arcLength) return out.set(arcStartX + direction * arcRadiusX, stabY + arcHeight + alongArc - arcLength)
        var i = 1
        while (i < ARC_SAMPLES && arcLengths[i] < alongArc) i++
        val segment = arcLengths[i] - arcLengths[i - 1]
        val ratio = if (segment <= 0f) 0f else (alongArc - arcLengths[i - 1]) / segment
        val theta = (i - 1 + ratio) / ARC_SAMPLES * MathUtils.HALF_PI
        return arcPoint(theta = theta, out = out)
    }

    /** The quarter ellipse from the arc's start (theta 0, moving along x) to its top (theta pi / 2, moving up). */
    private fun arcPoint(theta: Float, out: Vector2): Vector2 = out.set(
        arcStartX + direction * arcRadiusX * MathUtils.sin(theta),
        stabY + arcHeight * (1f - MathUtils.cos(theta))
    )

    private fun fillArcLengths() {
        arcLengths[0] = 0f
        var lastX = arcStartX
        var lastY = stabY
        for (i in 1..ARC_SAMPLES) {
            val theta = i.toFloat() / ARC_SAMPLES * MathUtils.HALF_PI
            val x = arcStartX + direction * arcRadiusX * MathUtils.sin(theta)
            val y = stabY + arcHeight * (1f - MathUtils.cos(theta))
            val dx = x - lastX
            val dy = y - lastY
            arcLengths[i] = arcLengths[i - 1] + sqrt(dx * dx + dy * dy)
            lastX = x
            lastY = y
        }
    }

    /** Slow at both ends: 0 to 1 over 0 to 1. */
    private fun ease(ratio: Float) = (1f - MathUtils.cos(MathUtils.PI * ratio.coerceIn(0f, 1f))) / 2f
}
