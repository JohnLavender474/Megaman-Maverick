package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.random.GameRandom

/**
 * One card of phase 2: an attack of the capsule, a rest with no attack, or the collapse at the end of a frenzy round.
 */
enum class WilyCapsuleCard { LUNGE, PIN, DIVE, CHARGE, SLINGSHOT, WALK, REST, COLLAPSE }

/** A slot of a phase 2 round: a claw attack (a lunge or a pin), a body attack, or the card that closes the round. */
enum class WilyCapsuleSlot { CLAW, BODY, CLOSE }

/**
 * The phase 2 attack pattern, built like the phase 1 rolls: each round deals the slots of its health stage in order.
 * A claw slot alternates a lunge and a pin over the whole fight. A body slot rolls the stage's body cards by weight:
 * the dealt card's weight drops back to [BODY_WEIGHT_BASE] and each card that waited gains [BODY_WEIGHT_GAIN], so a
 * card that waits long comes soon; the last body card never comes twice in a row while another one fits.
 */
class WilyCapsuleAttackPattern {

    companion object {
        const val BODY_WEIGHT_BASE = 1f
        const val BODY_WEIGHT_GAIN = 1f
    }

    private var stage = WilyCapsuleHealthStage.PROBE
    private var slotIndex = 0
    private var nextClawIsLunge = true
    private var lastBody: WilyCapsuleCard? = null
    private val bodyWeights = FloatArray(WilyCapsuleCard.entries.size) { BODY_WEIGHT_BASE }
    private val candidates = Array<WilyCapsuleCard>()

    fun reset(stage: WilyCapsuleHealthStage) {
        this.stage = stage
        slotIndex = 0
        nextClawIsLunge = true
        lastBody = null
        bodyWeights.fill(BODY_WEIGHT_BASE)
    }

    /** The rounds of [stage] from now on; the next deal starts a new round. The weights and the claw turn go on. */
    fun setStage(stage: WilyCapsuleHealthStage) {
        this.stage = stage
        slotIndex = 0
    }

    fun nextSlot() = stage.round[slotIndex]

    /**
     * Deals the card of the next slot. A body slot deals only a card for which [fits] is true.
     *
     * @throws IllegalStateException when no body card of the stage fits.
     */
    fun deal(random: GameRandom, fits: (WilyCapsuleCard) -> Boolean): WilyCapsuleCard {
        val slot = stage.round[slotIndex]
        slotIndex = (slotIndex + 1) % stage.round.size
        return when (slot) {
            WilyCapsuleSlot.CLAW -> {
                val card = if (nextClawIsLunge) WilyCapsuleCard.LUNGE else WilyCapsuleCard.PIN
                nextClawIsLunge = !nextClawIsLunge
                card
            }

            WilyCapsuleSlot.BODY -> dealBody(
                random = random,
                fits = fits
            )
            WilyCapsuleSlot.CLOSE -> stage.closingCard
        }
    }

    /**
     * Whether the claw attack [finished] goes on with the body slot that follows it, with no hop between: rolled with
     * the stage's chain chance. A chained card is dealt with [deal] as usual.
     */
    fun chainsAfter(finished: WilyCapsuleCard, random: GameRandom, hardMode: Boolean): Boolean {
        if (finished != WilyCapsuleCard.LUNGE && finished != WilyCapsuleCard.PIN) return false
        if (nextSlot() != WilyCapsuleSlot.BODY) return false
        val chance = stage.chainChance(hardMode)
        return chance > 0f && random.nextFloat(
            min = 0f,
            max = 1f
        ) < chance
    }

    private fun dealBody(random: GameRandom, fits: (WilyCapsuleCard) -> Boolean): WilyCapsuleCard {
        candidates.clear()
        for (i in 0 until stage.bodyCards.size) {
            val card = stage.bodyCards[i]
            if (card != lastBody && fits(card)) candidates.add(card)
        }
        if (candidates.isEmpty && lastBody != null && fits(lastBody!!)) candidates.add(lastBody)
        if (candidates.isEmpty) throw IllegalStateException("WilyCapsuleAttackPattern: no body card of $stage fits")

        var total = 0f
        for (i in 0 until candidates.size) total += bodyWeights[candidates[i].ordinal]
        var roll = random.nextFloat(
            min = 0f,
            max = total
        )
        var card = candidates.peek()
        for (i in 0 until candidates.size) {
            roll -= bodyWeights[candidates[i].ordinal]
            if (roll < 0f) {
                card = candidates[i]
                break
            }
        }

        for (i in 0 until stage.bodyCards.size) bodyWeights[stage.bodyCards[i].ordinal] += BODY_WEIGHT_GAIN
        bodyWeights[card.ordinal] = BODY_WEIGHT_BASE
        lastBody = card
        return card
    }
}
