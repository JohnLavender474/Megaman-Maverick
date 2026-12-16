package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.random.GameRandom

/**
 * One card of the phase 2 attack deck: an attack of the capsule, a rest with no attack, or the collapse at the end of
 * a frenzy round.
 */
enum class WilyCapsuleCard { LUNGE, PIN, DIVE, CHARGE, LOW_SWAY, WALK, REST, COLLAPSE }

/**
 * The phase 2 attack deck: each round deals every card of the current health stage once in a shuffled order, the
 * collapse always last; no card comes twice in a row, also where one round ends and the next begins.
 */
class WilyCapsuleAttackDeck {

    private val cards = Array<WilyCapsuleCard>()
    private val pile = Array<WilyCapsuleCard>()
    private var last: WilyCapsuleCard? = null

    /** The cards of each round from now on; the next draw starts a new round. */
    fun setCards(stageCards: Array<WilyCapsuleCard>) {
        cards.clear()
        cards.addAll(stageCards)
        pile.clear()
    }

    fun reset() {
        pile.clear()
        last = null
    }

    fun peek(random: GameRandom): WilyCapsuleCard {
        if (pile.isEmpty) refill(random)
        return pile.peek()
    }

    fun draw(random: GameRandom): WilyCapsuleCard {
        if (pile.isEmpty) refill(random)
        val card = pile.pop()
        last = card
        return card
    }

    /** [draw] pops from the end: the collapse goes to the front, and the card at the end differs from the last one. */
    private fun refill(random: GameRandom) {
        if (cards.isEmpty) throw IllegalStateException("WilyCapsuleAttackDeck: no cards; call setCards() first")
        for (i in 0 until cards.size) pile.add(cards[i])
        random.shuffle(pile)
        val collapse = pile.indexOf(WilyCapsuleCard.COLLAPSE, true)
        if (collapse > 0) pile.swap(0, collapse)
        val lowest = if (pile.first() == WilyCapsuleCard.COLLAPSE) 1 else 0
        if (pile.size - 2 >= lowest && pile.peek() == last)
            pile.swap(pile.size - 1, random.nextInt(lowest, pile.size - 2))
    }
}
