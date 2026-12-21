package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_BRAKE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_EASE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_FLY_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_PULL_UP_MAX_UPWARD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_SPEED
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.HOMING_TURN_DEGREES_PER_SEC
import kotlin.math.cos
import kotlin.math.sin

/**
 * The yellow homing flight: the star flies at [HOMING_SPEED] tiles/s and turns its heading toward the target by at
 * most [HOMING_TURN_DEGREES_PER_SEC] (or the rate that the caller gives), so a late sidestep makes it overshoot and
 * curve back. Near the floor it pulls up at the full turn rate instead. After [HOMING_FLY_TIME] it brakes to a stop in
 * [HOMING_BRAKE_TIME], so the move never lasts longer than the two.
 */
class StarknerHoming {

    enum class StarknerHomingStage { FLY, BRAKE }

    val position = Vector2()
    /** The heading in degrees, counter-clockwise from the world's +x axis. */
    var heading = 0f
        private set
    var stage = StarknerHomingStage.FLY
        private set

    private var time = 0f

    fun begin(from: Vector2, target: Vector2) {
        position.set(from)
        heading = MathUtils.atan2(target.y - from.y, target.x - from.x) * MathUtils.radiansToDegrees
        stage = StarknerHomingStage.FLY
        time = 0f
    }

    /**
     * Turns toward [target] by at most [turnDegreesPerSec] and moves [position] one frame; returns true when the brake
     * ends. [upDegrees] is the world angle of the star's up; [nearFloor] is true when a block is below the star within
     * the pull-up height.
     */
    fun update(
        delta: Float,
        target: Vector2,
        upDegrees: Float,
        nearFloor: Boolean,
        turnDegreesPerSec: Float = HOMING_TURN_DEGREES_PER_SEC
    ): Boolean {
        time += delta
        if (stage == StarknerHomingStage.FLY && time >= HOMING_FLY_TIME) {
            stage = StarknerHomingStage.BRAKE
            time = 0f
        }
        val maxTurn = turnDegreesPerSec * delta
        val upward = MathUtils.cosDeg(heading - upDegrees)
        val turn = when {
            nearFloor && upward < HOMING_PULL_UP_MAX_UPWARD -> {
                val toUp = wrapDegrees(upDegrees - heading)
                if (toUp >= 0f) maxTurn else -maxTurn
            }
            else -> {
                val want = MathUtils.atan2(target.y - position.y, target.x - position.x) * MathUtils.radiansToDegrees
                MathUtils.clamp(wrapDegrees(want - heading), -maxTurn, maxTurn)
            }
        }
        heading = wrapDegrees(heading + turn)
        val speed = HOMING_SPEED * ConstVals.PPM * when (stage) {
            StarknerHomingStage.FLY -> Interpolation.smooth.apply(MathUtils.clamp(time / HOMING_EASE_TIME, 0f, 1f))
            StarknerHomingStage.BRAKE -> MathUtils.clamp(1f - time / HOMING_BRAKE_TIME, 0f, 1f)
        }
        val headingRadians = heading * MathUtils.degreesToRadians
        position.add(cos(headingRadians) * speed * delta, sin(headingRadians) * speed * delta)
        return stage == StarknerHomingStage.BRAKE && time >= HOMING_BRAKE_TIME
    }

    /** The direction index (16 directions) whose tip leads along the heading, in the frame of [upDegrees]. */
    fun directionIndex(upDegrees: Float) = starknerHeadingDirectionIndex(
        headingDegrees = heading,
        upDegrees = upDegrees
    )

    private fun wrapDegrees(degrees: Float): Float {
        var wrapped = degrees % 360f
        if (wrapped > 180f) wrapped -= 360f
        if (wrapped <= -180f) wrapped += 360f
        return wrapped
    }
}
