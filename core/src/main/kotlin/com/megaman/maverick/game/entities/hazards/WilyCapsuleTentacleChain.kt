package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals

/**
 * The points of one Wily capsule claw, from its anchor (index 0) to its tip (the last index), in game px. The owner
 * sets the anchor and the tip each frame; the points between them sit evenly spaced on the straight line from the
 * anchor to the drawn tip, with no spring, so every link has the same length in every move (owner, 2026-12-20, round
 * 5: the joints by the capsule bunched up while the outer ones were far apart). The slither ([SLITHER_AMPLITUDE])
 * moves the joints a little to the side of the line: a slow sine wave that runs from the anchor to the tip, zero at
 * both ends; it never moves a joint along the line.
 *
 * The drawn tip follows the tip at most [JOINT_MAX_SPEED], faster than any move of the tip in phase 2, so the cap only
 * smooths a tip that jumps (the idle tip jumps where a keep-out box lets go of it, or where its drift stops): the
 * whole body follows it in a few frames, still evenly spaced, instead of in one.
 */
class WilyCapsuleTentacleChain(val pointCount: Int) {

    companion object {
        /** The slither at level 1: each joint moves at most this far (tiles) to the side of the line. */
        const val SLITHER_AMPLITUDE = 0.125f

        /** One slither wave takes this long (seconds) to pass a joint. */
        const val SLITHER_PERIOD = 2f

        /** The slither's wave length: this many waves fit on the line from the anchor to the tip. */
        const val SLITHER_WAVES = 0.5f

        /** The drawn tip moves at most this fast (tiles per second): just above the hard lash's peak tip speed (22). */
        const val JOINT_MAX_SPEED = 24f
    }

    private val points = Array<Vector2>(pointCount)
    private val drawnTip = Vector2()
    private val direction = Vector2()
    private var time = 0f

    init {
        for (i in 0 until pointCount) points.add(Vector2())
    }

    fun point(index: Int, out: Vector2): Vector2 = out.set(points[index])

    /** Puts every point evenly on the straight line from [anchor] to [tip]. */
    fun reset(anchor: Vector2, tip: Vector2) {
        time = 0f
        drawnTip.set(tip)
        val last = pointCount - 1
        for (i in 0 until pointCount) points[i].set(anchor).lerp(tip, i.toFloat() / last)
    }

    /** @param slither the scale of the slither, 0 (none) to 1. */
    fun update(delta: Float, anchor: Vector2, tip: Vector2, slither: Float) {
        time = (time + delta) % SLITHER_PERIOD
        val tipGap = drawnTip.dst(tip)
        val maxStep = JOINT_MAX_SPEED * ConstVals.PPM * delta
        if (tipGap <= maxStep) drawnTip.set(tip) else drawnTip.lerp(tip, maxStep / tipGap)
        direction.set(drawnTip).sub(anchor)
        val length = direction.len()
        if (length > 0.0001f) direction.scl(1f / length) else direction.set(0f, -1f)
        val perpX = -direction.y
        val perpY = direction.x
        val last = pointCount - 1
        val wave = MathUtils.PI2 * time / SLITHER_PERIOD
        for (i in 1 until last) {
            val along = i.toFloat() / last
            val side = slither * SLITHER_AMPLITUDE * ConstVals.PPM * MathUtils.sin(along * MathUtils.PI) *
                MathUtils.sin(wave - MathUtils.PI2 * SLITHER_WAVES * along)
            points[i].set(anchor).mulAdd(direction, along * length).add(perpX * side, perpY * side)
        }
        points[0].set(anchor)
        points[last].set(drawnTip)
    }
}
