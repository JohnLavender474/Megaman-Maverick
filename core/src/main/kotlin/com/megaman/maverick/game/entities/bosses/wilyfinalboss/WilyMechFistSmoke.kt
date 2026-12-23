package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2

/** The rocket smoke of a phase 3 fist: puffs that stay where the fist left them, in art px ([WilyMechFistMotion]). */
class WilyMechFistSmoke {

    companion object {
        val REGION = WilyShipBreakupEffect.SMOKE.key
        val FRAMES = WilyShipBreakupEffect.SMOKE.frames
        val CELL_SIZE = WilyShipBreakupEffect.SMOKE.frameSize

        /** Enough for a launch burst and the trail behind it: a puff lives 0.3 s. */
        const val SLOTS = 10
        private const val FRAME_DUR = 0.06f
        private const val TRAIL_INTERVAL = 0.045f
    }

    val centers = Array(SLOTS) { Vector2() }
    private val ages = FloatArray(SLOTS) { -1f }
    private var nextSlot = 0
    private var trailTime = 0f

    fun clear() {
        ages.fill(-1f)
        trailTime = 0f
    }

    /** The oldest slot goes first, so a puff past [SLOTS] takes the place of the oldest one. */
    fun puff(x: Float, y: Float) {
        centers[nextSlot].set(x, y)
        ages[nextSlot] = 0f
        nextSlot = (nextSlot + 1) % SLOTS
    }

    fun update(delta: Float) {
        for (i in 0 until SLOTS) if (ages[i] >= 0f) ages[i] += delta
    }

    /** Leaves a puff at ([x], [y]) each [TRAIL_INTERVAL]; called while the fist flies. */
    fun trail(delta: Float, x: Float, y: Float) {
        trailTime += delta
        if (trailTime < TRAIL_INTERVAL) return
        trailTime %= TRAIL_INTERVAL
        puff(
            x = x,
            y = y
        )
    }

    /** The frame of the puff in [slot], or -1. */
    fun frame(slot: Int): Int {
        val frame = if (ages[slot] < 0f) -1 else (ages[slot] / FRAME_DUR).toInt()
        return if (frame < FRAMES) frame else -1
    }
}
