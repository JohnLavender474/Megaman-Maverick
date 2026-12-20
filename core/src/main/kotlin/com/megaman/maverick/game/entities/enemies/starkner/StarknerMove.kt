package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.entities.enemies.Starkner
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState

enum class StarknerMove(val stage: StarknerState) {
    SWIM(StarknerState.BLUE),
    ORBIT(StarknerState.BLUE),
    RICOCHET(StarknerState.YELLOW),
    TWINKLE(StarknerState.YELLOW),
    HOMING(StarknerState.YELLOW),
    METEOR(StarknerState.RED),
    SUPERNOVA(StarknerState.RED)
}

class UnknownStarknerMoveException(name: String, cause: Throwable) : IllegalArgumentException(
    "Unknown Starkner move \"$name\" in the map property \"moves\". Use a comma list of: " +
        StarknerMove.entries.joinToString { it.name.lowercase() },
    cause
)

fun parseStarknerMoves(raw: String, out: ObjectSet<StarknerMove>) {
    out.clear()
    val names = raw.split(',')
    for (i in names.indices) {
        val name = names[i].trim()
        val move = try {
            StarknerMove.valueOf(name.uppercase())
        } catch (e: IllegalArgumentException) {
            throw UnknownStarknerMoveException(
                name = name,
                cause = e
            )
        }
        out.add(move)
    }
}

/**
 * Fills [out] with the moves of [stage] in [allowed], or with all moves of [stage] when none of them is allowed. A
 * move in [blocked] is never collected, also not by that fallback.
 */
fun collectStageMoves(
    stage: StarknerState,
    allowed: ObjectSet<StarknerMove>,
    blocked: ObjectSet<StarknerMove>,
    out: Array<StarknerMove>
) {
    out.clear()
    val moves = StarknerMove.entries
    for (i in 0 until moves.size) {
        val move = moves[i]
        if (move.stage == stage && allowed.contains(move) && !blocked.contains(move)) out.add(move)
    }
    if (!out.isEmpty) return
    for (i in 0 until moves.size) {
        val move = moves[i]
        if (move.stage == stage && !blocked.contains(move)) out.add(move)
    }
}

/**
 * Picks a random index in `0 until count` that is not [lastIndex], or 0 when [count] is 1. A [lastIndex] below 0
 * means no last move.
 */
fun pickNextStarknerMoveIndex(random: GameRandom, count: Int, lastIndex: Int): Int {
    if (count == 1) return 0
    if (lastIndex < 0) return random.nextInt(0, count - 1)
    val index = random.nextInt(0, count - 2)
    return if (index >= lastIndex) index + 1 else index
}
