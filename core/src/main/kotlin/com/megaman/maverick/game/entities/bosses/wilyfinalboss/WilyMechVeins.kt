package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.IntArray

/**
 * The 4 veins of the phase 3 mech (2 to the chest ports, 2 to the shoulders) from the docked head, as joint centers in
 * art px of the standing mech ([WilyMechPose]). Each vein is a curve from the head through a bend point to its port,
 * with a joint every [JOINT_SPACING] art px; the right veins mirror the left ones.
 */
object WilyMechVeins {

    const val JOINT_REGION = "phase_3/mech/vein/joint"
    const val JOINT_CELL_SIZE = 16
    const val JOINT_FRAMES = 3
    const val DIM_FRAME = 0

    /** Art px between two joints along a vein. */
    const val JOINT_SPACING = 9f

    private const val CURVE_SAMPLES = 200

    /** The left veins: head end, bend point, port end (x, y in art px). */
    private val LEFT_VEINS = arrayOf(
        intArrayOf(104, 86, 90, 92, 88, 120),
        intArrayOf(104, 84, 86, 66, 64, 84)
    )

    /** The joint centers of all veins, x and y in turn, the left veins then the mirrored right ones. */
    val JOINTS: IntArray = buildJoints()

    val JOINT_COUNT = JOINTS.size / 2

    private fun buildJoints(): IntArray {
        val joints = IntArray()
        for (mirror in listOf(false, true)) for (vein in LEFT_VEINS) {
            val points = if (mirror) mirrored(vein) else vein
            addJoints(points, joints)
        }
        return joints
    }

    private fun mirrored(vein: kotlin.IntArray) = kotlin.IntArray(vein.size) { i ->
        if (i % 2 == 0) WilyMechPose.BODY_CELL_WIDTH - vein[i] else vein[i]
    }

    /** A quadratic curve that passes through the bend point at its middle, sampled every [JOINT_SPACING] px. */
    private fun addJoints(vein: kotlin.IntArray, out: IntArray) {
        val x0 = vein[0].toFloat()
        val y0 = vein[1].toFloat()
        val x2 = vein[4].toFloat()
        val y2 = vein[5].toFloat()
        val cx = 2f * vein[2] - (x0 + x2) / 2f
        val cy = 2f * vein[3] - (y0 + y2) / 2f
        var nextJointAt = 0f
        var travelled = 0f
        var prevX = x0
        var prevY = y0
        for (i in 0..CURVE_SAMPLES) {
            val t = i.toFloat() / CURVE_SAMPLES
            val u = 1f - t
            val x = u * u * x0 + 2f * u * t * cx + t * t * x2
            val y = u * u * y0 + 2f * u * t * cy + t * t * y2
            travelled += Math.hypot((x - prevX).toDouble(), (y - prevY).toDouble()).toFloat()
            prevX = x
            prevY = y
            if (travelled + 1e-3f >= nextJointAt) {
                out.add(MathUtils.round(x))
                out.add(MathUtils.round(y))
                nextJointAt += JOINT_SPACING
            }
        }
    }
}
