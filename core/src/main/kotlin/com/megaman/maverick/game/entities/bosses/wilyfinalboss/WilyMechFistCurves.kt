package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import kotlin.math.exp

/**
 * How a phase 3 fist moves over time, in seconds and art px. Every curve but [follow] is a function of the time in the
 * state, not a step per frame, so it is the same at each frame rate, and each one starts and ends at rest, so that a
 * state change is no jump. Only a hit on a wall or the ground stops a fist at once.
 */
object WilyMechFistCurves {

    /** The hover of a fist that rests or waits: it grows from 0, so that it takes over from any arrival. */
    private const val HOVER_ART_PX = 1.5f
    private const val HOVER_PERIOD = 2.2f
    private const val HOVER_EASE_DUR = 0.6f

    /** The wind-up at the end of each hold: the fist pulls back from its course, and waits there for the launch. */
    const val PULL_BACK_ART_PX = 8f
    private const val PULL_BACK_START = 0.3f
    private const val PULL_BACK_DUR = 0.25f

    /**
     * The wind-up of a dive goes farther and starts sooner: the fist waits knuckles 45 degrees down at every dive, so
     * the slant of the pull-back shows the course.
     */
    private const val DIVE_PULL_BACK_ART_PX = 20f
    private const val DIVE_PULL_BACK_START = 0.5f
    private const val DIVE_PULL_BACK_DUR = 0.4f

    /** How far a fist draws back before a move that is no attack: this far, or this share of a short move. */
    private const val DRAW_BACK_ART_PX = 8f
    private const val DRAW_BACK_MAX_SHARE = 0.25f

    /** The share of the draw-back's time in which the fist gets there; it waits there for the rest. */
    private const val DRAW_BACK_MOVE_SHARE = 0.8f

    /** The rocket catches this many seconds before the launch: the red jet shows. */
    const val IGNITE_LEAD = 0.1f

    /** A launched fist goes from rest to its top speed in this many seconds. */
    private const val LAUNCH_RAMP_DUR = 0.15f

    /** A fist that hits a wall or the ground goes this much deeper, and springs back to its stuck place. */
    private const val IMPACT_ART_PX = 3f
    private const val IMPACT_DUR = 0.12f

    /** A return speeds up, cruises and slows down; the slow start leaves time to get out of its way. */
    private const val RETURN_SPEED_UP_DUR = 0.5f
    private const val RETURN_SLOW_DOWN_DUR = 0.35f

    fun hover(time: Float) = HOVER_ART_PX * smooth(time / HOVER_EASE_DUR) *
        MathUtils.sin(MathUtils.PI2 * time / HOVER_PERIOD)

    /** How far the fist is pulled back, [timeLeft] seconds before the launch, or before that of a dive ([dives]). */
    fun pullBack(timeLeft: Float, dives: Boolean) =
        if (dives) DIVE_PULL_BACK_ART_PX * smooth((DIVE_PULL_BACK_START - timeLeft) / DIVE_PULL_BACK_DUR)
        else PULL_BACK_ART_PX * smooth((PULL_BACK_START - timeLeft) / PULL_BACK_DUR)

    /** How far a fist draws back before a move over [distance] art px that is no attack. */
    fun drawBackLength(distance: Float) = minOf(DRAW_BACK_ART_PX, DRAW_BACK_MAX_SHARE * distance)

    /** How much of its draw-back a fist has done after [time] of [duration], 0 to 1. */
    fun drawBackRatio(time: Float, duration: Float) = smooth(time / (DRAW_BACK_MOVE_SHARE * duration))

    /** The way that a launched fist has flown after [time], for its [topSpeed] in art px per second. */
    fun launchDistance(time: Float, topSpeed: Float) =
        if (time < LAUNCH_RAMP_DUR) topSpeed * time * time / (2f * LAUNCH_RAMP_DUR)
        else topSpeed * (time - LAUNCH_RAMP_DUR / 2f)

    /** How much deeper than its stuck place the fist is, [time] after the hit. */
    fun impactDepth(time: Float) =
        if (time >= IMPACT_DUR) 0f else IMPACT_ART_PX * MathUtils.sin(MathUtils.PI * time / IMPACT_DUR)

    /** The seconds of a return over [length] art px that cruises at [speed]. */
    fun returnDuration(length: Float, speed: Float) =
        length / returnCruise(
            length = length,
            speed = speed
        ) + (RETURN_SPEED_UP_DUR + RETURN_SLOW_DOWN_DUR) / 2f

    /** The way that a return over [length] art px has gone after [time]. */
    fun returnDistance(time: Float, length: Float, speed: Float): Float {
        val cruise = returnCruise(
            length = length,
            speed = speed
        )
        val left = returnDuration(
            length = length,
            speed = speed
        ) - time
        return when {
            left <= 0f -> length
            left < RETURN_SLOW_DOWN_DUR -> length - cruise * left * left / (2f * RETURN_SLOW_DOWN_DUR)
            time < RETURN_SPEED_UP_DUR -> cruise * time * time / (2f * RETURN_SPEED_UP_DUR)
            else -> cruise * (time - RETURN_SPEED_UP_DUR / 2f)
        }
    }

    /**
     * Moves [position] and its [velocity] toward ([targetX], [targetY]) as a critically damped spring of [rate] (per
     * second), at most at [maxSpeed] (art px per second): it starts and stops softly and never goes past a target that
     * holds still.
     */
    fun follow(
        position: Vector2,
        velocity: Vector2,
        targetX: Float,
        targetY: Float,
        rate: Float,
        maxSpeed: Float,
        delta: Float
    ) {
        var offsetX = position.x - targetX
        var offsetY = position.y - targetY
        val distance = Vector2.len(offsetX, offsetY)
        val maxDistance = 2f * maxSpeed / rate
        if (distance > maxDistance) {
            offsetX *= maxDistance / distance
            offsetY *= maxDistance / distance
        }
        val decay = exp(-rate * delta)
        val stepX = (velocity.x + rate * offsetX) * delta
        val stepY = (velocity.y + rate * offsetY) * delta
        position.add((offsetX + stepX) * decay - offsetX, (offsetY + stepY) * decay - offsetY)
        velocity.set((velocity.x - rate * stepX) * decay, (velocity.y - rate * stepY) * decay)
    }

    private fun returnCruise(length: Float, speed: Float) =
        minOf(speed, 2f * length / (RETURN_SPEED_UP_DUR + RETURN_SLOW_DOWN_DUR))

    private fun smooth(ratio: Float) = Interpolation.smooth.apply(ratio.coerceIn(0f, 1f))
}
