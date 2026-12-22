package com.megaman.maverick.game.weather

import kotlin.math.max

class StormLookTime {

    companion object {
        const val ART_TELEGRAPH = 1.5f
        const val ART_GUST = 2.5f
        const val ART_GUST_END = ART_TELEGRAPH + ART_GUST
        const val ART_CLEAR = 5.225f
        const val TAIL_DURATION = ART_CLEAR - ART_GUST_END
        const val SKY_STEP_2_AT_TELEGRAPH_PART = 0.5f
        const val SKY_STEP_1_AFTER_GUST = 0.5f
    }

    var frontTime = 0f
        private set
    var tailTime = 0f
        private set
    var motionTime = 0f
        private set
    var visible = false
        private set
    var skyStep = StormSkyStep.CALM
        private set

    private var gustSeen = false

    fun copyFrom(other: StormLookTime) {
        frontTime = other.frontTime
        tailTime = other.tailTime
        motionTime = other.motionTime
        visible = other.visible
        skyStep = other.skyStep
        gustSeen = other.gustSeen
    }

    fun reset() {
        gustSeen = false
        visible = false
        skyStep = StormSkyStep.CALM
    }

    /** Lets a calm look draw its tail although no gust was seen: the storm fades out from a telegraph. */
    fun startTail() {
        gustSeen = true
    }

    fun update(phase: StormPhase, timeInPhase: Float, telegraph: Float, gust: Float) {
        when {
            phase == StormPhase.TELEGRAPH -> {
                frontTime = if (telegraph >= ART_TELEGRAPH) ART_TELEGRAPH - (telegraph - timeInPhase)
                else ART_TELEGRAPH * timeInPhase / telegraph
                tailTime = -1f
                motionTime = frontTime
                visible = frontTime > 0f
                val visibleStart = max(0f, telegraph - ART_TELEGRAPH)
                val step2At = visibleStart + (telegraph - visibleStart) * SKY_STEP_2_AT_TELEGRAPH_PART
                skyStep = when {
                    timeInPhase < visibleStart -> StormSkyStep.CALM
                    timeInPhase < step2At -> StormSkyStep.STORM_1
                    else -> StormSkyStep.STORM_2
                }
            }
            phase == StormPhase.GUST -> {
                gustSeen = true
                frontTime = ART_TELEGRAPH + timeInPhase
                tailTime = timeInPhase - gust
                motionTime = frontTime
                visible = true
                skyStep = StormSkyStep.STORM_2
            }
            phase == StormPhase.CALM -> {
                frontTime = ART_TELEGRAPH + gust + timeInPhase
                tailTime = timeInPhase
                motionTime = frontTime
                visible = gustSeen && tailTime < TAIL_DURATION
                skyStep = if (gustSeen && timeInPhase < SKY_STEP_1_AFTER_GUST) StormSkyStep.STORM_1
                else StormSkyStep.CALM
            }
        }
    }
}
