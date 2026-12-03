package com.maverick.game.engine.assets

import com.maverick.game.engine.audio.MegaAudioManager

interface IMusicAsset : IAsset {
    val loop: Boolean
    val onCompletion: ((MegaAudioManager) -> Unit)?
}
