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
 * by a whip crack ([crack]) that runs from the anchor to the tip, and in x by the sway (a standing sine, every joint in
 * step, so each joint's path is a short left-right swing).
 *
 * A link floor above zero ([update]) keeps each pair of neighbours at least that far apart: when the claw is shorter
 * than its links, the rest line bows into an arc to one side, and a last pass pushes the neighbours apart.
 *
 * @param fractions where each point rests on the line from the anchor (0) to the tip (1), in order.
 */
class WilyCapsuleTentacleChain(private val fractions: FloatArray) {

    companion object {
        /** The spring of the joint next to the anchor and of the joint next to the tip, in radians per second. */
        const val SPRING_ROOT = 32f
        const val SPRING_TIP = 20f
        const val DAMPING_RATIO = 0.6f

        /** The whip crack: a sideways bump of this height (tiles) that takes this long to run from anchor to tip. */
        const val CRACK_AMPLITUDE = 0.4f
        const val CRACK_TRAVEL_TIME = 0.4f
        const val CRACK_WIDTH = 0.3f
        const val CRACK_DECAY = 0.35f

        /** The sway at level 1: each joint swings this far (tiles, at most) to each side in x over this period (s). */
        const val SWAY_AMPLITUDE = 0.25f
        const val SWAY_PERIOD = 1.2f

        private const val SUB_STEP = 1f / 240f
        private const val LINK_PASSES = 12
    }

    /** The moving state of a chain. */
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
    }

    val pointCount = fractions.size

    private val live = ChainState(pointCount)
    private val rest = Array<Vector2>(pointCount)
    private val direction = Vector2()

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
     * @param sway the scale of the sway, 0 (none) to 1.
     * @param stiffness scales every joint's spring: 1 for the calm body, below 1 for a body that trails its tip more.
     * @param minLinkLength the link floor in game px; 0 for none.
     * @param bowSide the side (1 or -1) that a claw shorter than its links bows to.
     * @param droop 1 for rest points on the straight line; above 1, a joint's height follows its fraction to this
     * power, so the body stays near the anchor's height and drops steeply to the tip.
     */
    fun update(
        delta: Float,
        anchor: Vector2,
        tip: Vector2,
        sway: Float,
        stiffness: Float,
        minLinkLength: Float,
        bowSide: Float,
        droop: Float
    ) {
        advance(
            state = live,
            delta = delta,
            anchor = anchor,
            tip = tip,
            sway = sway,
            stiffness = stiffness,
            minLinkLength = minLinkLength,
            bowSide = bowSide,
            droop = droop
        )
        live.points[0].set(anchor)
        live.points[pointCount - 1].set(tip)
        if (minLinkLength > 0f) keepLinks(points = live.points, minLinkLength = minLinkLength)
    }

    private fun advance(
        state: ChainState,
        delta: Float,
        anchor: Vector2,
        tip: Vector2,
        sway: Float,
        stiffness: Float,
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
                sway = sway,
                minLinkLength = minLinkLength,
                bowSide = bowSide,
                droop = droop
            )
            for (i in 1 until pointCount - 1) {
                val omega = MathUtils.lerp(SPRING_ROOT, SPRING_TIP, fractions[i]) * stiffness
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
        sway: Float,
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
        val swayX = sway * SWAY_AMPLITUDE * ConstVals.PPM * MathUtils.sin(MathUtils.PI2 * state.time / SWAY_PERIOD)

        for (i in 0 until pointCount) {
            val t = fractions[i]
            val envelope = MathUtils.sin(t * MathUtils.PI)
            var side = 0f
            if (crackFade > 0f) {
                val distance = (t - crackFront) / CRACK_WIDTH
                side += state.crackSide * CRACK_AMPLITUDE * crackFade * envelope * exp(-distance * distance)
            }
            side = side * ConstVals.PPM + bowSide * bowDepth * envelope
            rest[i].set(anchor).mulAdd(direction, t * length).add(perpX * side + swayX * envelope, perpY * side)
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
