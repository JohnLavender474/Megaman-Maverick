package com.megaman.maverick.game.animations

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxFilledArrayOf

data class AnimationDef(
    val rows: Int,
    val cols: Int,
    val durations: Array<Float>,
    val loop: Boolean = true,
    val reverse: Boolean = false
) {

    constructor(
        rows: Int = 1,
        cols: Int = 1,
        duration: Float = 1f,
        loop: Boolean = true,
        reverse: Boolean = false
    ) : this(rows, cols, gdxFilledArrayOf(rows * cols, duration), loop, reverse)
}
