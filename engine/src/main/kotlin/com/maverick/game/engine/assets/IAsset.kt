package com.maverick.game.engine.assets

interface IAsset {
    val name: String
    val source: String
    val assClass: Class<*>
}
