package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The tip's path in a Wily capsule claw's lash, in game px; the sizes here are in tiles. A lash is a swing, and its
 * path never turns tighter than [TURN_RADIUS] (owner, 2026-12-20: the snake rebuild):
 * - the windup: the tip backs up its straight body (the line from the anchor to the stab), at least [WINDUP_DISTANCE]
 *   and as far as the turn into the sweep needs, in [WINDUP_TIME] (the cue, the same in both modes);
 * - the swing: the tip comes back down that line, turns on a circle of [TURN_RADIUS] into the sweep at the
 *   stab's height (the circle sits over that height, so the tip never dips under the stab), sweeps forward, curves
 *   up on a quarter ellipse up to [ARC_RADIUS_X] wide and [ARC_RADIUS_Y] tall, then goes straight up to its rise top,
 *   over the anchor's height; one ease (slow start, fast middle) carries it the whole way and [OVERSHOOT] past the
 *   top;
 * - the settle: the tip eases back down to the top in [SETTLE_TIME].
 *
 * The swing's ends come from Mega Man's place at its start ([beginSwing]): the arc rises [SWEEP_DISTANCE] past the
 * stab, or, when he stands within [RISE_CLEAR_X] of the arc's span, [RISE_CLEAR_X] past him, or else
 * [RISE_CLEAR_X] short of him, so the rise never comes up under him. Every x stays inside the bounds; a sweep with no
 * room for its turns before the bound (the turn into the sweep and one of [TURN_RADIUS] into the rise) goes the other
 * way, and so does a swing whose turns leave its rise near him, when the other way rises clear of him with a full
 * turn from its windup.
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

        /** The tightest turn (tiles) of the path, as for every scripted claw path. */
        const val TURN_RADIUS = 1.5f

        /**
         * The windup backs up at most this far (tiles) up the line, and stops at least [ANCHOR_GAP] short of the anchor.
         */
        const val MAX_WINDUP_DISTANCE = 5f
        const val ANCHOR_GAP = 1f

        /** The rise top is at least this far (tiles) over the stab: room for a turn of [TURN_RADIUS] into the rise. */
        const val MIN_RISE = TURN_RADIUS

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
    private var lineX = 0f
    private var lineY = -1f
    private var windupDistance = 0f
    private var minX = 0f
    private var maxX = 0f

    private var turnRadius = 0f
    private var turnLength = 0f
    private var turnAngle = 0f
    private var sweepStartX = 0f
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
     * Starts the windup from the stab at ([fromX], [fromY]), which lies along the unit direction ([lineX], [lineY])
     * from the anchor, [lineLength] (game px) away, for a sweep toward [sweepDirection] (see the class doc for when it
     * goes the other way), inside [boundsMinX] to [boundsMaxX].
     */
    fun beginWindup(
        fromX: Float,
        fromY: Float,
        lineX: Float,
        lineY: Float,
        lineLength: Float,
        sweepDirection: Float,
        boundsMinX: Float,
        boundsMaxX: Float
    ) {
        val tile = ConstVals.PPM.toFloat()
        stabX = fromX
        stabY = fromY
        this.lineX = lineX
        this.lineY = lineY
        minX = boundsMinX
        maxX = boundsMaxX
        val maxBack = minOf(MAX_WINDUP_DISTANCE * tile, maxOf(0f, lineLength - ANCHOR_GAP * tile))
        direction = sweepDirection
        planTurn(maxBack)
        if (!roomToSweep()) {
            direction = -sweepDirection
            planTurn(maxBack)
            if (!roomToSweep()) {
                direction = sweepDirection
                planTurn(maxBack)
            }
        }
        windupDistance = maxOf(WINDUP_DISTANCE * tile, turnLength).coerceAtMost(maxOf(turnLength, maxBack))
        time = 0f
        phase = LashPathPhase.WINDUP
    }

    /** Whether the bound leaves room past the stab for the turn into the sweep and a turn into the rise. */
    private fun roomToSweep(): Boolean {
        val needed = turnLength + TURN_RADIUS * ConstVals.PPM
        return if (direction > 0f) stabX + needed <= maxX else stabX - needed >= minX
    }

    /**
     * The turn from the strike line into the sweep: a circle of [TURN_RADIUS] tangent to both, over the stab's
     * height. A strike that does not point down has no turn (its tip sweeps on from the stab).
     */
    private fun planTurn(maxBack: Float) {
        val cos = (lineX * direction).coerceIn(-1f, 1f)
        turnAngle = acos(cos)
        if (lineY > -0.1f || turnAngle < 0.01f) {
            turnAngle = 0f
            turnRadius = 0f
            turnLength = 0f
            return
        }
        val half = tan(turnAngle / 2f)
        turnRadius = TURN_RADIUS * ConstVals.PPM
        turnLength = turnRadius * half
        if (turnLength > maxBack) {
            turnLength = maxBack
            turnRadius = maxBack / half
        }
    }

    /**
     * Plans the swing from the windup's end, with its rise top at [anchorY] (at least [MIN_RISE] over the stab) and
     * clear of Mega Man at [megamanX], and starts it at [lashSpeed] (tiles per second).
     */
    fun beginSwing(anchorY: Float, megamanX: Float, lashSpeed: Float) {
        val tile = ConstVals.PPM.toFloat()
        val turn = TURN_RADIUS * tile
        riseHeight = maxOf(anchorY - stabY, MIN_RISE * tile)
        var riseX = planRise(megamanX)
        if (nearArc(riseX = riseX, megamanX = megamanX)) {
            direction = -direction
            planTurn(maxBack = windupDistance)
            val otherRiseX = planRise(megamanX)
            val fullTurn = turnAngle == 0f || turnRadius >= TURN_RADIUS * tile - 0.01f
            if (fullTurn && roomToSweep() && !nearArc(riseX = otherRiseX, megamanX = megamanX)) riseX = otherRiseX
            else {
                direction = -direction
                planTurn(maxBack = windupDistance)
                riseX = planRise(megamanX)
            }
        }
        arcRadiusX = minOf(ARC_RADIUS_X * tile, abs(riseX - sweepStartX))
        arcHeight = minOf(riseHeight, ARC_RADIUS_Y * tile)
        arcRadiusX = minOf(arcRadiusX, arcHeight * arcHeight / turn)
        arcHeight = minOf(arcHeight, arcRadiusX * arcRadiusX / turn)
        arcStartX = riseX - direction * arcRadiusX
        sweepLength = abs(arcStartX - sweepStartX)
        fillArcLengths()
        pathLength = (windupDistance - turnLength) + turnRadius * turnAngle + sweepLength + arcLengths[ARC_SAMPLES] +
            riseHeight - arcHeight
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
            LashPathPhase.WINDUP -> {
                val back = windupDistance * ease(time / WINDUP_TIME)
                out.set(stabX - lineX * back, stabY - lineY * back)
            }

            LashPathPhase.SWING ->
                pointAt(distance = (pathLength + OVERSHOOT * tile) * ease(time / swingDuration), out = out)

            LashPathPhase.SETTLE ->
                pointAt(distance = pathLength + OVERSHOOT * tile * (1f - ease(time / SETTLE_TIME)), out = out)

            LashPathPhase.DONE -> pointAt(distance = pathLength, out = out)
        }
    }

    /** Puts the sweep's start past the turn and returns the rise top's x, at least a turn past the sweep's start. */
    private fun planRise(megamanX: Float): Float {
        val turn = TURN_RADIUS * ConstVals.PPM
        sweepStartX = stabX + direction * turnLength
        val riseX = riseTopX(megamanX)
        return if (direction * (riseX - sweepStartX) < turn) (sweepStartX + direction * turn).coerceIn(minX, maxX)
        else riseX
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
        if (direction * (short - sweepStartX) > 0f) return short
        return if (abs(sweepStartX - megamanX) > abs(preferred - megamanX)) sweepStartX else preferred
    }

    /** Whether Mega Man at [megamanX] is within [RISE_CLEAR_X] of the span of an arc that rises at [riseX]. */
    private fun nearArc(riseX: Float, megamanX: Float): Boolean {
        val clear = RISE_CLEAR_X * ConstVals.PPM
        val arcStart = riseX - direction * minOf(ARC_RADIUS_X * ConstVals.PPM, abs(riseX - sweepStartX))
        val low = minOf(arcStart, riseX) - clear
        val high = maxOf(arcStart, riseX) + clear
        return megamanX in low..high
    }

    /**
     * The point at [distance] (game px) along the swing from the windup's end: down the strike line, the turn, the
     * sweep, the arc; past the arc's top it goes straight up.
     */
    private fun pointAt(distance: Float, out: Vector2): Vector2 {
        var along = distance
        val down = windupDistance - turnLength
        if (along <= down) {
            val back = windupDistance - along
            return out.set(stabX - lineX * back, stabY - lineY * back)
        }
        along -= down
        val turnArc = turnRadius * turnAngle
        if (along <= turnArc) return turnPoint(theta = if (turnRadius <= 0f) 0f else along / turnRadius, out = out)
        along -= turnArc
        if (along <= sweepLength) return out.set(sweepStartX + direction * along, stabY)
        along -= sweepLength
        val arcLength = arcLengths[ARC_SAMPLES]
        if (along >= arcLength) return out.set(arcStartX + direction * arcRadiusX, stabY + arcHeight + along - arcLength)
        var i = 1
        while (i < ARC_SAMPLES && arcLengths[i] < along) i++
        val segment = arcLengths[i] - arcLengths[i - 1]
        val ratio = if (segment <= 0f) 0f else (along - arcLengths[i - 1]) / segment
        val theta = (i - 1 + ratio) / ARC_SAMPLES * MathUtils.HALF_PI
        return arcPoint(theta = theta, out = out)
    }

    /**
     * The turn's point [theta] (radians) from its start on the strike line; it ends ([turnAngle]) on the sweep, at
     * its lowest point, [turnLength] past the stab.
     */
    private fun turnPoint(theta: Float, out: Vector2): Vector2 {
        val angle = -MathUtils.HALF_PI - direction * (turnAngle - theta)
        return out.set(sweepStartX + turnRadius * MathUtils.cos(angle), stabY + turnRadius + turnRadius * MathUtils.sin(angle))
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
