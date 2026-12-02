package com.megaman.maverick.game.assets

interface IAsset {
    val name: String
    val source: String
    val assClass: Class<*>
}
