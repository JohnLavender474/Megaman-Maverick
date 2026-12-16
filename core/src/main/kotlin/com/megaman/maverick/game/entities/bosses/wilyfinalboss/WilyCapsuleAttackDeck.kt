package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.random.GameRandom

/** One card of the phase 2 attack deck: an attack of the capsule, or a rest with no attack. */
enum class WilyCapsuleCard { LUNGE, PIN, DIVE, CHARGE, LOW_SWAY, REST }

/**
 * The phase 2 attack deck: each round deals every card once in a shuffled order, and no card comes twice in a row,
 * also where one round ends and the next begins.
 */
class WilyCapsuleAttackDeck {

    // TODO: deal the cards of the current health stage, not all of them (item 077j, phase 2 package item 6)
    private val pile = Array<WilyCapsuleCard>()
    private var last: WilyCapsuleCard? = null

    fun reset() {
        pile.clear()
        last = null
    }

    fun draw(random: GameRandom): WilyCapsuleCard {
        if (pile.isEmpty) refill(random)
        val card = pile.pop()
        last = card
        return card
    }

    /** [draw] pops from the end, so the card at the end must differ from the last card dealt. */
    private fun refill(random: GameRandom) {
        for (card in WilyCapsuleCard.entries) pile.add(card)
        random.shuffle(pile)
        if (pile.peek() == last) pile.swap(pile.size - 1, random.nextInt(0, pile.size - 2))
    }
}
