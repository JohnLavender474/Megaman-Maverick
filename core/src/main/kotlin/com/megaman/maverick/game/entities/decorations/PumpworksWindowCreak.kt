package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom

/**
 * How far the sash of one [PumpworksWindow] stands open, as a [step] from 1 to [WIDEST_STEP] (the art also has step 0,
 * closed, which no window shows). It rattles without end between its own widest step and the one below. [reset] draws
 * the tunings of the window from [random]: the widest step and [grainInterval]. The rattle times come from the same
 * stream, so a window that its owner reseeds before each [reset] creaks the same way on each visit.
 */
class PumpworksWindowCreak(private val random: GameRandom) {

    companion object {
        const val WIDEST_STEP = 3
        const val MIN_WIDEST_STEP = 2
        const val MIN_RATTLE_TIME = 0.1f
        const val MAX_RATTLE_TIME = 0.45f
        const val MIN_GRAIN_INTERVAL = 0.03f
        const val MAX_GRAIN_INTERVAL = 0.07f
    }

    var step = WIDEST_STEP
        private set

    /** The seconds between two puffs of sand grains at step 1; a wider step lets in more. */
    var grainInterval = MAX_GRAIN_INTERVAL
        private set

    private var widestStep = WIDEST_STEP
    private var timeLeft = 0f

    fun reset() {
        widestStep = random.nextInt(
            min = MIN_WIDEST_STEP,
            maxInclusive = WIDEST_STEP
        )
        grainInterval = random.nextFloat(
            min = MIN_GRAIN_INTERVAL,
            max = MAX_GRAIN_INTERVAL
        )
        step = widestStep
        timeLeft = rattleTime()
    }

    fun update(delta: Float) {
        timeLeft -= delta
        while (timeLeft <= 0f) {
            step = if (step == widestStep) widestStep - 1 else widestStep
            timeLeft += rattleTime()
        }
    }

    private fun rattleTime() = random.nextFloat(
        min = MIN_RATTLE_TIME,
        max = MAX_RATTLE_TIME
    )
}
