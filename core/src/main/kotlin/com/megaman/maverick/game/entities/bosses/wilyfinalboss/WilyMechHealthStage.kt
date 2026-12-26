package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The attack cards of phase 3. [PUNCH] is a ram at Mega Man's height, [DIVE_PUNCH] one from the upper corner into
 * the ground under him ([WilyMechFistRam]); a stage can chain more rams to both. [PUNCH_PLATE] is a punch on the high
 * lane chained into the plate; [PUNCH_SORTIE] the same punch chained into the head's sortie (stage 3); [DOUBLE_PUNCH]
 * both fists punch, low lane then overhead lane. [CUBES] are cubes that form and hurl themselves at Mega Man, [CUBES_SLAM]
 * fewer of them behind a slam, and [MOUTH_ORBS] the plate opened for a pattern of [WilyMechMouthOrbs]. [ELECTRIC_ORBS]
 * opens it for electric orbs that become pillars, in turn with pellet volleys. [PALM_EYE] is one fist that opens
 * its hand at its wall and shoots orbs from the eye in its palm ([WilyMechPalm]); that eye is the only part of a fist
 * that takes damage, so every round has the card twice. [TAUNT] is an opening: the plate opens and Wily laughs at Mega
 * Man on his dock. The taunts stand in each round so that, with both fists there, at most two attacks come between
 * two openings of the head, and as many as fit follow a card that ends with a fist stuck in a wall ([PUNCH],
 * [DIVE_PUNCH] in normal mode, [SLAM_PUNCH], [DOUBLE_PUNCH]): that fist stays as a step for the laugh.
 */
enum class WilyMechCard {
    PUNCH, DIVE_PUNCH, SLAM, SLAM_PUNCH, PUNCH_PLATE, DOUBLE_PUNCH, PUNCH_SORTIE, CUBES, CUBES_SLAM, MOUTH_ORBS,
    ELECTRIC_ORBS, PALM_EYE, TAUNT;

    /** True for a card whose punch is chained into a card of the head: it needs both fists. */
    fun chainsHeadCard() = this == PUNCH_PLATE || this == PUNCH_SORTIE
}

/**
 * The stages of phase 3 by health (30 HP, one bar): each deals its [round] in order, and shows its [damageLevel] of the
 * damage art (0 clean, 1 and 2). The damage shows at the hit; the round
 * starts at the next idle, never inside a card ([WilyMechAttackPattern]).
 * The idle runs while the fists fly home, so it is only the least pause between two cards. [headWindow] is how long the
 * jaw plate stays open; a mouth pattern can hold it open for longer ([WilyMechMouthOrbs.openDuration]).
 * Each [tauntOrbInterval]th taunt comes with one lobbed orb ([WilyMechMouthPattern.LOB_TAUNT]); 0 for none.
 * [levelRams] (of [WilyMechCard.PUNCH]), [diveRams] (of [WilyMechCard.DIVE_PUNCH]), [cubes], [palmShots] and
 * [electricShots] (orbs and volleys of [WilyMechCard.ELECTRIC_ORBS] in all) are the counts of normal mode;
 * hard mode adds one to each, but never more than 4 electric shots: an electric card has two orbs at most, and with 4
 * shots it ends on a volley. A volley leaves [electricVolleyDelay] after an orb, and the next orb [electricOrbDelay]
 * after that volley. [mouthPatterns] take turns; the count of mouth cards runs on over the stages, so in each
 * stage the even places are lobs and the odd ones pellets, and the two alternate through the whole fight.
 */
enum class WilyMechHealthStage(
    val minHealth: Int,
    val damageLevel: Int,
    val idleDuration: Float,
    val idleDurationHard: Float,
    val headWindow: Float,
    val headWindowHard: Float,
    val tauntOrbInterval: Int,
    val tauntOrbIntervalHard: Int,
    val levelRams: Int,
    val diveRams: Int,
    val cubes: Int,
    val palmShots: Int,
    val electricShots: Int,
    val electricVolleyDelay: Float,
    val electricVolleyDelayHard: Float,
    val electricOrbDelay: Float,
    val electricOrbDelayHard: Float,
    val mouthPatterns: Array<WilyMechMouthPattern>,
    val round: Array<WilyMechCard>
) {
    STAGE_1(
        minHealth = 21,
        damageLevel = 0,
        idleDuration = 0.5f,
        idleDurationHard = 0.35f,
        headWindow = 2.6f,
        headWindowHard = 2.4f,
        tauntOrbInterval = 0,
        tauntOrbIntervalHard = 0,
        levelRams = 1,
        diveRams = 1,
        cubes = 3,
        palmShots = 3,
        electricShots = 3,
        electricVolleyDelay = 1.8f,
        electricVolleyDelayHard = 1.75f,
        electricOrbDelay = 1.35f,
        electricOrbDelayHard = 1.15f,
        mouthPatterns = gdxArrayOf(WilyMechMouthPattern.LOB_PAIR, WilyMechMouthPattern.AIMED_FAN),
        round = gdxArrayOf(
            WilyMechCard.PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.PALM_EYE,
            WilyMechCard.TAUNT,
            WilyMechCard.CUBES,
            WilyMechCard.PUNCH_PLATE,
            WilyMechCard.PALM_EYE,
            WilyMechCard.ELECTRIC_ORBS,
            WilyMechCard.PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.SLAM,
            WilyMechCard.MOUTH_ORBS
        )
    ),
    STAGE_2(
        minHealth = 11,
        damageLevel = 1,
        idleDuration = 0.35f,
        idleDurationHard = 0.2f,
        headWindow = 2.3f,
        headWindowHard = 2.1f,
        tauntOrbInterval = 3,
        tauntOrbIntervalHard = 2,
        levelRams = 1,
        diveRams = 2,
        cubes = 4,
        palmShots = 4,
        electricShots = 4,
        electricVolleyDelay = 1.8f,
        electricVolleyDelayHard = 1.75f,
        electricOrbDelay = 1.35f,
        electricOrbDelayHard = 1.15f,
        mouthPatterns = gdxArrayOf(
            WilyMechMouthPattern.LOB_WALK,
            WilyMechMouthPattern.ALTERNATING_GAPS,
            WilyMechMouthPattern.LOB_WALK,
            WilyMechMouthPattern.AIMED_FAN
        ),
        round = gdxArrayOf(
            WilyMechCard.DIVE_PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.CUBES,
            WilyMechCard.ELECTRIC_ORBS,
            WilyMechCard.PALM_EYE,
            WilyMechCard.MOUTH_ORBS,
            WilyMechCard.SLAM_PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.PALM_EYE,
            WilyMechCard.TAUNT,
            WilyMechCard.PUNCH_PLATE
        )
    ),
    STAGE_3(
        minHealth = 0,
        damageLevel = 2,
        idleDuration = 0.2f,
        idleDurationHard = 0.1f,
        headWindow = 2f,
        headWindowHard = 1.8f,
        tauntOrbInterval = 2,
        tauntOrbIntervalHard = 1,
        levelRams = 2,
        diveRams = 2,
        cubes = 4,
        palmShots = 4,
        electricShots = 4,
        electricVolleyDelay = 1.7f,
        electricVolleyDelayHard = 1.65f,
        electricOrbDelay = 1.15f,
        electricOrbDelayHard = 1.05f,
        mouthPatterns = gdxArrayOf(
            WilyMechMouthPattern.LOB_SPLITTER,
            WilyMechMouthPattern.SWEEP,
            WilyMechMouthPattern.LOB_SPLITTER,
            WilyMechMouthPattern.ALTERNATING_GAPS
        ),
        round = gdxArrayOf(
            WilyMechCard.DOUBLE_PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.ELECTRIC_ORBS,
            WilyMechCard.CUBES,
            WilyMechCard.TAUNT,
            WilyMechCard.PALM_EYE,
            WilyMechCard.MOUTH_ORBS,
            WilyMechCard.DIVE_PUNCH,
            WilyMechCard.TAUNT,
            WilyMechCard.PUNCH_SORTIE,
            WilyMechCard.PALM_EYE,
            WilyMechCard.TAUNT,
            WilyMechCard.CUBES_SLAM
        )
    );

    companion object {

        fun of(health: Int) = when {
            health >= STAGE_1.minHealth -> STAGE_1
            health >= STAGE_2.minHealth -> STAGE_2
            else -> STAGE_3
        }
    }
}
