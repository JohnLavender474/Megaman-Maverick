package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The next card of phase 3: the cards of the current stage's round, in order. A card that needs both fists gives its
 * one-fist form while a fist is missing: [WilyMechCard.PUNCH_PLATE] and [WilyMechCard.PUNCH_SORTIE] deal a plain punch
 * and stay next (the head's card waits for both fists, Q7), [WilyMechCard.SLAM_PUNCH] deals a slam and
 * [WilyMechCard.DOUBLE_PUNCH] a plain punch, and both move on.
 *
 * The ride response (owner, 2026-12-20): while Mega Man rides a resting fist and both fists are there, the card is
 * [WilyMechCard.PUNCH_OVER_RIDDEN_FIST], and the round does not move on: its card comes once he is off. After
 * [RIDE_RESPONSES_BEFORE_HEAD_CARD] ride responses in a row, the round goes on to its head card (the plate or the
 * sortie) with the rider still on, so a rider who jumps each sweep cannot keep the head shut.
 */
class WilyMechAttackPattern {

    companion object {
        const val RIDE_RESPONSES_BEFORE_HEAD_CARD = 2
    }

    var stage = WilyMechHealthStage.STAGE_1
        private set

    private var index = 0
    private var rideResponsesInARow = 0

    /** Called at each idle: a new stage starts its round from the first card. */
    fun startStage(stage: WilyMechHealthStage) {
        if (stage == this.stage) return
        this.stage = stage
        index = 0
    }

    /**
     * Deals the next card for the fists as they are now and starts it with [start]. The round moves on only when
     * [start] returns true, so a card that cannot start stays next. Returns the started card, or null.
     */
    fun deal(
        bothFistsPresent: Boolean,
        riderOnRestingFist: Boolean,
        start: (WilyMechCard) -> Boolean
    ): WilyMechCard? {
        val rideResponse = riderOnRestingFist && bothFistsPresent
        if (rideResponse && rideResponsesInARow < RIDE_RESPONSES_BEFORE_HEAD_CARD) {
            if (!start(WilyMechCard.PUNCH_OVER_RIDDEN_FIST)) return null
            rideResponsesInARow++
            return WilyMechCard.PUNCH_OVER_RIDDEN_FIST
        }
        val at = if (rideResponse) headCardIndex() else index
        val roundCard = stage.round[at]
        val opensHead = roundCard.opensHead()
        val card = when {
            bothFistsPresent -> roundCard
            opensHead || roundCard == WilyMechCard.DOUBLE_PUNCH -> WilyMechCard.PUNCH
            roundCard == WilyMechCard.SLAM_PUNCH -> WilyMechCard.SLAM
            else -> roundCard
        }
        if (!start(card)) return null
        rideResponsesInARow = 0
        index = if (opensHead && !bothFistsPresent) at else (at + 1) % stage.round.size
        return card
    }

    fun reset() {
        stage = WilyMechHealthStage.STAGE_1
        index = 0
        rideResponsesInARow = 0
    }

    private fun WilyMechCard.opensHead() = this == WilyMechCard.PUNCH_PLATE || this == WilyMechCard.PUNCH_SORTIE

    private fun headCardIndex(): Int {
        for (i in 0 until stage.round.size) if (stage.round[i].opensHead()) return i
        throw IllegalStateException("The round of $stage has no card that opens the head")
    }
}
