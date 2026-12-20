package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The next card of phase 3: the cards of the current stage's round, in order. A card that needs both fists gives its
 * one-fist form while a fist is missing: [WilyMechCard.PUNCH_PLATE] and [WilyMechCard.PUNCH_SORTIE] deal a plain punch
 * and stay next (the head's card waits for both fists, Q7), [WilyMechCard.SLAM_PUNCH] deals a slam and
 * [WilyMechCard.DOUBLE_PUNCH] a plain punch, and both move on.
 *
 * The ride response (owner, 2026-12-20): while Mega Man rides a resting fist and both fists are there, the card is
 * [WilyMechCard.PUNCH_OVER_RIDDEN_FIST], and the round does not move on: its card comes once he is off.
 */
class WilyMechAttackPattern {

    var stage = WilyMechHealthStage.STAGE_1
        private set

    private var index = 0

    /** Called at each idle: a new stage starts its round from the first card. */
    fun startStage(stage: WilyMechHealthStage) {
        if (stage == this.stage) return
        this.stage = stage
        index = 0
    }

    fun next(bothFistsPresent: Boolean, riderOnRestingFist: Boolean): WilyMechCard {
        if (riderOnRestingFist && bothFistsPresent) return WilyMechCard.PUNCH_OVER_RIDDEN_FIST
        val card = stage.round[index]
        val opensHead = card == WilyMechCard.PUNCH_PLATE || card == WilyMechCard.PUNCH_SORTIE
        if (opensHead && !bothFistsPresent) return WilyMechCard.PUNCH
        index = (index + 1) % stage.round.size
        if (bothFistsPresent) return card
        return when (card) {
            WilyMechCard.SLAM_PUNCH -> WilyMechCard.SLAM
            WilyMechCard.DOUBLE_PUNCH -> WilyMechCard.PUNCH
            else -> card
        }
    }

    fun reset() {
        stage = WilyMechHealthStage.STAGE_1
        index = 0
    }
}
