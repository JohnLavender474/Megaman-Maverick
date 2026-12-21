package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom

/**
 * How far the sash of one [PumpworksWindow] stands open, as a [step] from 0 (closed) to [WIDEST_STEP]. At a gust
 * ([startGust]) it waits its own delay, creaks open step by step to its own widest step, and then rattles between
 * that step and the one below; at the end of the gust ([endGust]) it closes step by step. [reset] draws the tunings
 * of the window from [random]: the delay, the widest step, the step times and [grainInterval]. The rattle times come
 * from the same stream, so a window that its owner reseeds before each [reset] creaks the same way on each visit.
 */
class PumpworksWindowCreak(private val random: GameRandom) {

    companion object {
        const val WIDEST_STEP = 3
        const val MIN_WIDEST_STEP = 2
        const val MAX_OPEN_DELAY = 0.5f
        const val MIN_OPEN_STEP_TIME = 0.12f
        const val MAX_OPEN_STEP_TIME = 0.24f
        const val MIN_CLOSE_STEP_TIME = 0.06f
        const val MAX_CLOSE_STEP_TIME = 0.14f
        const val MIN_RATTLE_TIME = 0.1f
        const val MAX_RATTLE_TIME = 0.45f
        const val MIN_GRAIN_INTERVAL = 0.03f
        const val MAX_GRAIN_INTERVAL = 0.07f
    }

    private enum class CreakState { CLOSED, WAITING, OPENING, RATTLING, CLOSING }

    var step = 0
        private set

    /** The seconds between two sand grains at step 1; a wider step lets in more. */
    var grainInterval = MAX_GRAIN_INTERVAL
        private set

    private var state = CreakState.CLOSED
    private var widestStep = WIDEST_STEP
    private var openDelay = 0f
    private var openStepTime = MIN_OPEN_STEP_TIME
    private var closeStepTime = MIN_CLOSE_STEP_TIME
    private var timeLeft = 0f

    fun reset() {
        openDelay = random.nextFloat(
            min = 0f,
            max = MAX_OPEN_DELAY
        )
        widestStep = random.nextInt(
            min = MIN_WIDEST_STEP,
            maxInclusive = WIDEST_STEP
        )
        openStepTime = random.nextFloat(
            min = MIN_OPEN_STEP_TIME,
            max = MAX_OPEN_STEP_TIME
        )
        closeStepTime = random.nextFloat(
            min = MIN_CLOSE_STEP_TIME,
            max = MAX_CLOSE_STEP_TIME
        )
        grainInterval = random.nextFloat(
            min = MIN_GRAIN_INTERVAL,
            max = MAX_GRAIN_INTERVAL
        )
        state = CreakState.CLOSED
        step = 0
        timeLeft = 0f
    }

    fun startGust() {
        if (state == CreakState.CLOSED) {
            state = CreakState.WAITING
            timeLeft = openDelay
        } else if (state == CreakState.CLOSING) {
            state = CreakState.OPENING
            timeLeft = openStepTime
        }
    }

    fun endGust() {
        if (state == CreakState.WAITING) state = CreakState.CLOSED
        if (state == CreakState.CLOSED || state == CreakState.CLOSING) return
        state = CreakState.CLOSING
        timeLeft = closeStepTime
    }

    fun update(delta: Float) {
        if (state == CreakState.CLOSED) return
        timeLeft -= delta
        while (timeLeft <= 0f && state != CreakState.CLOSED) advance()
    }

    private fun advance() {
        when (state) {
            CreakState.CLOSED -> return
            CreakState.WAITING -> {
                state = CreakState.OPENING
                timeLeft += openStepTime
            }

            CreakState.OPENING -> {
                if (step < widestStep) step++
                if (step == widestStep) {
                    state = CreakState.RATTLING
                    timeLeft += rattleTime()
                } else timeLeft += openStepTime
            }

            CreakState.RATTLING -> {
                step = if (step == widestStep) widestStep - 1 else widestStep
                timeLeft += rattleTime()
            }

            CreakState.CLOSING -> {
                step--
                if (step <= 0) {
                    step = 0
                    state = CreakState.CLOSED
                } else timeLeft += closeStepTime
            }
        }
    }

    private fun rattleTime() = random.nextFloat(
        min = MIN_RATTLE_TIME,
        max = MAX_RATTLE_TIME
    )
}
