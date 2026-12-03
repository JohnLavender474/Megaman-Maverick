package com.maverick.game.engine.assets

interface ISoundAsset : IAsset {
    val seconds: Float
    val defaultAllowOverlap: Boolean
    val volume: Float
}
