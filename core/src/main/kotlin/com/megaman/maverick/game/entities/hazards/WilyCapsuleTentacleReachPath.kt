package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * The path of a Wily capsule claw's head in a held move (a reach, a plant), in game px: it leaves in the direction
 * the head faces and never turns tighter than [TURN_RADIUS] (owner, 2026-12-20: the snake rebuild), so the body that
 * follows the head's trail has no kink. A plan is a turn and a straight line to the target ([planFree]), or a turn, a
 * straight line, a turn and a straight approach along a set direction ([planApproach]). A target that no such path
 * reaches within [MAX_TURN] of turning gets a straight line: the head turns where it stands.
 */
class WilyCapsuleTentacleReachPath {

    companion object {
        /** The tightest turn (tiles), as for every scripted claw path. */
        const val TURN_RADIUS = 1.5f

        /** A plan turns at most this much (radians) in all; past it the head goes straight. */
        const val MAX_TURN = 1.5f * MathUtils.PI

        private const val MAX_SEGMENTS = 4
        private const val ARC = 0
        private const val LINE = 1
    }

    private val kinds = IntArray(MAX_SEGMENTS)
    private val startX = FloatArray(MAX_SEGMENTS)
    private val startY = FloatArray(MAX_SEGMENTS)
    private val endX = FloatArray(MAX_SEGMENTS)
    private val endY = FloatArray(MAX_SEGMENTS)
    private val startAngles = FloatArray(MAX_SEGMENTS)
    private val sweeps = FloatArray(MAX_SEGMENTS)
    private val lengths = FloatArray(MAX_SEGMENTS)
    private var segmentCount = 0

    private val bestKinds = IntArray(MAX_SEGMENTS)
    private val bestStartX = FloatArray(MAX_SEGMENTS)
    private val bestStartY = FloatArray(MAX_SEGMENTS)
    private val bestEndX = FloatArray(MAX_SEGMENTS)
    private val bestEndY = FloatArray(MAX_SEGMENTS)
    private val bestStartAngles = FloatArray(MAX_SEGMENTS)
    private val bestSweeps = FloatArray(MAX_SEGMENTS)
    private val bestLengths = FloatArray(MAX_SEGMENTS)
    private var bestCount = 0
    private var bestLength = Float.MAX_VALUE

    /** The whole path's length (game px). */
    var length = 0f
        private set

    /** A straight line from ([fromX], [fromY]) to ([toX], [toY]). */
    fun planStraight(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        segmentCount = 0
        addLine(
            fromX = fromX,
            fromY = fromY,
            toX = toX,
            toY = toY
        )
        commitCurrent()
    }

    /**
     * A turn of [TURN_RADIUS] from ([fromX], [fromY]) facing the unit ([headingX], [headingY]), then a straight line to
     * ([toX], [toY]); the shorter of the left and the right turn.
     */
    fun planFree(fromX: Float, fromY: Float, headingX: Float, headingY: Float, toX: Float, toY: Float) {
        bestLength = Float.MAX_VALUE
        val radius = TURN_RADIUS * ConstVals.PPM
        for (side in intArrayOf(1, -1)) {
            val centerX = fromX - side * headingY * radius
            val centerY = fromY + side * headingX * radius
            val dx = toX - centerX
            val dy = toY - centerY
            val distance = sqrt(dx * dx + dy * dy)
            if (distance < radius) continue
            val gamma = acos(radius / distance)
            val beta = atan2(dy, dx)
            val leave = if (side > 0) beta - gamma else beta + gamma
            val start = atan2(fromY - centerY, fromX - centerX)
            val sweep = sweepFrom(
                start = start,
                end = leave,
                side = side
            )
            if (abs(sweep) > MAX_TURN) continue
            segmentCount = 0
            addArc(
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                start = start,
                sweep = sweep
            )
            addLine(
                fromX = endX[0],
                fromY = endY[0],
                toX = toX,
                toY = toY
            )
            keepIfShortest()
        }
        if (!commitBest()) planStraight(
            fromX = fromX,
            fromY = fromY,
            toX = toX,
            toY = toY
        )
    }

    /**
     * A turn, a straight line and a turn, each turn of [TURN_RADIUS], from ([fromX], [fromY]) facing the unit
     * ([headingX], [headingY]), that end [approach] (game px) short of ([toX], [toY]) facing the unit
     * ([approachX], [approachY]); then a straight approach to the target. The shortest of the four turn pairs.
     */
    fun planApproach(
        fromX: Float,
        fromY: Float,
        headingX: Float,
        headingY: Float,
        toX: Float,
        toY: Float,
        approachX: Float,
        approachY: Float,
        approach: Float
    ) {
        bestLength = Float.MAX_VALUE
        val radius = TURN_RADIUS * ConstVals.PPM
        val goalX = toX - approachX * approach
        val goalY = toY - approachY * approach
        for (first in intArrayOf(1, -1)) for (second in intArrayOf(1, -1)) {
            val startCenterX = fromX - first * headingY * radius
            val startCenterY = fromY + first * headingX * radius
            val endCenterX = goalX - second * approachY * radius
            val endCenterY = goalY + second * approachX * radius
            val wx = endCenterX - startCenterX
            val wy = endCenterY - startCenterY
            val distance = sqrt(wx * wx + wy * wy)
            val angle: Float
            val straightLength: Float
            if (first == second) {
                if (distance < 0.001f) continue
                angle = atan2(wy, wx)
                straightLength = distance
            } else {
                if (distance < 2f * radius) continue
                straightLength = sqrt(distance * distance - 4f * radius * radius)
                val tilt = atan2(2f * radius, straightLength)
                angle = if (first > 0) atan2(wy, wx) + tilt else atan2(wy, wx) - tilt
            }
            val ux = MathUtils.cos(angle)
            val uy = MathUtils.sin(angle)
            val leaveX = startCenterX + first * uy * radius
            val leaveY = startCenterY - first * ux * radius
            val joinX = leaveX + ux * straightLength
            val joinY = leaveY + uy * straightLength
            val start = atan2(fromY - startCenterY, fromX - startCenterX)
            val firstSweep = sweepFrom(
                start = start,
                end = atan2(leaveY - startCenterY, leaveX - startCenterX),
                side = first
            )
            val joinAngle = atan2(joinY - endCenterY, joinX - endCenterX)
            val secondSweep = sweepFrom(
                start = joinAngle,
                end = atan2(goalY - endCenterY, goalX - endCenterX),
                side = second
            )
            if (abs(firstSweep) + abs(secondSweep) > MAX_TURN) continue
            segmentCount = 0
            addArc(
                centerX = startCenterX,
                centerY = startCenterY,
                radius = radius,
                start = start,
                sweep = firstSweep
            )
            addLine(
                fromX = endX[0],
                fromY = endY[0],
                toX = joinX,
                toY = joinY
            )
            addArc(
                centerX = endCenterX,
                centerY = endCenterY,
                radius = radius,
                start = joinAngle,
                sweep = secondSweep
            )
            addLine(
                fromX = endX[2],
                fromY = endY[2],
                toX = toX,
                toY = toY
            )
            keepIfShortest()
        }
        if (!commitBest()) planStraight(
            fromX = fromX,
            fromY = fromY,
            toX = toX,
            toY = toY
        )
    }

    /** The point [distance] (game px) along the path; past its end, the target. */
    fun pointAt(distance: Float, out: Vector2): Vector2 {
        var remaining = distance.coerceAtLeast(0f)
        for (i in 0 until segmentCount) {
            if (remaining <= lengths[i] || i == segmentCount - 1) {
                val t = if (lengths[i] <= 0.0001f) 1f else (remaining / lengths[i]).coerceIn(0f, 1f)
                return segmentPoint(
                    index = i,
                    t = t,
                    out = out
                )
            }
            remaining -= lengths[i]
        }
        return out.set(endX[segmentCount - 1], endY[segmentCount - 1])
    }

    /** The unit direction of the path [distance] (game px) along it. */
    fun tangentAt(distance: Float, out: Vector2): Vector2 {
        var remaining = distance.coerceAtLeast(0f)
        for (i in 0 until segmentCount) {
            if (remaining <= lengths[i] || i == segmentCount - 1) {
                if (kinds[i] == LINE) {
                    out.set(endX[i] - startX[i], endY[i] - startY[i])
                    val l = out.len()
                    return if (l < 0.0001f) out.set(0f, -1f) else out.scl(1f / l)
                }
                val t = if (lengths[i] <= 0.0001f) 1f else (remaining / lengths[i]).coerceIn(0f, 1f)
                val angle = startAngles[i] + sweeps[i] * t
                val sign = if (sweeps[i] >= 0f) 1f else -1f
                return out.set(-MathUtils.sin(angle) * sign, MathUtils.cos(angle) * sign)
            }
            remaining -= lengths[i]
        }
        return out.set(0f, -1f)
    }

    private fun segmentPoint(index: Int, t: Float, out: Vector2): Vector2 {
        if (kinds[index] == LINE) return out.set(
            startX[index] + (endX[index] - startX[index]) * t,
            startY[index] + (endY[index] - startY[index]) * t
        )
        val radius = lengths[index] / maxOf(abs(sweeps[index]), 0.0001f)
        val angle = startAngles[index] + sweeps[index] * t
        val centerX = startX[index] - radius * MathUtils.cos(startAngles[index])
        val centerY = startY[index] - radius * MathUtils.sin(startAngles[index])
        return out.set(centerX + radius * MathUtils.cos(angle), centerY + radius * MathUtils.sin(angle))
    }

    /** The signed sweep (radians) from [start] to [end] turning left ([side] 1) or right (-1), in [0, 2 pi). */
    private fun sweepFrom(start: Float, end: Float, side: Int): Float {
        var sweep = (end - start) * side
        while (sweep < -0.0001f) sweep += MathUtils.PI2
        while (sweep >= MathUtils.PI2 - 0.0001f) sweep -= MathUtils.PI2
        return sweep * side
    }

    private fun addArc(centerX: Float, centerY: Float, radius: Float, start: Float, sweep: Float) {
        val i = segmentCount++
        kinds[i] = ARC
        startAngles[i] = start
        sweeps[i] = sweep
        lengths[i] = radius * abs(sweep)
        startX[i] = centerX + radius * MathUtils.cos(start)
        startY[i] = centerY + radius * MathUtils.sin(start)
        endX[i] = centerX + radius * MathUtils.cos(start + sweep)
        endY[i] = centerY + radius * MathUtils.sin(start + sweep)
    }

    private fun addLine(fromX: Float, fromY: Float, toX: Float, toY: Float) {
        val i = segmentCount++
        kinds[i] = LINE
        startX[i] = fromX
        startY[i] = fromY
        endX[i] = toX
        endY[i] = toY
        val dx = toX - fromX
        val dy = toY - fromY
        lengths[i] = sqrt(dx * dx + dy * dy)
    }

    private fun keepIfShortest() {
        var total = 0f
        for (i in 0 until segmentCount) total += lengths[i]
        if (total >= bestLength) return
        bestLength = total
        bestCount = segmentCount
        for (i in 0 until segmentCount) {
            bestKinds[i] = kinds[i]
            bestStartX[i] = startX[i]
            bestStartY[i] = startY[i]
            bestEndX[i] = endX[i]
            bestEndY[i] = endY[i]
            bestStartAngles[i] = startAngles[i]
            bestSweeps[i] = sweeps[i]
            bestLengths[i] = lengths[i]
        }
    }

    private fun commitBest(): Boolean {
        if (bestLength == Float.MAX_VALUE) return false
        segmentCount = bestCount
        for (i in 0 until bestCount) {
            kinds[i] = bestKinds[i]
            startX[i] = bestStartX[i]
            startY[i] = bestStartY[i]
            endX[i] = bestEndX[i]
            endY[i] = bestEndY[i]
            startAngles[i] = bestStartAngles[i]
            sweeps[i] = bestSweeps[i]
            lengths[i] = bestLengths[i]
        }
        commitCurrent()
        return true
    }

    private fun commitCurrent() {
        length = 0f
        for (i in 0 until segmentCount) length += lengths[i]
    }
}
