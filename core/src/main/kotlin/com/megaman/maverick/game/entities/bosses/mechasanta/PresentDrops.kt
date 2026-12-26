package com.megaman.maverick.game.entities.bosses.mechasanta

import com.maverick.game.engine.common.random.GameRandom
import kotlin.math.abs
import kotlin.math.floor

/** A drop slot is an equal share of the floor between the walls; a present lands in the middle of its slot. */
object PresentDrops {
    const val BARRAGE_SLOTS = 6

    fun slotCenter(slot: Int, slots: Int, minX: Float, maxX: Float) = minX + (slot + 0.5f) * (maxX - minX) / slots

    /**
     * One of the two slots with the nearest middles, so that a player who moves when the presents show the lane has at
     * most one slot to go.
     */
    fun pickLane(random: GameRandom, playerX: Float, slots: Int, minX: Float, maxX: Float): Int {
        val before = floor((playerX - minX) * slots / (maxX - minX) - 0.5f).toInt()
        return random.nextInt(before.coerceIn(0, slots - 1), (before + 1).coerceIn(0, slots - 1))
    }

    /** Never next to the lane, so that the sparks of the gold present pass well above a player who stands in it. */
    fun pickGold(random: GameRandom, lane: Int, slots: Int): Int {
        var count = 0
        for (slot in 0 until slots) if (abs(slot - lane) >= 2) count++
        var pick = random.nextInt(0, count - 1)
        for (slot in 0 until slots) {
            if (abs(slot - lane) < 2) continue
            if (pick == 0) return slot
            pick--
        }
        throw IllegalStateException("No slot for the gold present: lane=$lane, slots=$slots")
    }
}
