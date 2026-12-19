package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/** The attack cards of phase 3. [PUNCH_PLATE] is a punch on the high lane chained into the plate. */
enum class WilyMechCard { PUNCH, SLAM, SLAM_PUNCH, PUNCH_PLATE }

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

    // TODO: stage 3 deals double punch, slam, punch -> sortie once phase 3 step 9 adds them (077j phase 3 plan)
    STAGE_3(
        minHealth = 0,
        damageLevel = 2,
        round = gdxArrayOf(WilyMechCard.PUNCH, WilyMechCard.SLAM, WilyMechCard.SLAM_PUNCH, WilyMechCard.PUNCH_PLATE)
    );

    companion object {

        fun of(health: Int) = when {
            health >= STAGE_1.minHealth -> STAGE_1
            health >= STAGE_2.minHealth -> STAGE_2
            else -> STAGE_3
        }
    }
}
