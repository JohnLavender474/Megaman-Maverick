package com.megaman.maverick.game.audio

import com.maverick.game.engine.audio.SoundRequest

enum class SoundHandleState { IDLE, QUEUED, PLAYING, STOPPED, FAILED }

class SoundHandle {

    companion object {
        internal const val NO_ID = -1L
    }

    var state = SoundHandleState.IDLE
        internal set

    val active: Boolean
        get() = state == SoundHandleState.QUEUED || state == SoundHandleState.PLAYING

    internal var request: SoundRequest? = null
    internal var id = NO_ID
    internal var gain = 0f
    internal var targetGain = 0f
    internal var fadeSeconds = 0f
}
