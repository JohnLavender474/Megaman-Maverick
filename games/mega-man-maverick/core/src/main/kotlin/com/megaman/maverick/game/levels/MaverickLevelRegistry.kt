package com.megaman.maverick.game.levels

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.levels.ILevelRegistry
import com.maverick.game.engine.levels.LevelDefinition

object MaverickLevelRegistry : ILevelRegistry {

    override val levels: OrderedMap<String, LevelDefinition>
        get() = MaverickLevels.all

    override fun isExtraLevel(level: LevelDefinition) = level.type == MaverickLevelTypes.EXTRA_LEVEL

    override fun isTestLevel(level: LevelDefinition) = level.type == MaverickLevelTypes.TEST_LEVEL

    override fun usesMarioRules(level: LevelDefinition) = level.type == MaverickLevelTypes.MARIO_LEVEL

    override fun canAlwaysExit(level: LevelDefinition) = isExtraLevel(level) || isTestLevel(level)
}
