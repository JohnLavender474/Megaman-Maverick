package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The three stages of the phase 2 health bar (30 HP): the probe, one claw at a time in short rounds with long rests;
 * the brawl, where the claw walk joins and both claws act; the frenzy, where a claw attack can chain into the body
 * attack after it and a collapse closes each round.
 *
 * @param lowestHealth the lowest health of the stage.
 * @param round the slots of one round, in order ([WilyCapsuleAttackPattern]). Walk it by index: several places read it.
 * @param bodyCards the cards of a body slot. Walk it by index.
 * @param closingCard the card of the round's closing slot.
 */
enum class WilyCapsuleHealthStage(
    val lowestHealth: Int,
    val round: Array<WilyCapsuleSlot>,
    val bodyCards: Array<WilyCapsuleCard>,
    val closingCard: WilyCapsuleCard,
    private val restDuration: Float,
    private val restDurationHard: Float,
    private val chainChance: Float,
    private val chainChanceHard: Float
) {
    PROBE(
        lowestHealth = 21,
        round = gdxArrayOf(WilyCapsuleSlot.CLAW, WilyCapsuleSlot.BODY, WilyCapsuleSlot.CLOSE),
        bodyCards = gdxArrayOf(WilyCapsuleCard.DIVE, WilyCapsuleCard.CHARGE, WilyCapsuleCard.SLINGSHOT),
        closingCard = WilyCapsuleCard.REST,
        restDuration = 2f,
        restDurationHard = 1.25f,
        chainChance = 0f,
        chainChanceHard = 0f
    ),
    BRAWL(
        lowestHealth = 11,
        round = gdxArrayOf(
            WilyCapsuleSlot.CLAW,
            WilyCapsuleSlot.BODY,
            WilyCapsuleSlot.CLAW,
            WilyCapsuleSlot.BODY,
            WilyCapsuleSlot.CLOSE
        ),
        bodyCards = gdxArrayOf(
            WilyCapsuleCard.DIVE,
            WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.SLINGSHOT,
            WilyCapsuleCard.WALK
        ),
        closingCard = WilyCapsuleCard.REST,
        restDuration = 1.5f,
        restDurationHard = 0.75f,
        chainChance = 0f,
        chainChanceHard = 0f
    ),
    FRENZY(
        lowestHealth = 0,
        round = gdxArrayOf(
            WilyCapsuleSlot.CLAW,
            WilyCapsuleSlot.BODY,
            WilyCapsuleSlot.CLAW,
            WilyCapsuleSlot.BODY,
            WilyCapsuleSlot.CLOSE
        ),
        bodyCards = gdxArrayOf(
            WilyCapsuleCard.DIVE,
            WilyCapsuleCard.CHARGE,
            WilyCapsuleCard.SLINGSHOT,
            WilyCapsuleCard.WALK
        ),
        closingCard = WilyCapsuleCard.COLLAPSE,
        restDuration = 1.5f,
        restDurationHard = 0.75f,
        chainChance = 0.35f,
        chainChanceHard = 0.5f
    );

    companion object {
        fun of(health: Int) = when {
            health >= PROBE.lowestHealth -> PROBE
            health >= BRAWL.lowestHealth -> BRAWL
            else -> FRENZY
        }
    }

    /** Whether the claw that does not pin also stabs in a pin: one claw at a time in the probe. */
    val bothClawsAct: Boolean
        get() = this != PROBE

    fun restDuration(hardMode: Boolean) = if (hardMode) restDurationHard else restDuration

    /** The chance that a claw attack chains into the body slot after it ([WilyCapsuleAttackPattern.chainsAfter]). */
    fun chainChance(hardMode: Boolean) = if (hardMode) chainChanceHard else chainChance
}
