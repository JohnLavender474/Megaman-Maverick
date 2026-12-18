package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.levels.LevelState

/**
 * Fills [out] with the ages of the particles that an emitter with a random delay in [minDelay, maxDelay] has in the
 * air after it has run for [fillTime] seconds, and returns how many it wrote. When more than [budget] fit, it keeps a
 * random [budget] of them, so the kept ages still spread over the whole fill time. It writes at most `out.size`.
 */
fun prewarmAges(
    fillTime: Float,
    budget: Int,
    minDelay: Float,
    maxDelay: Float,
    random: GameRandom,
    out: FloatArray
): Int {
    var count = 0
    var age = random.nextFloat(0f, random.nextFloat(minDelay, maxDelay))
    while (age < fillTime && count < out.size) {
        out[count] = age
        count++
        age += random.nextFloat(minDelay, maxDelay)
    }
    if (count <= budget) return count

    for (index in 0 until budget) {
        val pick = random.nextInt(index, count - 1)
        val kept = out[pick]
        out[pick] = out[index]
        out[index] = kept
    }
    return budget
}

/**
 * The particles that each of [activeEmitters] emitters may prewarm, so that all of them together stay under [cap].
 * [live] counts only spawned particles: a spawn queued in this frame is not in it yet, so emitters that prewarm in
 * the same frame each take their share of `cap - live` and must not count again after their own spawns.
 */
fun prewarmBudget(cap: Int, live: Int, activeEmitters: Int) = maxOf(0, cap - live) / maxOf(1, activeEmitters)

/** True when a current room exists and the point is outside it. With no current room, nothing is outside. */
fun LevelState.isOutsideCurrentRoom(x: Float, y: Float): Boolean {
    val room = currentRoom ?: return false
    return !room.rectangle.contains(x, y)
}
