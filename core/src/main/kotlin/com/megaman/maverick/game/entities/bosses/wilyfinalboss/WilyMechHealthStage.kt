package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The attack cards of phase 3. [PUNCH_PLATE] is a punch on the high lane chained into the plate; [PUNCH_SORTIE] the
 * same punch chained into the head's sortie (stage 3); [DOUBLE_PUNCH] both fists punch, low lane then high lane.
 * [PUNCH_OVER_RIDDEN_FIST] is in no round: the other fist punches along the top of the fist that Mega Man rides.
 */
enum class WilyMechCard { PUNCH, SLAM, SLAM_PUNCH, PUNCH_PLATE, DOUBLE_PUNCH, PUNCH_SORTIE, PUNCH_OVER_RIDDEN_FIST }

/**
 * The stages of phase 3 by health (30 HP, one bar): each deals its [round] in order, and shows its [damageLevel] of the
 * damage art (0 clean, 1 and 2). A stage starts at the next idle, never inside a card ([WilyMechAttackPattern]).
 */
enum class WilyMechHealthStage(val minHealth: Int, val damageLevel: Int, val round: Array<WilyMechCard>) {
    STAGE_1(
        minHealth = 21,
        damageLevel = 0,
        round = gdxArrayOf(WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_PLATE)
    ),
    STAGE_2(
        minHealth = 11,
        damageLevel = 1,
        round = gdxArrayOf(WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.SLAM_PUNCH, WilyMechCard.PUNCH_PLATE)
    ),
    STAGE_3(
        minHealth = 0,
        damageLevel = 2,
        round = gdxArrayOf(WilyMechCard.DOUBLE_PUNCH, WilyMechCard.SLAM, WilyMechCard.PUNCH_SORTIE)
    );

    companion object {

        fun of(health: Int) = when {
            health >= STAGE_1.minHealth -> STAGE_1
            health >= STAGE_2.minHealth -> STAGE_2
            else -> STAGE_3
        }
    }
}
