package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.random.GameRandom

enum class ReactorManPhase2Move(val weight: Float) {
    CHAIN_THROW(40f),
    CORE_ORBIT(30f),
    MELTDOWN_SLAM(30f)
}

object ReactorManMovePool {

    /**
     * A weighted pick that leaves [last] out of the pool, so that no move comes twice in a row and the other moves keep
     * their relative weights: after a 40/30/30 CHAIN_THROW, the next move is CORE_ORBIT or MELTDOWN_SLAM at 50/50.
     * One roll over the total weight of the other moves, then the weights are taken off it in entry order; no reroll
     * loop, so each pick costs one random number. Float rounding can leave the roll at or above zero after the last
     * move, so the last move that was not [last] is the fallback. The caller passes [random], so that a test can seed
     * the picks. With one entry in the enum and [last] set to it, the pool is empty and `picked!!` throws.
     */
    fun pick(random: GameRandom, last: ReactorManPhase2Move?): ReactorManPhase2Move {
        var total = 0f
        for (move in ReactorManPhase2Move.entries) if (move != last) total += move.weight

        var roll = random.nextFloat(0f, 1f) * total
        var picked: ReactorManPhase2Move? = null
        for (move in ReactorManPhase2Move.entries) {
            if (move == last) continue
            picked = move
            roll -= move.weight
            if (roll < 0f) return move
        }
        return picked!!
    }
}
