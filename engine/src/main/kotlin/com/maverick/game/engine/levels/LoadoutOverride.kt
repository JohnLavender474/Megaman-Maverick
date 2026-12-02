package com.maverick.game.engine.levels

import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.state.MegaEnhancement
import com.maverick.game.engine.state.MegaHealthTank
import com.maverick.game.engine.state.MegaHeartTank
import com.maverick.game.engine.weapons.WeaponDef

/**
 * The items that the player has when a level starts. When applied, this replaces the player's current progress
 * (heart tanks, health tanks, enhancements, and weapons). Each weapon goes to every character whose loadout has it;
 * a weapon with `alwaysOwned` is always present.
 *
 * @param healthTanks each health tank mapped to its start fill value
 */
data class LoadoutOverride(
    val heartTanks: Set<MegaHeartTank> = emptySet(),
    val healthTanks: Map<MegaHealthTank, Int> = emptyMap(),
    val enhancements: Set<MegaEnhancement> = emptySet(),
    val weapons: ObjectSet<WeaponDef<*>> = ObjectSet()
)
