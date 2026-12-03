package com.maverick.game.engine.levels

import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.assets.MusicAsset
import com.maverick.game.engine.state.MegaHealthTank
import com.maverick.game.engine.state.MegaHeartTank
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter

object SharedLevels {

    const val X6_INTRO = "X6_INTRO"

    fun x6Intro(type: String, screenOnCompletion: (LevelState) -> String) = LevelDefinition(
        name = X6_INTRO,
        type = type,
        tmxMapSource = "X6Intro_16x14_v1.tmx",
        music = MusicAsset.MMX6_INTRO_STAGE_MUSIC,
        screenOnCompletion = screenOnCompletion,
        characters = setOf(MegamanXCharacter),
        // TODO: X starts the intro with every heart tank and health tank, a play-test aid for the D-1000 fight; consider removing this loadout override later (item 081)
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                heartTanks = MegaHeartTank.entries.toSet(),
                healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
            )
        )
    )
}
