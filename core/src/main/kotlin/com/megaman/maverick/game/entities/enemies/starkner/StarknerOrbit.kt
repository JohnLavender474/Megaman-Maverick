package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_END_RADIUS
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_ENTER_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_FLASH_DUR
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_FLASH_START
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_LUNGE_OVERSHOOT
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_LUNGE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_SPIN_RATIO
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_START_RADIUS
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_STOP_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_TIGHTEN_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_TURNS_PER_SEC
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.ORBIT_TURN_SPEEDUP

/**
 * The blue orbit: the star circles the center clockwise, first out or in to [ORBIT_START_RADIUS] tiles, then tighter
 * to [ORBIT_END_RADIUS] tiles, spinning through the 16 directions. It stops, flashes once, and lunges in a straight
 * line through the center's spot at the lunge start, on for [ORBIT_LUNGE_OVERSHOOT] tiles past it.
 */
class StarknerOrbit {

    enum class StarknerOrbitStage { CIRCLE, STOP, LUNGE }

    val position = Vector2()
    var directionIndex = 0
        private set
    var stage = StarknerOrbitStage.CIRCLE
        private set
    val flashing: Boolean
        get() = stage == StarknerOrbitStage.STOP && time >= ORBIT_FLASH_START && time < ORBIT_FLASH_START + ORBIT_FLASH_DUR

    private val lungeStart = Vector2()
    private val lungeDirection = Vector2()
    private var lungeDistance = 0f
    private var startRadius = 0f
    private var angle = 0f
    private var spinDegrees = 0f
    private var time = 0f

    fun begin(from: Vector2, center: Vector2) {
        stage = StarknerOrbitStage.CIRCLE
        time = 0f
        spinDegrees = 0f
        directionIndex = 0
        position.set(from)
        startRadius = from.dst(center)
        angle = if (startRadius > 0f) MathUtils.atan2(from.y - center.y, from.x - center.x) else 0f
    }

    /** Moves [position] one frame around [center], and returns true when the lunge ends. */
    fun update(delta: Float, center: Vector2): Boolean {
        time += delta
        when (stage) {
            StarknerOrbitStage.CIRCLE -> {
                val tighten = smoothRatio(time - ORBIT_ENTER_TIME, ORBIT_TIGHTEN_TIME)
                val turnSpeed = MathUtils.PI2 * ORBIT_TURNS_PER_SEC * (1f + ORBIT_TURN_SPEEDUP * tighten)
                angle -= turnSpeed * delta
                spinDegrees -= turnSpeed * MathUtils.radiansToDegrees * ORBIT_SPIN_RATIO * delta
                directionIndex = starknerDirectionIndex(spinDegrees)
                val radius = radiusAt(time)
                position.set(center).add(radius * MathUtils.cos(angle), radius * MathUtils.sin(angle))
                if (time >= ORBIT_ENTER_TIME + ORBIT_TIGHTEN_TIME) {
                    stage = StarknerOrbitStage.STOP
                    time = 0f
                }
            }
            StarknerOrbitStage.STOP -> if (time >= ORBIT_STOP_TIME) {
                stage = StarknerOrbitStage.LUNGE
                time = 0f
                lungeStart.set(position)
                lungeDirection.set(center).sub(position)
                val distance = lungeDirection.len()
                if (distance > 0f) lungeDirection.scl(1f / distance) else lungeDirection.set(1f, 0f)
                lungeDistance = distance + ORBIT_LUNGE_OVERSHOOT * ConstVals.PPM
            }
            StarknerOrbitStage.LUNGE -> {
                val progress = smoothRatio(time, ORBIT_LUNGE_TIME)
                position.set(lungeStart).mulAdd(lungeDirection, lungeDistance * progress)
                return time >= ORBIT_LUNGE_TIME
            }
        }
        return false
    }

    private fun radiusAt(time: Float) = when {
        time < ORBIT_ENTER_TIME -> MathUtils.lerp(
            startRadius,
            ORBIT_START_RADIUS * ConstVals.PPM,
            smoothRatio(time, ORBIT_ENTER_TIME)
        )
        else -> MathUtils.lerp(
            ORBIT_START_RADIUS * ConstVals.PPM,
            ORBIT_END_RADIUS * ConstVals.PPM,
            smoothRatio(time - ORBIT_ENTER_TIME, ORBIT_TIGHTEN_TIME)
        )
    }

    private fun smoothRatio(time: Float, duration: Float) =
        Interpolation.smooth.apply(MathUtils.clamp(time / duration, 0f, 1f))
}
