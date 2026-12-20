package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals

/**
 * The points of one Wily capsule claw, from its anchor (index 0) to its tip (the last index), in game px. The owner
 * sets the anchor and the tip each frame; each point between them lies on the straight line from the anchor to the
 * tip, with no spring, so no joint trails, swings past or leaves the line on its own. Its place on the line is its
 * fraction of the line, or, in the spaced layout ([update]), a fixed distance back from the tip, and a blend of the
 * two. The slither ([SLITHER_AMPLITUDE]) moves the joints a little to the side of the line: a slow sine wave that runs
 * from the anchor to the tip, zero at both ends.
 *
 * A joint moves at most [JOINT_MAX_SPEED], faster than any move of the tip in phase 2, so the cap only smooths a tip
 * that jumps (the idle tip jumps where a keep-out box lets go of it, or where its drift stops): the joints follow it
 * in a few frames instead of in one.
 *
 * @param fractions where each point rests on the line from the anchor (0) to the tip (1), in order.
 */
class WilyCapsuleTentacleChain(private val fractions: FloatArray) {

    companion object {
        /** The slither at level 1: each joint moves at most this far (tiles) to the side of the line. */
        const val SLITHER_AMPLITUDE = 0.125f

        /** One slither wave takes this long (seconds) to pass a joint. */
        const val SLITHER_PERIOD = 2f

        /** The slither's wave length: this many waves fit on the line from the anchor to the tip. */
        const val SLITHER_WAVES = 0.5f

        /** A joint moves at most this fast (tiles per second): just above the hard lash's peak tip speed (22). */
        const val JOINT_MAX_SPEED = 24f
    }

    val pointCount = fractions.size

    private val points = Array<Vector2>(pointCount)
    private val direction = Vector2()
    private val goal = Vector2()
    private var time = 0f

    init {
        for (i in 0 until pointCount) points.add(Vector2())
    }

    fun point(index: Int, out: Vector2): Vector2 = out.set(points[index])

    /** Puts every point on the straight line from [anchor] to [tip], at its fraction. */
    fun reset(anchor: Vector2, tip: Vector2) {
        time = 0f
        for (i in 0 until pointCount) points[i].set(anchor).lerp(tip, fractions[i])
    }

    /**
     * @param slither the scale of the slither, 0 (none) to 1.
     * @param linkSpacing the spaced layout: each joint sits this far (game px) back from the next point toward the
     * tip, and a joint that would pass the anchor sits on it; 0 for none.
     * @param spacingWeight the blend from the fraction layout (0) to the spaced layout (1).
     */
    fun update(
        delta: Float,
        anchor: Vector2,
        tip: Vector2,
        slither: Float,
        linkSpacing: Float,
        spacingWeight: Float
    ) {
        time = (time + delta) % SLITHER_PERIOD
        direction.set(tip).sub(anchor)
        val length = direction.len()
        if (length > 0.0001f) direction.scl(1f / length) else direction.set(0f, -1f)
        val perpX = -direction.y
        val perpY = direction.x
        val last = pointCount - 1
        val wave = MathUtils.PI2 * time / SLITHER_PERIOD
        for (i in 1 until last) {
            val spaced = maxOf(0f, length - (last - i) * linkSpacing)
            val distance = MathUtils.lerp(fractions[i] * length, spaced, spacingWeight)
            val along = if (length > 0.0001f) distance / length else fractions[i]
            val side = slither * SLITHER_AMPLITUDE * ConstVals.PPM * MathUtils.sin(along * MathUtils.PI) *
                MathUtils.sin(wave - MathUtils.PI2 * SLITHER_WAVES * along)
            goal.set(anchor).mulAdd(direction, distance).add(perpX * side, perpY * side)
            val point = points[i]
            val gap = point.dst(goal)
            val maxStep = JOINT_MAX_SPEED * ConstVals.PPM * delta
            if (gap <= maxStep) point.set(goal) else point.lerp(goal, maxStep / gap)
        }
        points[0].set(anchor)
        points[last].set(tip)
    }
}
