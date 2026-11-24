package com.megaman.maverick.game.levels

import com.badlogic.gdx.utils.OrderedMap

interface ILevelRegistry {

    val levels: OrderedMap<String, LevelDefinition>

    fun isExtraLevel(level: LevelDefinition): Boolean

    fun isTestLevel(level: LevelDefinition): Boolean

    fun usesMarioRules(level: LevelDefinition): Boolean

    fun canAlwaysExit(level: LevelDefinition): Boolean
}
