package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The next card of phase 3: the cards of the current stage's round, in order, and never one card twice in a row.
 *
 * With one fist missing, [WilyMechCard.SLAM_PUNCH] deals a slam and [WilyMechCard.DOUBLE_PUNCH] a plain punch, and both
 * move on; [WilyMechCard.PALM_EYE] needs only one fist. A card that the fists there cannot play
 * ([WilyMechCard.PUNCH_PLATE] and [WilyMechCard.PUNCH_SORTIE] with one fist, Q7; every fist card with none) stays next,
 * and a filler goes instead: cubes, in turn with a plain punch or, with no fist, the mouth orbs. So the boss never
 * waits for a new fist. A [WilyMechCard.TAUNT] needs no fist, but a ram or a punch that leaves a fist in the wall as a
 * step takes the taunt that is due into its own card ([takeTaunt]).
 *
 * A hit on Mega Man ([gloatNext]) puts one more taunt before the round's next card, but never two taunts in a row.
 */
class WilyMechAttackPattern {

    var stage = WilyMechHealthStage.STAGE_1
        private set

    private var index = 0
    private var lastCard: WilyMechCard? = null
    private var gloats = false

    /** Called at each idle: a new stage starts its round from the first card. */
    fun startStage(stage: WilyMechHealthStage) {
        if (stage == this.stage) return
        this.stage = stage
        index = 0
    }

    /** Mega Man was hit: the next card is a taunt, or the one after it when a taunt was just dealt. */
    fun gloatNext() {
        gloats = true
    }

    /**
     * Deals the next card for the fists as they are now and starts it with [start]. The round moves on only when
     * [start] returns true, so a card that cannot start stays next. Returns the started card, or null.
     */
    fun deal(
        bothFistsPresent: Boolean,
        anyFistPresent: Boolean = true,
        start: (WilyMechCard) -> Boolean
    ): WilyMechCard? {
        val roundCard = stage.round[index]
        if (gloats && roundCard != WilyMechCard.TAUNT && lastCard != WilyMechCard.TAUNT) {
            if (!start(WilyMechCard.TAUNT)) return null
            lastCard = WilyMechCard.TAUNT
            gloats = false
            return WilyMechCard.TAUNT
        }
        val waitsForFist = when {
            bothFistsPresent -> false
            anyFistPresent -> roundCard.chainsHeadCard()
            else -> roundCard != WilyMechCard.CUBES && roundCard != WilyMechCard.MOUTH_ORBS &&
                roundCard != WilyMechCard.ELECTRIC_ORBS && roundCard != WilyMechCard.TAUNT
        }
        val fittingCard = when {
            waitsForFist -> filler(anyFistPresent)
            bothFistsPresent -> roundCard
            roundCard == WilyMechCard.DOUBLE_PUNCH -> WilyMechCard.PUNCH
            roundCard == WilyMechCard.SLAM_PUNCH -> WilyMechCard.SLAM
            else -> roundCard
        }
        val card = if (fittingCard == lastCard) filler(anyFistPresent) else fittingCard
        if (!start(card)) return null
        lastCard = card
        if (card == WilyMechCard.TAUNT) gloats = false
        if (!waitsForFist) index = (index + 1) % stage.round.size
        return card
    }

    /**
     * Takes a taunt into the card that runs: the round's next card if that is one, or the one that a hit on Mega Man
     * added. Returns false when neither is due.
     */
    fun takeTaunt(): Boolean {
        val roundTaunts = stage.round[index] == WilyMechCard.TAUNT
        if (lastCard == WilyMechCard.TAUNT || (!roundTaunts && !gloats)) return false
        if (roundTaunts) index = (index + 1) % stage.round.size
        lastCard = WilyMechCard.TAUNT
        gloats = false
        return true
    }

    fun reset() {
        stage = WilyMechHealthStage.STAGE_1
        index = 0
        lastCard = null
        gloats = false
    }

    private fun filler(anyFistPresent: Boolean) = when {
        lastCard != WilyMechCard.CUBES -> WilyMechCard.CUBES
        anyFistPresent -> WilyMechCard.PUNCH
        else -> WilyMechCard.MOUTH_ORBS
    }

    private fun WilyMechCard.chainsHeadCard() = this == WilyMechCard.PUNCH_PLATE || this == WilyMechCard.PUNCH_SORTIE
}
