package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.levels.LevelState

class WallCrack(val faceX: Float, val floorY: Float, val drilledFromLeft: Boolean) {

    var stage = 1
        private set
    var growing = false
        private set
    var growthTime = 0f
        private set

    fun grow(time: Float) {
        growing = true
        growthTime = time
    }

    fun stopGrowing() {
        growing = false
        growthTime = 0f
    }

    internal fun advance(): Boolean {
        if (stage >= WallCracks.MAX_STAGE) return false
        stage++
        return true
    }
}

class WallCracks {

    companion object {
        const val MAX_STAGE = 3
        const val SAME_CRACK_DISTANCE = 0.5f * ConstVals.PPM
    }

    val cracks = Array<WallCrack>()

    /** Advances the near crack on the same face, or adds one at stage 1. Gives `null` on a hole: nothing grows. */
    fun drill(faceX: Float, floorY: Float, drilledFromLeft: Boolean): WallCrack? {
        for (index in 0 until cracks.size) {
            val crack = cracks[index]
            if (crack.drilledFromLeft != drilledFromLeft) continue
            val dx = crack.faceX - faceX
            val dy = crack.floorY - floorY
            if (dx * dx + dy * dy > SAME_CRACK_DISTANCE * SAME_CRACK_DISTANCE) continue
            return if (crack.advance()) crack else null
        }
        val crack = WallCrack(faceX, floorY, drilledFromLeft)
        cracks.add(crack)
        return crack
    }
}

fun LevelState.wallCracksOf(crackableBlockId: Int): WallCracks {
    val key = "${CrackableBlock.TAG}/$crackableBlockId"
    val stored = objectData[key]
    if (stored != null) return stored as WallCracks
    val cracks = WallCracks()
    objectData.put(key, cracks)
    return cracks
}
