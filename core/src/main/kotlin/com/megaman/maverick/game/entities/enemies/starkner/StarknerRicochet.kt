package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RICOCHET_BOUNCES
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RICOCHET_BRAKE_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RICOCHET_LAUNCH_DEGREES
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RICOCHET_MAX_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RICOCHET_SPEED

/**
 * The yellow ricochet: the star shoots off on a diagonal toward the target's side and flies straight at
 * [RICOCHET_SPEED] tiles/s, through blocks. Each camera edge that it flies into reflects it ([bounce]). After
 * [RICOCHET_BOUNCES] bounces or [RICOCHET_MAX_TIME] it brakes to a stop in [RICOCHET_BRAKE_TIME], still bouncing.
 */
class StarknerRicochet {

    enum class StarknerRicochetStage { FLY, BRAKE }

    val position = Vector2()
    val direction = Vector2()
    var bounces = 0
        private set
    var stage = StarknerRicochetStage.FLY
        private set
    var speed = 0f
        private set

    private var time = 0f

    /** Starts the flight from [from] along [launch], a unit diagonal from [starknerRicochetLaunch]. */
    fun begin(from: Vector2, launch: Vector2) {
        position.set(from)
        stage = StarknerRicochetStage.FLY
        bounces = 0
        time = 0f
        speed = RICOCHET_SPEED * ConstVals.PPM
        direction.set(launch)
    }

    /** Moves [position] one frame, and returns true when the brake ends. */
    fun update(delta: Float): Boolean {
        time += delta
        when (stage) {
            StarknerRicochetStage.FLY -> if (bounces >= RICOCHET_BOUNCES || time >= RICOCHET_MAX_TIME) {
                stage = StarknerRicochetStage.BRAKE
                time = 0f
            }
            StarknerRicochetStage.BRAKE -> speed = RICOCHET_SPEED * ConstVals.PPM *
                MathUtils.clamp(1f - time / RICOCHET_BRAKE_TIME, 0f, 1f)
        }
        position.mulAdd(direction, speed * delta)
        return stage == StarknerRicochetStage.BRAKE && time >= RICOCHET_BRAKE_TIME
    }

    /**
     * Reflects the flight on a camera edge with the outward normal ([normalX], [normalY]), one of the 4 axis units.
     * Returns false, and changes nothing, when the star already flies away from that face. A bounce in the brake is
     * not counted.
     */
    fun bounce(normalX: Float, normalY: Float): Boolean {
        if (direction.x * normalX + direction.y * normalY >= 0f) return false
        if (normalX != 0f) direction.x = -direction.x else direction.y = -direction.y
        if (stage == StarknerRicochetStage.FLY) bounces++
        return true
    }
}

/** Puts in [out] the unit direction of the launch from [from]: the diagonal toward [target]'s side. */
fun starknerRicochetLaunch(from: Vector2, target: Vector2, out: Vector2): Vector2 {
    val signX = if (target.x >= from.x) 1f else -1f
    val signY = if (target.y > from.y) 1f else -1f
    return out.set(
        signX * MathUtils.cosDeg(RICOCHET_LAUNCH_DEGREES),
        signY * MathUtils.sinDeg(RICOCHET_LAUNCH_DEGREES)
    )
}
