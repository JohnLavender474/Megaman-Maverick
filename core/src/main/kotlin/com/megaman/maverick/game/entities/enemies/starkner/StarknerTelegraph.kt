package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_FLASH_DUR
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_FLASH_START
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_REST_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_REST_LEAN
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_SQUASH_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_SQUASH_FAR_LEAN
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_SQUASH_NEAR_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_SQUASH_NEAR_LEAN
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.BLUE_STRETCH_LEAN
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.FADE_BLINK_STEP
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.FADE_BLINK_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_FASTEST_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_FAST_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_FAST_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_SLOW_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_SLOW_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_RING_FRAMES
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_TELEGRAPH_DUR
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_VIBRATE
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_VIBRATE_STEP
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_BLINK_DUR
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_BLINK_STARTS
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_GLINT_FRAMES
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_GLINT_NEAR
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_GLINT_SPREAD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_GLINT_SPREAD_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.YELLOW_TELEGRAPH_DUR

enum class StarknerBlueTelegraphPose { SQUASH, REST, STRETCH, FLASH }

fun starknerBlueTelegraphPose(time: Float) = when {
    time < BLUE_SQUASH_END -> StarknerBlueTelegraphPose.SQUASH
    time < BLUE_REST_END -> StarknerBlueTelegraphPose.REST
    time >= BLUE_FLASH_START && time < BLUE_FLASH_START + BLUE_FLASH_DUR -> StarknerBlueTelegraphPose.FLASH
    else -> StarknerBlueTelegraphPose.STRETCH
}

/** The lean of the blue wind-up in NES px along the axis to the target: below 0 is away from it. */
fun starknerBlueTelegraphLean(time: Float) = when (starknerBlueTelegraphPose(time)) {
    StarknerBlueTelegraphPose.SQUASH -> if (time < BLUE_SQUASH_NEAR_END) BLUE_SQUASH_NEAR_LEAN else BLUE_SQUASH_FAR_LEAN
    StarknerBlueTelegraphPose.REST -> BLUE_REST_LEAN
    StarknerBlueTelegraphPose.STRETCH, StarknerBlueTelegraphPose.FLASH -> BLUE_STRETCH_LEAN
}

fun starknerYellowGlintFrame(time: Float): Int {
    val slot = (time / YELLOW_TELEGRAPH_DUR * YELLOW_GLINT_FRAMES.size).toInt()
    return YELLOW_GLINT_FRAMES[MathUtils.clamp(slot, 0, YELLOW_GLINT_FRAMES.size - 1)]
}

/** The distance in NES px on each axis from the star's center to each diagonal glint. */
fun starknerYellowGlintDistance(time: Float): Int {
    val spread = Interpolation.pow2Out.apply(MathUtils.clamp(time / YELLOW_GLINT_SPREAD_TIME, 0f, 1f))
    return YELLOW_GLINT_NEAR + MathUtils.round(YELLOW_GLINT_SPREAD * spread)
}

fun starknerYellowTelegraphFlashing(time: Float): Boolean {
    for (i in YELLOW_BLINK_STARTS.indices) {
        val start = YELLOW_BLINK_STARTS[i]
        if (time >= start && time < start + YELLOW_BLINK_DUR) return true
    }
    return false
}

fun starknerRedRingFrame(time: Float): Int {
    val growth = Interpolation.pow2Out.apply(MathUtils.clamp(time / RED_TELEGRAPH_DUR, 0f, 1f))
    return MathUtils.clamp((growth * RED_RING_FRAMES).toInt(), 0, RED_RING_FRAMES - 1)
}

/** The side-to-side shake of the red wind-up in NES px. */
fun starknerRedTelegraphVibration(time: Float) =
    if ((time / RED_VIBRATE_STEP).toInt() % 2 == 0) RED_VIBRATE else -RED_VIBRATE

fun starknerRedFlashPeriod(time: Float) = when {
    time < RED_FLASH_SLOW_END -> RED_FLASH_SLOW_PERIOD
    time < RED_FLASH_FAST_END -> RED_FLASH_FAST_PERIOD
    else -> RED_FLASH_FASTEST_PERIOD
}

fun starknerRedTelegraphFlashing(time: Float): Boolean {
    val period = starknerRedFlashPeriod(time)
    return time % period < period / 2f
}

/**
 * False on the off beats of the blink in the last [FADE_BLINK_TIME] before an effect of [duration] is gone: on, off,
 * on, off, each [FADE_BLINK_STEP] long. True before that.
 */
fun starknerFadeBlinkOn(time: Float, duration: Float): Boolean {
    val fadeTime = time - (duration - FADE_BLINK_TIME)
    if (fadeTime < 0f) return true
    return MathUtils.floor(fadeTime / FADE_BLINK_STEP) % 2 == 0
}
