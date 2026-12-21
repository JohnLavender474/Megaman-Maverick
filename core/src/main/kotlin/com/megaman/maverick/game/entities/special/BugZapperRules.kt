package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.utils.FloatArray
import com.maverick.game.engine.common.random.GameRandom

/** Counts down a random gap to the next zap of a light. The first gap after [reset] has its own range. */
class ZapClock(
    private val firstMin: Float,
    private val firstMax: Float,
    private val min: Float,
    private val max: Float
) {

    private var remaining = 0f

    fun reset(random: GameRandom) {
        remaining = random.nextFloat(firstMin, firstMax)
    }

    /** True once at the end of each gap; the next gap starts then. */
    fun update(delta: Float, random: GameRandom): Boolean {
        remaining -= delta
        if (remaining > 0f) return false
        remaining = random.nextFloat(min, max)
        return true
    }
}

/** The mosquitoes that come back to a light. Only a zapped one is added, so one that a player shot stays away. */
class MosquitoReturns(private val minDelay: Float, private val maxDelay: Float) {

    private val delays = FloatArray()

    fun clear() = delays.clear()

    fun addZapped(random: GameRandom) = delays.add(random.nextFloat(minDelay, maxDelay))

    /** Returns how many mosquitoes come back now. */
    fun update(delta: Float): Int {
        var due = 0
        for (i in delays.size - 1 downTo 0) {
            delays.incr(i, -delta)
            if (delays[i] > 0f) continue
            delays.removeIndex(i)
            due++
        }
        return due
    }
}
