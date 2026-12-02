package com.megaman.maverick.game.levels

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.entities.megaman.constants.MegaHealthTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.players.PlayerCharacter

object SharedLevels {

    const val X6_INTRO = "X6_INTRO"

    fun x6Intro(type: String, screenOnCompletion: (LevelState) -> String) = LevelDefinition(
        name = X6_INTRO,
        type = type,
        tmxMapSource = "X6Intro_16x14_v1.tmx",
        music = MusicAsset.MMX6_INTRO_STAGE_MUSIC,
        screenOnCompletion = screenOnCompletion,
        characters = setOf(PlayerCharacter.X),
        // TODO: X starts the intro with every heart tank and health tank, a play-test aid for the D-1000 fight; consider removing this loadout override later (item 081)
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                heartTanks = MegaHeartTank.entries.toSet(),
                healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
            )
        )
    )
}
