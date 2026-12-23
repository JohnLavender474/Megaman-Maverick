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
    const val MID_FRAME = 1
    const val LIT_FRAME = 2

    /** The vein pulse before each card: the light runs from the head out to the ports in this many seconds. */
    const val PULSE_DUR = 0.6f

    /** After the pulse the light runs out the same way, from the head to the ports; [PULSE_END] ends both. */
    private const val FADE_DUR = 0.25f
    const val PULSE_END = PULSE_DUR + FADE_DUR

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

    /** Each joint's place along its vein: 0 at the head. */
    private val JOINT_STEPS: IntArray = buildSteps()

    /** The step of the joint farthest from the head. */
    val MAX_STEP = (0 until JOINT_STEPS.size).maxOf { JOINT_STEPS[it] }

    /** The index of each vein's last joint, its port end: where the link spark plays as the vein plugs in. */
    val PORT_JOINTS: IntArray = buildPortJoints()

    /** Joint [index]'s place along its vein: 0 at the head. */
    fun jointStep(index: Int) = JOINT_STEPS[index]

    /** How much of the head's move joint [index] follows when the head leaves the dock: 1 at the head, 0 at a port. */
    fun stretchWeight(index: Int): Float {
        var port = 0
        while (PORT_JOINTS[port] < index) port++
        return 1f - JOINT_STEPS[index].toFloat() / JOINT_STEPS[PORT_JOINTS[port]]
    }

    /**
     * The frame of joint [index] at [time] seconds into the pulse: the front runs out from the head; a joint goes from
     * dim to mid as the front reaches it, and lit once the front has passed. The fade is the same front in reverse
     * order: lit, mid, dim. Before the pulse and after [PULSE_END], dim.
     */
    fun pulseFrame(index: Int, time: Float): Int {
        if (time < 0f || time >= PULSE_END) return DIM_FRAME
        val fades = time >= PULSE_DUR
        val front = (if (fades) (time - PULSE_DUR) / FADE_DUR else time / PULSE_DUR) * (MAX_STEP + 2)
        val step = JOINT_STEPS[index]
        return when {
            step < front - 1f -> if (fades) DIM_FRAME else LIT_FRAME
            step < front -> MID_FRAME
            else -> if (fades) LIT_FRAME else DIM_FRAME
        }
    }

    /** True while the reactor shines at its brightest at [time]: from the middle of the pulse to that of the fade. */
    fun reactorLit(time: Float) = time >= PULSE_DUR / 2f && time < PULSE_DUR + FADE_DUR / 2f

    private fun buildJoints(): IntArray {
        val joints = IntArray()
        for (mirror in listOf(false, true)) for (vein in LEFT_VEINS) {
            val points = if (mirror) mirrored(vein) else vein
            addJoints(points, joints)
        }
        return joints
    }

    private fun buildSteps(): IntArray {
        val steps = IntArray()
        val joints = IntArray()
        for (mirror in listOf(false, true)) for (vein in LEFT_VEINS) {
            joints.clear()
            addJoints(if (mirror) mirrored(vein) else vein, joints)
            for (step in 0 until joints.size / 2) steps.add(step)
        }
        return steps
    }

    private fun buildPortJoints(): IntArray {
        val ports = IntArray()
        for (i in 0 until JOINT_STEPS.size)
            if (i == JOINT_STEPS.size - 1 || JOINT_STEPS[i + 1] == 0) ports.add(i)
        return ports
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
