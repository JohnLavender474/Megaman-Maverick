package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom

/**
 * The path of a flying mosquito around a point: on each axis a slow wave and a fast one, with random speeds and
 * phases. The offset stays within the reach.
 */
class MosquitoFlight {

    companion object {
        private const val SLOW_SHARE = 0.7f
        private const val FAST_SHARE = 1f - SLOW_SHARE
        private const val SLOW_MIN_SPEED = 1.8f
        private const val SLOW_MAX_SPEED = 2.8f
        private const val FAST_MIN_SPEED = 5f
        private const val FAST_MAX_SPEED = 7f
    }

    private class Axis {

        private var reach = 0f
        private var slowSpeed = 0f
        private var slowPhase = 0f
        private var fastSpeed = 0f
        private var fastPhase = 0f

        fun reset(reach: Float, random: GameRandom) {
            this.reach = reach
            slowSpeed = random.nextFloat(SLOW_MIN_SPEED, SLOW_MAX_SPEED)
            slowPhase = random.nextFloat(0f, MathUtils.PI2)
            fastSpeed = random.nextFloat(FAST_MIN_SPEED, FAST_MAX_SPEED)
            fastPhase = random.nextFloat(0f, MathUtils.PI2)
        }

        fun offsetAt(time: Float) = reach * (SLOW_SHARE * MathUtils.sin(slowPhase + slowSpeed * time) +
            FAST_SHARE * MathUtils.sin(fastPhase + fastSpeed * time))
    }

    private val x = Axis()
    private val y = Axis()
    private var time = 0f

    fun reset(reach: Vector2, random: GameRandom) {
        time = 0f
        x.reset(
            reach = reach.x,
            random = random
        )
        y.reset(
            reach = reach.y,
            random = random
        )
    }

    fun update(delta: Float) {
        time += delta
    }

    fun getOffset(out: Vector2): Vector2 = out.set(x.offsetAt(time), y.offsetAt(time))
}
