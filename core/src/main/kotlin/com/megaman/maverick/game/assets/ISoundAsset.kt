package com.megaman.maverick.game.assets

interface ISoundAsset : IAsset {
    val seconds: Float
    val defaultAllowOverlap: Boolean
    val volume: Float
}
