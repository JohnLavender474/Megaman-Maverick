package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The three stages of the phase 2 health bar (30 HP): the probe, one claw at a time with long rests; the brawl, where
 * the claw walk joins and both claws act; the frenzy, with chained attacks and a collapse that closes each round.
 *
 * @param lowestHealth the lowest health of the stage.
 * @param cards one round of the attack deck. Walk it by index: several places read it.
 */
enum class WilyCapsuleHealthStage(
    val lowestHealth: Int,
    val cards: Array<WilyCapsuleCard>,
    private val restDuration: Float,
    private val restDurationHard: Float
) {
    PROBE(
        lowestHealth = 21,
        cards = gdxArrayOf(
            WilyCapsuleCard.LUNGE,
            WilyCapsuleCard.PIN,
            WilyCapsuleCard.DIVE,
            WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.LOW_SWAY,
            WilyCapsuleCard.REST
        ),
        restDuration = 2.5f,
        restDurationHard = 1.75f
    ),
    BRAWL(
        lowestHealth = 11,
        cards = gdxArrayOf(
            WilyCapsuleCard.LUNGE,
            WilyCapsuleCard.PIN,
            WilyCapsuleCard.DIVE,
            WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.LOW_SWAY,
            WilyCapsuleCard.WALK,
            WilyCapsuleCard.REST
        ),
        restDuration = 2f,
        restDurationHard = 1.5f
    ),
    FRENZY(
        lowestHealth = 0,
        cards = gdxArrayOf(
            WilyCapsuleCard.LUNGE,
            WilyCapsuleCard.PIN,
            WilyCapsuleCard.DIVE,
            WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.LOW_SWAY,
            WilyCapsuleCard.WALK,
            WilyCapsuleCard.COLLAPSE
        ),
        restDuration = 2f,
        restDurationHard = 1.5f
    );

    companion object {
        fun of(health: Int) = when {
            health >= PROBE.lowestHealth -> PROBE
            health >= BRAWL.lowestHealth -> BRAWL
            else -> FRENZY
        }

        private fun isClawAttack(card: WilyCapsuleCard) = card == WilyCapsuleCard.LUNGE || card == WilyCapsuleCard.PIN

        private fun isChainable(card: WilyCapsuleCard) = when (card) {
            WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN, WilyCapsuleCard.DIVE, WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.LOW_SWAY -> true

            else -> false
        }
    }

    /** Whether the claw that does not pin also lunges in a pin: one claw at a time in the probe. */
    val bothClawsAct: Boolean
        get() = this != PROBE

    fun restDuration(hardMode: Boolean) = if (hardMode) restDurationHard else restDuration

    /**
     * Whether the attack [first], when it ends, goes on with the next card of the deck, [next], with no hop between:
     * a tell, then [next]. The brawl chains two claw attacks in hard mode only; the frenzy chains any two of the old
     * attacks (never the walk) in both modes.
     */
    fun chains(first: WilyCapsuleCard, next: WilyCapsuleCard, hardMode: Boolean) = when (this) {
        PROBE -> false
        BRAWL -> hardMode && isClawAttack(first) && isClawAttack(next)
        FRENZY -> isChainable(first) && isChainable(next)
    }
}
