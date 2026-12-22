package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_APPEAR_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_BRAKE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_DASH_ACCEL_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_DASH_MAX_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_DASH_OVERSHOOT
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_DASH_SPEED
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_GONE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_HOLD_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_SHRINK_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_SPARK_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.TWINKLE_STEPS_PER_SEC

/**
 * The yellow twinkle: the star sparkles, shrinks to a dot and is gone; it reappears at the spot that
 * [chooseReappearSpot] gives, grows back, holds a beat, then dashes straight through the target's spot at the dash
 * start, on for [TWINKLE_DASH_OVERSHOOT] tiles past it, and brakes. It flies through blocks; the camera edge in the
 * dash or the brake ends the move ([hitEdge]).
 */
class StarknerTwinkle(private val chooseReappearSpot: (out: Vector2) -> Unit) {

    enum class StarknerTwinkleStage { SPARK, SHRINK, GONE, APPEAR, HOLD, DASH, BRAKE }

    val position = Vector2()
    val dashDirection = Vector2()
    var stage = StarknerTwinkleStage.SPARK
        private set
    var stageTime = 0f
        private set
    /** The step of the current stage, counted at the mock-up's [TWINKLE_STEPS_PER_SEC]. */
    val stageStep: Int
        get() = MathUtils.floor(stageTime * TWINKLE_STEPS_PER_SEC)
    val intangible: Boolean
        get() = stage == StarknerTwinkleStage.SHRINK ||
            stage == StarknerTwinkleStage.GONE ||
            stage == StarknerTwinkleStage.APPEAR
    val dashing: Boolean
        get() = stage == StarknerTwinkleStage.DASH || stage == StarknerTwinkleStage.BRAKE

    private var speed = 0f
    private var brakeStartSpeed = 0f
    private var dashLength = 0f
    private var dashTravelled = 0f
    private var stoppedByEdge = false

    fun begin(from: Vector2) {
        position.set(from)
        dashDirection.set(1f, 0f)
        speed = 0f
        stoppedByEdge = false
        enter(StarknerTwinkleStage.SPARK)
    }

    /** Runs one frame against the live [target], and returns true when the move ends. */
    fun update(delta: Float, target: Vector2): Boolean {
        if (stoppedByEdge) return true
        stageTime += delta
        when (stage) {
            StarknerTwinkleStage.SPARK -> if (stageTime >= TWINKLE_SPARK_TIME) enter(StarknerTwinkleStage.SHRINK)
            StarknerTwinkleStage.SHRINK -> if (stageTime >= TWINKLE_SHRINK_TIME) enter(StarknerTwinkleStage.GONE)
            StarknerTwinkleStage.GONE -> if (stageTime >= TWINKLE_GONE_TIME) {
                chooseReappearSpot(position)
                enter(StarknerTwinkleStage.APPEAR)
            }
            StarknerTwinkleStage.APPEAR -> if (stageTime >= TWINKLE_APPEAR_TIME) enter(StarknerTwinkleStage.HOLD)
            StarknerTwinkleStage.HOLD -> {
                dashDirection.set(target).sub(position)
                if (stageTime >= TWINKLE_HOLD_TIME) startDash(target)
            }
            StarknerTwinkleStage.DASH -> {
                speed = TWINKLE_DASH_SPEED * ConstVals.PPM * MathUtils.clamp(stageTime / TWINKLE_DASH_ACCEL_TIME, 0f, 1f)
                position.mulAdd(dashDirection, speed * delta)
                dashTravelled += speed * delta
                if (dashTravelled >= dashLength || stageTime >= TWINKLE_DASH_MAX_TIME) {
                    brakeStartSpeed = speed
                    enter(StarknerTwinkleStage.BRAKE)
                }
            }
            StarknerTwinkleStage.BRAKE -> {
                speed = brakeStartSpeed * MathUtils.clamp(1f - stageTime / TWINKLE_BRAKE_TIME, 0f, 1f)
                position.mulAdd(dashDirection, speed * delta)
                return stageTime >= TWINKLE_BRAKE_TIME
            }
        }
        return false
    }

    /** Ends the move when the star is [dashing]; the edge in the other stages changes nothing. */
    fun hitEdge() {
        if (dashing) stoppedByEdge = true
    }

    private fun startDash(target: Vector2) {
        dashDirection.set(target).sub(position)
        val distance = dashDirection.len()
        if (distance > 0f) dashDirection.scl(1f / distance) else dashDirection.set(1f, 0f)
        dashLength = distance + TWINKLE_DASH_OVERSHOOT * ConstVals.PPM
        dashTravelled = 0f
        enter(StarknerTwinkleStage.DASH)
    }

    private fun enter(next: StarknerTwinkleStage) {
        stage = next
        stageTime = 0f
    }
}
