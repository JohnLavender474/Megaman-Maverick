package com.maverick.game.engine.common.random

import java.util.Random

/**
 * A stream that a map object reseeds from its own seed, so its layout (a sand pile shape, a rift's gust rhythm) is
 * the same on each visit. It never draws from the session source. Do not use it for gameplay; use the session
 * [GameRandom] for that.
 */
class LayoutRandom private constructor(private val source: Random) : GameRandom by SeededRandom(source) {

    constructor() : this(Random())

    fun reseed(seed: Long) = source.setSeed(seed)
}
