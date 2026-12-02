package com.megaman.lostmemories

import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.megaman.lostmemories.assets.LostMemoriesMusicAsset
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.levels.SharedLevels
import com.megaman.maverick.game.levels.levelsByName
import com.megaman.maverick.game.entities.megamanx.MegamanXCharacter

object LostMemoriesLevels {

    const val STAGE = "STAGE"

    val X6_INTRO = SharedLevels.x6Intro(type = STAGE, screenOnCompletion = { LostMemoriesTitle.LEVEL_PICKER })

    val LM_MOCK_1 = LevelDefinition(
        name = "LM_MOCK_1",
        type = STAGE,
        tmxMapSource = "LostMemoriesMock1_16x14_v1.tmx",
        screenOnCompletion = { LostMemoriesTitle.LEVEL_PICKER },
        music = LostMemoriesMusicAsset.MMX3_INTRO_STAGE_MUSIC,
        characters = setOf(MegamanXCharacter)
    )

    val LM_MOCK_2 = LevelDefinition(
        name = "LM_MOCK_2",
        type = STAGE,
        tmxMapSource = "LostMemoriesMock2_16x14_v1.tmx",
        screenOnCompletion = { LostMemoriesTitle.LEVEL_PICKER },
        music = LostMemoriesMusicAsset.MMX6_GATE_STAGE_MUSIC,
        characters = setOf(MegamanXCharacter)
    )

    val all: OrderedMap<String, LevelDefinition> = levelsByName(X6_INTRO, LM_MOCK_1, LM_MOCK_2)

    private val displayNames: ObjectMap<String, String> = objectMapOf(
        X6_INTRO.name pairTo "INTRO STAGE",
        LM_MOCK_1.name pairTo "RUINED HIGHWAY",
        LM_MOCK_2.name pairTo "FACTORY"
    )

    fun displayName(level: LevelDefinition): String =
        displayNames[level.name] ?: throw IllegalArgumentException("Lost Memories has no display name for level ${level.name}")
}
