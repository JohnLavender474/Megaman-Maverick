package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.ConstVals

/**
 * The idle drift of a hanging Wily capsule claw (its rambling): three sines per axis, of [AMPLITUDES_X] and
 * [AMPLITUDES_Y] (tiles) and [PERIODS_X] and [PERIODS_Y] (seconds), with phases and a period scale that each claw
 * rolls at spawn ([roll]), so the two claws drift out of sync. The sum stays within 1.15 tiles in x and 0.85 in y of
 * the pose and moves at most about 1.3 tiles per second, about 0.45 on average: smooth and unhurried, with no lunge.
 */
class WilyCapsuleClawDrift {

    companion object {
        val AMPLITUDES_X = floatArrayOf(0.6f, 0.35f, 0.2f)
        val AMPLITUDES_Y = floatArrayOf(0.45f, 0.25f, 0.15f)
        val PERIODS_X = floatArrayOf(11.3f, 6.7f, 3.9f)
        val PERIODS_Y = floatArrayOf(9.1f, 5.3f, 3.1f)
        const val PERIOD_SCALE_MIN = 0.9f
        const val PERIOD_SCALE_MAX = 1.1f
    }

    private val phasesX = FloatArray(AMPLITUDES_X.size)
    private val phasesY = FloatArray(AMPLITUDES_Y.size)
    private var periodScale = 1f

    /** Rolls new phases and a new period scale. */
    fun roll(random: GameRandom) {
        for (i in phasesX.indices) phasesX[i] = random.nextFloat(
            min = 0f,
            max = MathUtils.PI2
        )
        for (i in phasesY.indices) phasesY[i] = random.nextFloat(
            min = 0f,
            max = MathUtils.PI2
        )
        periodScale = random.nextFloat(
            min = PERIOD_SCALE_MIN,
            max = PERIOD_SCALE_MAX
        )
    }

    /** The drift (game px) at [time] (seconds). */
    fun offset(time: Float, out: Vector2): Vector2 {
        out.setZero()
        for (i in phasesX.indices) out.x += AMPLITUDES_X[i] *
            MathUtils.sin(MathUtils.PI2 * time / (PERIODS_X[i] * periodScale) + phasesX[i])
        for (i in phasesY.indices) out.y += AMPLITUDES_Y[i] *
            MathUtils.sin(MathUtils.PI2 * time / (PERIODS_Y[i] * periodScale) + phasesY[i])
        return out.scl(ConstVals.PPM.toFloat())
    }
}
