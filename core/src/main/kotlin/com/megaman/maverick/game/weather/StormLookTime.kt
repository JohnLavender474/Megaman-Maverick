package com.megaman.maverick.game.weather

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

    fun reset() {
        gustSeen = false
        visible = false
        skyStep = StormSkyStep.CALM
    }

    // TODO: a calm shorter than TAIL_DURATION cuts the tail of the last gust at the next telegraph; no storm room has
    //  one (item 078i, #480)
    fun update(phase: StormPhase, timeInPhase: Float, telegraph: Float, gust: Float) {
        when {
            phase == StormPhase.TELEGRAPH -> {
                frontTime = if (telegraph >= ART_TELEGRAPH) ART_TELEGRAPH - (telegraph - timeInPhase)
                else ART_TELEGRAPH * timeInPhase / telegraph
                tailTime = -1f
                motionTime = frontTime
                visible = frontTime > 0f
                skyStep = if (timeInPhase < telegraph * SKY_STEP_2_AT_TELEGRAPH_PART) StormSkyStep.STORM_1
                else StormSkyStep.STORM_2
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
