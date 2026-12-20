package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The points of one Wily capsule claw, from its anchor (index 0) to its tip (the last index), in game px. The owner
 * sets the anchor and the tip each frame; each point between them follows its rest point on a damped spring, so the
 * body trails a moving tip and swings past a tip that stops. The springs get softer toward the tip, so the far joints
 * lag the most. A rest point lies on the line from the anchor to the tip at its fraction of that line, moved sideways
 * by a traveling wave (the writhe) and by a whip crack ([crack]) that runs from the anchor to the tip.
 *
 * A link floor above zero ([update]) keeps each pair of neighbours at least that far apart: when the claw is shorter
 * than its links, the rest line bows into an arc to one side, and a last pass pushes the neighbours apart.
 *
 * [predict] runs a copy of the chain ahead in time, from where it is now, for the path shadow of the joints.
 *
 * @param fractions where each point rests on the line from the anchor (0) to the tip (1), in order.
 */
class WilyCapsuleTentacleChain(private val fractions: FloatArray) {

    companion object {
        /** The spring of the joint next to the anchor and of the joint next to the tip, in radians per second. */
        const val SPRING_ROOT = 20f
        const val SPRING_TIP = 8f
        const val DAMPING_RATIO = 0.3f

        /** The writhe: a wave that runs from the anchor to the tip; amplitude in tiles at full writhe. */
        const val WRITHE_AMPLITUDE = 0.4f
        const val WRITHE_SPEED = 3.5f
        const val WRITHE_PHASE_STEP = 1.7f

        /** The whip crack: a sideways bump of this height (tiles) that takes this long to run from anchor to tip. */
        const val CRACK_AMPLITUDE = 0.9f
        const val CRACK_TRAVEL_TIME = 0.4f
        const val CRACK_WIDTH = 0.3f
        const val CRACK_DECAY = 0.35f

        private const val SUB_STEP = 1f / 240f

        /** [predict] moves its tip and keeps its links once per this step, as a frame of [update] does. */
        private const val PREDICT_TIP_STEP = 1f / 60f
        private const val LINK_PASSES = 12
    }

    /** The moving state of a chain: the live one, or the copy that [predict] runs ahead. */
    private class ChainState(pointCount: Int) {
        val points = Array<Vector2>(pointCount)
        val velocities = Array<Vector2>(pointCount)
        var time = 0f
        var crackTime = Float.MAX_VALUE
        var crackSide = 1f

        init {
            for (i in 0 until pointCount) {
                points.add(Vector2())
                velocities.add(Vector2())
            }
        }

        fun set(other: ChainState) {
            for (i in 0 until points.size) {
                points[i].set(other.points[i])
                velocities[i].set(other.velocities[i])
            }
            time = other.time
            crackTime = other.crackTime
            crackSide = other.crackSide
        }
    }

    val pointCount = fractions.size

    private val live = ChainState(pointCount)
    private val preview = ChainState(pointCount)
    private val rest = Array<Vector2>(pointCount)
    private val direction = Vector2()
    private val previewTip = Vector2()

    init {
        for (i in 0 until pointCount) rest.add(Vector2())
    }

    fun point(index: Int, out: Vector2): Vector2 = out.set(live.points[index])

    /** Puts every point on the straight line from [anchor] to [tip], at rest. */
    fun reset(anchor: Vector2, tip: Vector2) {
        live.time = 0f
        live.crackTime = Float.MAX_VALUE
        for (i in 0 until pointCount) {
            live.points[i].set(anchor).lerp(tip, fractions[i])
            live.velocities[i].setZero()
        }
    }

    /** Starts a whip crack that bends the body to [side] (1 or -1, left of the line from the anchor to the tip). */
    fun crack(side: Float) {
        live.crackTime = 0f
        live.crackSide = side
    }

    /**
     * @param writhe the scale of the writhe, 0 (still) to 1.
     * @param minLinkLength the link floor in game px; 0 for none.
     * @param bowSide the side (1 or -1) that a claw shorter than its links bows to.
     * @param droop 1 for rest points on the straight line; above 1, a joint's height follows its fraction to this
     * power, so the body stays near the anchor's height and drops steeply to the tip.
     */
    fun update(
        delta: Float,
        anchor: Vector2,
        tip: Vector2,
        writhe: Float,
        minLinkLength: Float,
        bowSide: Float,
        droop: Float
    ) {
        advance(
            state = live,
            delta = delta,
            anchor = anchor,
            tip = tip,
            writhe = writhe,
            minLinkLength = minLinkLength,
            bowSide = bowSide,
            droop = droop
        )
        live.points[0].set(anchor)
        live.points[pointCount - 1].set(tip)
        if (minLinkLength > 0f) keepLinks(points = live.points, minLinkLength = minLinkLength)
    }

    /**
     * Runs a copy of the chain ahead from its live state and writes its points at each lead time; the live chain does
     * not change. The anchor holds still; the tip moves from [tipStart] straight toward [tipGoal] at [tipSpeed] and
     * stops there. The other parameters are those of [update].
     *
     * @param leads the times ahead (seconds), in ascending order.
     * @param out the points at lead `k` go to `out[k * pointCount + i]`; it holds at least `leads.size * pointCount`.
     */
    fun predict(
        leads: FloatArray,
        anchor: Vector2,
        tipStart: Vector2,
        tipGoal: Vector2,
        tipSpeed: Float,
        writhe: Float,
        minLinkLength: Float,
        bowSide: Float,
        droop: Float,
        out: Array<Vector2>
    ) {
        preview.set(live)
        val tipDistance = tipStart.dst(tipGoal)
        var elapsed = 0f
        for (k in leads.indices) {
            while (elapsed < leads[k]) {
                val chunk = minOf(PREDICT_TIP_STEP, leads[k] - elapsed)
                elapsed += chunk
                val travel = minOf(tipSpeed * elapsed, tipDistance)
                if (tipDistance > 0.0001f) previewTip.set(tipStart).lerp(tipGoal, travel / tipDistance)
                else previewTip.set(tipStart)
                advance(
                    state = preview,
                    delta = chunk,
                    anchor = anchor,
                    tip = previewTip,
                    writhe = writhe,
                    minLinkLength = minLinkLength,
                    bowSide = bowSide,
                    droop = droop
                )
                preview.points[0].set(anchor)
                preview.points[pointCount - 1].set(previewTip)
                if (minLinkLength > 0f) keepLinks(points = preview.points, minLinkLength = minLinkLength)
            }
            for (i in 0 until pointCount) out[k * pointCount + i].set(preview.points[i])
        }
    }

    private fun advance(
        state: ChainState,
        delta: Float,
        anchor: Vector2,
        tip: Vector2,
        writhe: Float,
        minLinkLength: Float,
        bowSide: Float,
        droop: Float
    ) {
        var left = delta
        while (left > 0f) {
            val step = minOf(left, SUB_STEP)
            left -= step
            state.time += step
            if (state.crackTime != Float.MAX_VALUE) state.crackTime += step
            updateRest(
                state = state,
                anchor = anchor,
                tip = tip,
                writhe = writhe,
                minLinkLength = minLinkLength,
                bowSide = bowSide,
                droop = droop
            )
            for (i in 1 until pointCount - 1) {
                val omega = MathUtils.lerp(SPRING_ROOT, SPRING_TIP, fractions[i])
                val point = state.points[i]
                val velocity = state.velocities[i]
                val ax = omega * omega * (rest[i].x - point.x) - 2f * DAMPING_RATIO * omega * velocity.x
                val ay = omega * omega * (rest[i].y - point.y) - 2f * DAMPING_RATIO * omega * velocity.y
                velocity.add(ax * step, ay * step)
                point.add(velocity.x * step, velocity.y * step)
            }
        }
    }

    private fun updateRest(
        state: ChainState,
        anchor: Vector2,
        tip: Vector2,
        writhe: Float,
        minLinkLength: Float,
        bowSide: Float,
        droop: Float
    ) {
        direction.set(tip).sub(anchor)
        val length = direction.len()
        if (length > 0.0001f) direction.scl(1f / length) else direction.set(0f, -1f)
        val perpX = -direction.y
        val perpY = direction.x

        val linkCount = pointCount - 1
        val ropeLength = minLinkLength * linkCount
        val bowDepth = if (ropeLength > length) bowDepth(chord = length, arc = ropeLength) else 0f

        val crackFront = state.crackTime / CRACK_TRAVEL_TIME
        val crackFade = if (state.crackTime == Float.MAX_VALUE) 0f else exp(-state.crackTime / CRACK_DECAY)

        for (i in 0 until pointCount) {
            val t = fractions[i]
            val envelope = MathUtils.sin(t * MathUtils.PI)
            var side = writhe * WRITHE_AMPLITUDE * envelope *
                MathUtils.sin(state.time * WRITHE_SPEED - i * WRITHE_PHASE_STEP)
            if (crackFade > 0f) {
                val distance = (t - crackFront) / CRACK_WIDTH
                side += state.crackSide * CRACK_AMPLITUDE * crackFade * envelope * exp(-distance * distance)
            }
            side = side * ConstVals.PPM + bowSide * bowDepth * envelope
            rest[i].set(anchor).mulAdd(direction, t * length).add(perpX * side, perpY * side)
            if (droop != 1f) rest[i].y += (tip.y - anchor.y) * (t.pow(droop) - t)
        }
    }

    /** About the depth of a bow of length [arc] over the chord [chord]: a parabola fit, also for a chord near 0. */
    private fun bowDepth(chord: Float, arc: Float): Float {
        val slack = arc - chord
        return sqrt(3f / 8f * chord * slack + 3f / 16f * slack * slack)
    }

    private fun keepLinks(points: Array<Vector2>, minLinkLength: Float) {
        for (pass in 0 until LINK_PASSES) for (i in 1 until pointCount) {
            val a = points[i - 1]
            val b = points[i]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val distance = sqrt(dx * dx + dy * dy)
            if (distance >= minLinkLength || distance < 0.0001f) continue
            val push = minLinkLength - distance
            val nx = dx / distance
            val ny = dy / distance
            val aFixed = i - 1 == 0
            val bFixed = i == pointCount - 1
            when {
                aFixed && bFixed -> Unit
                aFixed -> b.add(nx * push, ny * push)
                bFixed -> a.sub(nx * push, ny * push)
                else -> {
                    a.sub(nx * push / 2f, ny * push / 2f)
                    b.add(nx * push / 2f, ny * push / 2f)
                }
            }
        }
    }
}
