package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.random.GameRandom

enum class ReactorManPhase2Move(val weight: Float) {
    CHAIN_THROW(40f),
    CORE_ORBIT(30f),
    MELTDOWN_SLAM(30f)
}

object ReactorManMovePool {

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
