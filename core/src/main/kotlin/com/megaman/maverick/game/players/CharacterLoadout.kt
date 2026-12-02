package com.megaman.maverick.game.players

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.weapons.WeaponDef
import com.megaman.maverick.game.weapons.WeaponLook

class CharacterLoadout<O : MegaPlayer>(
    looksInSelectOrder: OrderedMap<WeaponDef<O>, WeaponLook<O>>,
    private val rewards: ObjectMap<LevelDefinition, Array<WeaponDef<O>>>,
    val pauseGridRows: Array<Array<WeaponDef<O>?>>
) {

    val weapons = Array<WeaponDef<O>>()

    private val looks = ObjectMap<WeaponDef<*>, WeaponLook<O>>()
    private val noRewards = Array<WeaponDef<O>>()
    private val rewardLevels = Array<LevelDefinition>()

    init {
        looksInSelectOrder.forEach { entry ->
            weapons.add(entry.key)
            looks.put(entry.key, entry.value)
        }
        pauseGridRows.forEach { row ->
            row.forEach { weapon ->
                if (weapon != null && !looks.containsKey(weapon)) throw IllegalArgumentException(
                    "The pause grid weapon $weapon is not a weapon of the loadout $weapons"
                )
            }
        }
        rewards.forEach { entry ->
            rewardLevels.add(entry.key)
            entry.value.forEach { reward ->
                if (!looks.containsKey(reward)) throw IllegalArgumentException(
                    "The reward $reward is not a weapon of the loadout $weapons"
                )
            }
        }
    }

    fun contains(weapon: WeaponDef<*>) = looks.containsKey(weapon)

    fun find(weapon: WeaponDef<*>): WeaponDef<O> {
        for (i in 0 until weapons.size) if (weapons[i] === weapon) return weapons[i]
        throw IllegalArgumentException("The loadout $weapons has no weapon $weapon")
    }

    fun lookOf(weapon: WeaponDef<*>): WeaponLook<O> =
        looks[weapon] ?: throw IllegalArgumentException("The loadout $weapons has no look for the weapon $weapon")

    fun isRewardOfAny(levelNames: ObjectSet<String>, weapon: WeaponDef<*>): Boolean {
        for (i in 0 until rewardLevels.size) {
            val level = rewardLevels[i]
            if (levelNames.contains(level.name) && holds(rewardsFor(level), weapon)) return true
        }
        return false
    }

    fun rewardsFor(level: LevelDefinition): Array<WeaponDef<O>> = rewards[level] ?: noRewards

    override fun toString() = "CharacterLoadout(weapons=$weapons)"

    private fun holds(defs: Array<WeaponDef<O>>, weapon: WeaponDef<*>): Boolean {
        for (i in 0 until defs.size) if (defs[i] === weapon) return true
        return false
    }
}
