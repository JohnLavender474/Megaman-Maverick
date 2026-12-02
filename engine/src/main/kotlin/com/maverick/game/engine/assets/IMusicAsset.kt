package com.megaman.maverick.game.assets

import com.megaman.maverick.game.audio.MegaAudioManager

interface IMusicAsset : IAsset {
    val loop: Boolean
    val onCompletion: ((MegaAudioManager) -> Unit)?
}
