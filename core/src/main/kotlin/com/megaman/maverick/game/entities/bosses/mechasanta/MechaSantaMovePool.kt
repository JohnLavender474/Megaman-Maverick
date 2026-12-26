package com.megaman.maverick.game.entities.bosses.mechasanta

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.random.GameRandom

enum class MechaSantaMove { PRESENT_RUN, LOBBED_PRESENTS, NOSE_SHOTS, LOW_CHARGE, PRESENT_BARRAGE, STAMPEDE, SLED_DIVE }

class MechaSantaMovePool {

    companion object {
        private const val LAST_MOVE_SCALE = 0.25f
        private const val HISTORY_SIZE = 4

        private val HARNESS_MOVES = gdxArrayOf(
            MechaSantaMove.PRESENT_RUN,
            MechaSantaMove.LOBBED_PRESENTS,
            MechaSantaMove.NOSE_SHOTS,
            MechaSantaMove.LOW_CHARGE
        )
        private val ROCKET_MOVES = gdxArrayOf(
            MechaSantaMove.PRESENT_BARRAGE,
            MechaSantaMove.LOBBED_PRESENTS,
            MechaSantaMove.STAMPEDE,
            MechaSantaMove.SLED_DIVE
        )
    }

    /** Newest first. */
    private val history = Array<MechaSantaMove>()

    fun reset() = history.clear()

    /** No move comes three times in a row, and no two moves alternate three times (A B A B A). */
    fun pick(random: GameRandom, inPhase2: Boolean): MechaSantaMove {
        val moves = if (inPhase2) ROCKET_MOVES else HARNESS_MOVES
        var total = 0f
        for (i in 0 until moves.size) total += weight(moves[i])

        var roll = random.nextFloat(0f, 1f) * total
        var picked: MechaSantaMove? = null
        for (i in 0 until moves.size) {
            val weight = weight(moves[i])
            if (weight <= 0f) continue
            picked = moves[i]
            roll -= weight
            if (roll < 0f) break
        }

        history.insert(0, picked!!)
        if (history.size > HISTORY_SIZE) history.setSize(HISTORY_SIZE)
        return picked
    }

    private fun weight(move: MechaSantaMove) = when {
        isAt(0, move) && isAt(1, move) -> 0f
        isAt(1, move) && isAt(3, move) && history[0] == history[2] -> 0f
        isAt(0, move) -> LAST_MOVE_SCALE
        else -> 1f
    }

    private fun isAt(index: Int, move: MechaSantaMove) = index < history.size && history[index] == move
}
