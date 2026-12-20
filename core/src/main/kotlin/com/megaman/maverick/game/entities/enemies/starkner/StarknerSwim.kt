package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_AMPLITUDE
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_END_DISTANCE
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_MAX_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_MIN_LENGTH
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_ROCK_THRESHOLD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_SPEED
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_SPEED_DIP
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SWIM_STROKE_LENGTH
import kotlin.math.max
import kotlin.math.min

/**
 * The blue swim: a sine wave around the straight line from the start to a point [SWIM_END_DISTANCE] tiles short of
 * the target. The wave's amplitude is 0 at both ends, the speed rises and falls with each stroke, and the facing rocks
 * between -22.5°, 0° and +22.5° with each stroke.
 */
class StarknerSwim {

    val position = Vector2()
    var directionIndex = 0
        private set

    private val start = Vector2()
    private val along = Vector2()
    private val normal = Vector2()
    private var length = 0f
    private var duration = 0f
    private var strokes = 1
    private var time = 0f
    private var hasPath = false

    fun begin(from: Vector2, target: Vector2) {
        start.set(from)
        position.set(from)
        time = 0f
        directionIndex = 0
        length = from.dst(target) - SWIM_END_DISTANCE * ConstVals.PPM
        hasPath = length >= SWIM_MIN_LENGTH * ConstVals.PPM
        if (!hasPath) return
        along.set(target).sub(from).nor()
        normal.set(-along.y, along.x)
        strokes = max(1, MathUtils.round(length / (SWIM_STROKE_LENGTH * ConstVals.PPM)))
        duration = length / (SWIM_SPEED * ConstVals.PPM)
    }

    /** Moves [position] one frame along the path, and returns true at the path's end or after [SWIM_MAX_TIME]. */
    fun update(delta: Float): Boolean {
        if (!hasPath) return true
        time += delta
        val tau = min(time / duration, 1f)
        val strokeAngle = MathUtils.PI2 * strokes
        val progress = tau - SWIM_SPEED_DIP * MathUtils.sin(strokeAngle * tau) / strokeAngle
        val sway = SWIM_AMPLITUDE * ConstVals.PPM *
            MathUtils.sin(MathUtils.PI * progress) *
            MathUtils.sin(MathUtils.PI * strokes * progress)
        position.set(start).mulAdd(along, length * progress).mulAdd(normal, sway)
        val rock = MathUtils.sin(strokeAngle * tau)
        directionIndex = when {
            rock > SWIM_ROCK_THRESHOLD -> 1
            rock < -SWIM_ROCK_THRESHOLD -> STARKNER_DIRECTIONS - 1
            else -> 0
        }
        return tau >= 1f || time >= SWIM_MAX_TIME
    }
}
