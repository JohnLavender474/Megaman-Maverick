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
 * @param fractions where each point rests on the line from the anchor (0) to the tip (1), in order.
 */
class WilyCapsuleTentacleChain(private val fractions: FloatArray) {

    companion object {
        /** The spring of the joint next to the anchor and of the joint next to the tip, in radians per second. */
        const val SPRING_ROOT = 20f
        const val SPRING_TIP = 8f
        const val DAMPING_RATIO = 0.3f

        /** The writhe: a wave that runs from the anchor to the tip; amplitude in tiles at full writhe. */
        const val WRITHE_AMPLITUDE = 0.6f
        const val WRITHE_SPEED = 6f
        const val WRITHE_PHASE_STEP = 1.7f

        /** The whip crack: a sideways bump of this height (tiles) that takes this long to run from anchor to tip. */
        const val CRACK_AMPLITUDE = 1.25f
        const val CRACK_TRAVEL_TIME = 0.3f
        const val CRACK_WIDTH = 0.3f
        const val CRACK_DECAY = 0.35f

        private const val SUB_STEP = 1f / 240f
        private const val LINK_PASSES = 12
    }

    val pointCount = fractions.size

    private val points = Array<Vector2>(pointCount)
    private val velocities = Array<Vector2>(pointCount)
    private val rest = Array<Vector2>(pointCount)
    private val direction = Vector2()
    private var time = 0f
    private var crackTime = Float.MAX_VALUE
    private var crackSide = 1f

    init {
        for (i in 0 until pointCount) {
            points.add(Vector2())
            velocities.add(Vector2())
            rest.add(Vector2())
        }
    }

    fun point(index: Int, out: Vector2): Vector2 = out.set(points[index])

    /** Puts every point on the straight line from [anchor] to [tip], at rest. */
    fun reset(anchor: Vector2, tip: Vector2) {
        time = 0f
        crackTime = Float.MAX_VALUE
        for (i in 0 until pointCount) {
            points[i].set(anchor).lerp(tip, fractions[i])
            velocities[i].setZero()
        }
    }

    /** Starts a whip crack that bends the body to [side] (1 or -1, left of the line from the anchor to the tip). */
    fun crack(side: Float) {
        crackTime = 0f
        crackSide = side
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
        var left = delta
        while (left > 0f) {
            val step = minOf(left, SUB_STEP)
            left -= step
            time += step
            if (crackTime != Float.MAX_VALUE) crackTime += step
            updateRest(
                anchor = anchor,
                tip = tip,
                writhe = writhe,
                minLinkLength = minLinkLength,
                bowSide = bowSide,
                droop = droop
            )
            for (i in 1 until pointCount - 1) {
                val omega = MathUtils.lerp(SPRING_ROOT, SPRING_TIP, fractions[i])
                val point = points[i]
                val velocity = velocities[i]
                val ax = omega * omega * (rest[i].x - point.x) - 2f * DAMPING_RATIO * omega * velocity.x
                val ay = omega * omega * (rest[i].y - point.y) - 2f * DAMPING_RATIO * omega * velocity.y
                velocity.add(ax * step, ay * step)
                point.add(velocity.x * step, velocity.y * step)
            }
        }
        points[0].set(anchor)
        points[pointCount - 1].set(tip)
        if (minLinkLength > 0f) keepLinks(minLinkLength)
    }

    private fun updateRest(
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

        val crackFront = crackTime / CRACK_TRAVEL_TIME
        val crackFade = if (crackTime == Float.MAX_VALUE) 0f else exp(-crackTime / CRACK_DECAY)

        for (i in 0 until pointCount) {
            val t = fractions[i]
            val envelope = MathUtils.sin(t * MathUtils.PI)
            var side = writhe * WRITHE_AMPLITUDE * envelope *
                MathUtils.sin(time * WRITHE_SPEED - i * WRITHE_PHASE_STEP)
            if (crackFade > 0f) {
                val distance = (t - crackFront) / CRACK_WIDTH
                side += crackSide * CRACK_AMPLITUDE * crackFade * envelope * exp(-distance * distance)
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

    private fun keepLinks(minLinkLength: Float) {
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
