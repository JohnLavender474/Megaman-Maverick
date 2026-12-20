package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils

const val STARKNER_DIRECTIONS = 16
const val STARKNER_DIRECTION_DEGREES = 360f / STARKNER_DIRECTIONS

/**
 * How to draw one of the 16 directions of the star from its 3 drawn angle frames, with no free rotation: draw angle
 * frame [frame] (0°, 22.5° or 45°, counter-clockwise tilts), flip it on x when [flipX], then turn it by [rotation]
 * degrees, always a multiple of 90.
 */
class StarknerTurnFrame {
    var frame = 0
    var flipX = false
    var rotation = 0f
}

/** Direction `i` is a counter-clockwise tilt of `i * 22.5` degrees; any int maps into `0 until 16`. */
fun starknerTurnFrame(directionIndex: Int, out: StarknerTurnFrame): StarknerTurnFrame {
    val index = Math.floorMod(directionIndex, STARKNER_DIRECTIONS)
    val quarter = index / 4
    val step = index % 4
    when (step) {
        3 -> {
            out.frame = 1
            out.flipX = true
            out.rotation = (quarter + 1) * 90f
        }
        else -> {
            out.frame = step
            out.flipX = false
            out.rotation = quarter * 90f
        }
    }
    return out
}

fun starknerDirectionIndex(degrees: Float) =
    Math.floorMod(MathUtils.floor(degrees / STARKNER_DIRECTION_DEGREES), STARKNER_DIRECTIONS)

/** The direction index whose tip leads along [headingDegrees], for a star whose up is the world angle [upDegrees]. */
fun starknerHeadingDirectionIndex(headingDegrees: Float, upDegrees: Float) = Math.floorMod(
    MathUtils.round((headingDegrees - upDegrees) / STARKNER_DIRECTION_DEGREES),
    STARKNER_DIRECTIONS
)
