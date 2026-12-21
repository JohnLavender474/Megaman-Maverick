package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_FASTEST_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_FAST_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_FLASH_SLOW_PERIOD
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.RED_RING_FRAMES
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_FLASH_FAST_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_FLASH_SLOW_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_FLICKER_STEPS_PER_SEC
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHRINK_FLICKER_BIG_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHRINK_FLICKER_SMALL_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHRINK_HOLD_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHRINK_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SWELL_FLICKER_BIG_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SWELL_FLICKER_SMALL_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SWELL_HOLD_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SWELL_MID_END
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SWELL_TIME

/**
 * The red supernova: the star swells for [SUPERNOVA_SWELL_TIME] (1x, a flicker to 1.5x, 1.5x, a flicker to 2x, 2x)
 * under a growing glow ring and a speeding flash, bursts, and shrinks back by flicker in [SUPERNOVA_SHRINK_TIME].
 * Through the swell `Starkner` glides the star to the spot from `starknerSupernovaAim`.
 *
 * @param onBurst runs once, in the frame the swell ends.
 */
class StarknerSupernova(private val onBurst: () -> Unit) {

    enum class StarknerSupernovaStage { SWELL, SHRINK }

    var stage = StarknerSupernovaStage.SWELL
        private set
    var time = 0f
        private set

    /** 0 is the 1x star, 1 the 1.5x frame and 2 the 2x frame of `red_swell`. */
    val sizeLevel: Int
        get() = when (stage) {
            StarknerSupernovaStage.SWELL -> when {
                time < SUPERNOVA_SWELL_HOLD_END -> 0
                time < SUPERNOVA_SWELL_FLICKER_SMALL_END -> flicker(0, 1)
                time < SUPERNOVA_SWELL_MID_END -> 1
                time < SUPERNOVA_SWELL_FLICKER_BIG_END -> flicker(1, 2)
                else -> 2
            }
            StarknerSupernovaStage.SHRINK -> when {
                time < SUPERNOVA_SHRINK_HOLD_END -> 2
                time < SUPERNOVA_SHRINK_FLICKER_BIG_END -> flicker(2, 1)
                time < SUPERNOVA_SHRINK_FLICKER_SMALL_END -> flicker(1, 0)
                else -> 0
            }
        }

    /** True on the flash beats of the swell, which come every 8, then 4, then 2 frames, as in the red wind-up. */
    val flashing: Boolean
        get() {
            if (stage != StarknerSupernovaStage.SWELL) return false
            val period = when {
                time < SUPERNOVA_FLASH_SLOW_END -> RED_FLASH_SLOW_PERIOD
                time < SUPERNOVA_FLASH_FAST_END -> RED_FLASH_FAST_PERIOD
                else -> RED_FLASH_FASTEST_PERIOD
            }
            return time % period < period / 2f
        }

    /** The frame of `glow_ring`, which grows evenly over the swell. */
    val ringFrame: Int
        get() = MathUtils.clamp((time / SUPERNOVA_SWELL_TIME * RED_RING_FRAMES).toInt(), 0, RED_RING_FRAMES - 1)

    fun begin() {
        stage = StarknerSupernovaStage.SWELL
        time = 0f
    }

    /** Runs one frame, and returns true when the shrink ends. */
    fun update(delta: Float): Boolean {
        time += delta
        when (stage) {
            StarknerSupernovaStage.SWELL -> if (time >= SUPERNOVA_SWELL_TIME) {
                stage = StarknerSupernovaStage.SHRINK
                time = 0f
                onBurst()
            }
            StarknerSupernovaStage.SHRINK -> return time >= SUPERNOVA_SHRINK_TIME
        }
        return false
    }

    private fun flicker(first: Int, second: Int) =
        if (MathUtils.floor(time * SUPERNOVA_FLICKER_STEPS_PER_SEC) % 2 == 0) first else second
}
