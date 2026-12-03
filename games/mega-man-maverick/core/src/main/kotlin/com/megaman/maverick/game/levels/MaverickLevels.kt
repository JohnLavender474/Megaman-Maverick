package com.megaman.maverick.game.levels

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.ConstVals
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.maverick.game.engine.difficulty.DifficultyMode
import com.maverick.game.engine.entities.items.Item
import com.megaman.maverick.game.entities.items.MaverickItems
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.maverick.game.engine.state.MegaHealthTank
import com.maverick.game.engine.state.MegaHeartTank
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.players.MaverickCharacter
import com.maverick.game.engine.screens.CoreScreenKeys
import com.megaman.maverick.game.screens.ScreenEnum
import com.maverick.game.engine.state.GameState
import com.maverick.game.engine.weapons.WeaponDef
import com.maverick.game.engine.levels.LevelDefinition
import com.maverick.game.engine.levels.LevelOverride
import com.maverick.game.engine.levels.LoadoutOverride
import com.maverick.game.engine.levels.SharedLevels
import com.maverick.game.engine.levels.levelsByName

object MaverickLevelTypes {
    const val ROBOT_MASTER_LEVEL = "ROBOT_MASTER_LEVEL"
    const val INTRO_LEVEL = "INTRO_LEVEL"
    const val WILY_LEVEL = "WILY_LEVEL"
    const val TEST_LEVEL = "TEST_LEVEL"
    const val EXTRA_LEVEL = "EXTRA_LEVEL"
    const val MARIO_LEVEL = "MARIO_LEVEL"
}

object MaverickLevels {

    val INTRO_STAGE = LevelDefinition(
        name = "INTRO_STAGE",
        type = MaverickLevelTypes.INTRO_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "IntroStage_v3.tmx",
        music = MaverickMusicAsset.VINNYZ_INTRO_STAGE_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val TIMBER_WOMAN = LevelDefinition(
        name = "TIMBER_WOMAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Timber Woman",
        tmxMapSource = "TimberWoman_16x14_v4.tmx",
        music = MaverickMusicAsset.MEGA_QUEST_2_LEVEL_1_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val MOON_MAN = LevelDefinition(
        name = "MOON_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Moon Man",
        tmxMapSource = "MoonMan_16x14_v5.tmx",
        music = MaverickMusicAsset.MMX5_DARK_DIZZY_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion,
        hasLowGravity = true,
        isAirless = true
    )

    val RODENT_MAN = LevelDefinition(
        name = "RODENT_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Rodent Man",
        tmxMapSource = "RodentMan_16x14.tmx",
        music = MaverickMusicAsset.FAMITARD_OC_2_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val DESERT_MAN = LevelDefinition(
        name = "DESERT_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Desert Man",
        tmxMapSource = "DesertMan_16x14_v4.tmx",
        music = MaverickMusicAsset.CODY_O_QUINN_BATTLE_MAN_MUSIC_INTRO,
        screenOnCompletion = RobotMasterLevelOnCompletion,
        heartTanksGiveLight = true
    )

    val INFERNO_MAN = LevelDefinition(
        name = "INFERNO_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Inferno Man",
        tmxMapSource = "InfernoMan_16x14_v3.tmx",
        music = MaverickMusicAsset.INFERNO_MAN_INTRO_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val REACTOR_MAN = LevelDefinition(
        name = "REACTOR_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Reactor Man",
        tmxMapSource = "ReactorMan_v3.tmx",
        music = MaverickMusicAsset.FAMITARD_OC_1_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val GLACIER_MAN = LevelDefinition(
        name = "GLACIER_MAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Glacier Man",
        tmxMapSource = "GlacierMan_16x14_v2.tmx",
        music = MaverickMusicAsset.VINNYZ_GLACIER_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val PRECIOUS_WOMAN = LevelDefinition(
        name = "PRECIOUS_WOMAN",
        type = MaverickLevelTypes.ROBOT_MASTER_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Precious Woman",
        tmxMapSource = "PreciousWoman_v2.tmx",
        music = MaverickMusicAsset.MMX2_CRYSTAL_SNAIL_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val WILY_STAGE_1 = LevelDefinition(
        name = "WILY_STAGE_1",
        type = MaverickLevelTypes.WILY_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "WilyStage1_v2.tmx",
        music = MaverickMusicAsset.MMX_SIGMA_FORTRESS_1_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val WILY_STAGE_2 = LevelDefinition(
        name = "WILY_STAGE_2",
        type = MaverickLevelTypes.WILY_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "WilyStage2_v2.tmx",
        music = MaverickMusicAsset.CYBERNETIC_FACTORY_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val WILY_STAGE_3 = LevelDefinition(
        name = "WILY_STAGE_3",
        type = MaverickLevelTypes.WILY_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "WilyStage3_v4.tmx",
        music = MaverickMusicAsset.MMX6_GATE_STAGE_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val TEST_1 = LevelDefinition(
        name = "TEST_1",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "Test1.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val TEST_2 = LevelDefinition(
        name = "TEST_2",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "QuickRun.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_029 = LevelDefinition(
        name = "REFACTOR_TEST_029",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest029.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                weapons = objectSetOf<WeaponDef<*>>(MegamanWeapons.FRIGID_SHOT, MegamanWeapons.MOON_SCYTHES)
            )
        )
    )

    val REFACTOR_TEST_031 = LevelDefinition(
        name = "REFACTOR_TEST_031",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest031.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                weapons = objectSetOf<WeaponDef<*>>(MegamanWeapons.FRIGID_SHOT, MegamanWeapons.MOON_SCYTHES)
            )
        )
    )

    val REFACTOR_TEST_084 = LevelDefinition(
        name = "REFACTOR_TEST_084",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest084.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_016 = LevelDefinition(
        name = "REFACTOR_TEST_016",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest016.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_051 = LevelDefinition(
        name = "REFACTOR_TEST_051",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest051.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_038 = LevelDefinition(
        name = "REFACTOR_TEST_038",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest038.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_047 = LevelDefinition(
        name = "REFACTOR_TEST_047",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest047.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_127 = LevelDefinition(
        name = "REFACTOR_TEST_127",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest127.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_068 = LevelDefinition(
        name = "REFACTOR_TEST_068",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest068.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_081 = LevelDefinition(
        name = "REFACTOR_TEST_081",
        type = MaverickLevelTypes.TEST_LEVEL,
        tmxMapSource = "RefactorTest081.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        characters = setOf(MegamanXCharacter)
    )

    val REFACTOR_TEST_060 = LevelDefinition(
        name = "REFACTOR_TEST_060",
        type = MaverickLevelTypes.TEST_LEVEL,
        tmxMapSource = "RefactorTest060.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        characters = setOf(MaverickCharacter.PROTOMAN)
    )

    val REFACTOR_TEST_134 = LevelDefinition(
        name = "REFACTOR_TEST_134",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest134.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_137 = LevelDefinition(
        name = "REFACTOR_TEST_137",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest137.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_079 = LevelDefinition(
        name = "REFACTOR_TEST_079",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest079.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_045 = LevelDefinition(
        name = "REFACTOR_TEST_045",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest045.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_077 = LevelDefinition(
        name = "REFACTOR_TEST_077",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest077.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_078 = LevelDefinition(
        name = "REFACTOR_TEST_078",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest078.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_109 = LevelDefinition(
        name = "REFACTOR_TEST_109",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest109.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_178 = LevelDefinition(
        name = "REFACTOR_TEST_178",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest178.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_182 = LevelDefinition(
        name = "REFACTOR_TEST_182",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest182.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_183 = LevelDefinition(
        name = "REFACTOR_TEST_183",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest183.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_191 = LevelDefinition(
        name = "REFACTOR_TEST_191",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "RefactorTest191.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_SPAWNER_REARM = LevelDefinition(
        name = "FIX_TEST_SPAWNER_REARM",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "FixTestSpawnerRearm.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_LAVA_DROP_CULL = LevelDefinition(
        name = "FIX_TEST_LAVA_DROP_CULL",
        type = MaverickLevelTypes.TEST_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "FixTestLavaDropCull.tmx",
        music = MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val SMB3_1 = LevelDefinition(
        name = "SMB3_1",
        type = MaverickLevelTypes.MARIO_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "SMB3_1.tmx",
        screenOnCompletion = { CoreScreenKeys.LEVEL_SCREEN }
    )

    val GAUNTLET_1 = LevelDefinition(
        name = "GAUNTLET_1",
        type = MaverickLevelTypes.EXTRA_LEVEL,
        characters = setOf(MaverickCharacter.MEGAMAN),
        tmxMapSource = "Gauntlet1_v2.tmx",
        music = MaverickMusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
        screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                heartTanks = MegaHeartTank.entries.toSet(),
                healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
            ),
            difficultyMode = DifficultyMode.HARD,
            canSpawn = { it !is Item || (it.def !== MaverickItems.LIFE && it.def !== MaverickItems.WEAPON_ENERGY_BULB) }
        )
    )

    val X6_INTRO = SharedLevels.x6Intro(
        type = MaverickLevelTypes.EXTRA_LEVEL,
        screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name }
    )

    // TODO: Gauntlet 2 is retired: its waves need JetMet, and CeilingCrusher has a pooled scratch object fault; restore
    //  JetMet before this entry (ticket #344)
    // val GAUNTLET_2 = LevelDefinition(
    //     name = "GAUNTLET_2",
    //     type = MaverickLevelTypes.EXTRA_LEVEL,
    //     tmxMapSource = "Gauntlet2.tmx",
    //     music = MaverickMusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
    //     screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
    //     levelOverride = LevelOverride(
    //         loadout = LoadoutOverride(
    //             heartTanks = MegaHeartTank.entries.toSet(),
    //             healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
    //         ),
    //         difficultyMode = DifficultyMode.HARD,
    //         canSpawn = {
    //             it !is Item || (it.def !== MaverickItems.LIFE && it.def !== MaverickItems.WEAPON_ENERGY_BULB)
    //         }
    //     ),
    // )

    // val RUMBLECADE_FACTORY = LevelDefinition(
    //     name = "RUMBLECADE_FACTORY",
    //     type = MaverickLevelTypes.EXTRA_LEVEL,
    //     tmxMapSource = "RumblecadeFactory.tmx",
    //     music = MaverickMusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
    //     screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
    //     levelOverride = LevelOverride(
    //         loadout = LoadoutOverride(
    //             heartTanks = MegaHeartTank.entries.toSet(),
    //             healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
    //         ),
    //         difficultyMode = DifficultyMode.HARD,
    //         canSpawn = {
    //             it !is Item || (it.def !== MaverickItems.LIFE && it.def !== MaverickItems.WEAPON_ENERGY_BULB)
    //         }
    //     ),
    // )

    val all: OrderedMap<String, LevelDefinition> = levelsByName(
        INTRO_STAGE,
        TIMBER_WOMAN,
        MOON_MAN,
        RODENT_MAN,
        DESERT_MAN,
        INFERNO_MAN,
        REACTOR_MAN,
        GLACIER_MAN,
        PRECIOUS_WOMAN,
        WILY_STAGE_1,
        WILY_STAGE_2,
        WILY_STAGE_3,
        TEST_1,
        TEST_2,
        REFACTOR_TEST_029,
        REFACTOR_TEST_031,
        REFACTOR_TEST_084,
        REFACTOR_TEST_016,
        REFACTOR_TEST_051,
        REFACTOR_TEST_038,
        REFACTOR_TEST_047,
        REFACTOR_TEST_127,
        REFACTOR_TEST_068,
        REFACTOR_TEST_081,
        REFACTOR_TEST_060,
        REFACTOR_TEST_134,
        REFACTOR_TEST_137,
        REFACTOR_TEST_079,
        REFACTOR_TEST_045,
        REFACTOR_TEST_077,
        REFACTOR_TEST_078,
        REFACTOR_TEST_109,
        REFACTOR_TEST_178,
        REFACTOR_TEST_182,
        REFACTOR_TEST_183,
        REFACTOR_TEST_191,
        FIX_TEST_SPAWNER_REARM,
        FIX_TEST_LAVA_DROP_CULL,
        SMB3_1,
        GAUNTLET_1,
        X6_INTRO
    )

    fun ofType(type: String): Array<LevelDefinition> {
        val levels = Array<LevelDefinition>()
        all.values().forEach { level -> if (level.type == type) levels.add(level) }
        if (levels.isEmpty) throw IllegalArgumentException("No Maverick levels of type $type")
        return levels
    }
}

fun GameState.allRobotMasterLevelsCompleted() =
    MaverickLevels.ofType(MaverickLevelTypes.ROBOT_MASTER_LEVEL).all { level -> isLevelCompleted(level) }

fun GameState.getNextWilyStage(): LevelDefinition? {
    if (!allRobotMasterLevelsCompleted()) return null
    return MaverickLevels.ofType(MaverickLevelTypes.WILY_LEVEL).firstOrNull { wilyStage -> !isLevelCompleted(wilyStage) }
}
