package com.megaman.maverick.game.weather

class StormCycle {

    var phase = StormPhase.CALM
        private set
    var timeInPhase = 0f
        private set

    var telegraph = 0f
        private set
    var gust = 0f
        private set

    private var calm = 0f

    fun reset(calm: Float, telegraph: Float, gust: Float, offset: Float) {
        require(calm >= 0f && telegraph >= 0f && gust >= 0f) {
            "Storm phase durations must be 0 or more seconds: calm=$calm, telegraph=$telegraph, gust=$gust"
        }
        val length = calm + telegraph + gust
        require(length > 0f) { "The storm cycle needs a duration: set calm, telegraph or gust above 0" }
        require(offset >= 0f) { "The storm phase offset must be 0 or more seconds: phase=$offset" }

        this.calm = calm
        this.telegraph = telegraph
        this.gust = gust
        phase = StormPhase.CALM
        timeInPhase = offset % length
        advance(onPhaseChange = null)
    }

    /** Sets the length of the next gust. Call it before the gust starts: a blowing gust would jump to its new end. */
    fun setGust(gust: Float) {
        require(gust >= 0f) { "Storm phase durations must be 0 or more seconds: gust=$gust" }
        require(phase != StormPhase.GUST) { "The gust length is set before the gust starts, not during it" }
        require(calm + telegraph + gust > 0f) {
            "The storm cycle needs a duration: set calm, telegraph or gust above 0"
        }
        this.gust = gust
    }

    fun update(delta: Float, onPhaseChange: (StormPhase) -> Unit) {
        timeInPhase += delta
        advance(onPhaseChange)
    }

    private fun advance(onPhaseChange: ((StormPhase) -> Unit)?) {
        while (timeInPhase >= durationOf(phase)) {
            timeInPhase -= durationOf(phase)
            phase = when (phase) {
                StormPhase.CALM -> StormPhase.TELEGRAPH
                StormPhase.TELEGRAPH -> StormPhase.GUST
                StormPhase.GUST -> StormPhase.CALM
            }
            onPhaseChange?.invoke(phase)
        }
    }

    private fun durationOf(phase: StormPhase) = when (phase) {
        StormPhase.CALM -> calm
        StormPhase.TELEGRAPH -> telegraph
        StormPhase.GUST -> gust
    }
}
