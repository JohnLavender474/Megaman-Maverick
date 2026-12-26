package com.megaman.maverick.game.entities.bosses.mechasanta

import kotlin.math.min

/**
 * The U of the low charge, in tiles over the floor. A standing player (1.5 tiles) is safe 5 tiles or more from the
 * middle of the arena; a lower [RISE] or [LOW] shrinks these corners.
 */
object SwoopPath {
    const val LOW = 0.5f
    const val HIGH = 4.5f
    private const val RISE = 0.125f

    fun height(tilesFromMiddle: Float) = min(HIGH, LOW + RISE * tilesFromMiddle * tilesFromMiddle)
}
