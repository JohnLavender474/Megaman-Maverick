package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The next card of phase 3: the cards of the current stage's round, in order. A card that needs both fists gives its
 * one-fist form while a fist is missing: [WilyMechCard.PUNCH_PLATE] deals a plain punch and stays next (the climb to
 * the head waits for both fists, Q7), [WilyMechCard.SLAM_PUNCH] deals a slam and moves on.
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

    fun next(bothFistsPresent: Boolean): WilyMechCard {
        val card = stage.round[index]
        if (card == WilyMechCard.PUNCH_PLATE && !bothFistsPresent) return WilyMechCard.PUNCH
        index = (index + 1) % stage.round.size
        return if (card == WilyMechCard.SLAM_PUNCH && !bothFistsPresent) WilyMechCard.SLAM else card
    }

    fun reset() {
        stage = WilyMechHealthStage.STAGE_1
        index = 0
    }
}
