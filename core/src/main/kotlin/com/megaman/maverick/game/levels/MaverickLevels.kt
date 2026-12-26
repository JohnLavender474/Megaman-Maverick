package com.megaman.maverick.game.levels

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.extensions.objectSetOf
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.items.Life
import com.megaman.maverick.game.entities.items.WeaponEnergyBulb
import com.megaman.maverick.game.entities.megaman.constants.MegaHealthTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.players.PlayerCharacter
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.weapons.WeaponDef

object MaverickLevels {

    val INTRO_STAGE = LevelDefinition(
        name = "INTRO_STAGE",
        type = LevelType.INTRO_LEVEL,
        tmxMapSource = "IntroStage_v3.tmx",
        music = MusicAsset.VINNYZ_INTRO_STAGE_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val TIMBER_WOMAN = LevelDefinition(
        name = "TIMBER_WOMAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Timber Woman",
        tmxMapSource = "TimberWoman_16x14_v4.tmx",
        music = MusicAsset.MEGA_QUEST_2_LEVEL_1_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val MOON_MAN = LevelDefinition(
        name = "MOON_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Moon Man",
        tmxMapSource = "MoonMan_16x14_v6.tmx",
        music = MusicAsset.MMX5_DARK_DIZZY_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val RODENT_MAN = LevelDefinition(
        name = "RODENT_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Rodent Man",
        tmxMapSource = "RodentMan_16x14.tmx",
        music = MusicAsset.FAMITARD_OC_2_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val DESERT_MAN = LevelDefinition(
        name = "DESERT_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Desert Man",
        tmxMapSource = "DesertMan_16x14_v4.tmx",
        music = MusicAsset.CODY_O_QUINN_BATTLE_MAN_MUSIC_INTRO,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val INFERNO_MAN = LevelDefinition(
        name = "INFERNO_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Inferno Man",
        tmxMapSource = "InfernoMan_16x14_v3.tmx",
        music = MusicAsset.INFERNO_MAN_INTRO_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val REACTOR_MAN = LevelDefinition(
        name = "REACTOR_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Reactor Man",
        tmxMapSource = "ReactorMan_v3.tmx",
        music = MusicAsset.FAMITARD_OC_1_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val GLACIER_MAN = LevelDefinition(
        name = "GLACIER_MAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Glacier Man",
        tmxMapSource = "GlacierMan_16x14_v2.tmx",
        music = MusicAsset.VINNYZ_GLACIER_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val PRECIOUS_WOMAN = LevelDefinition(
        name = "PRECIOUS_WOMAN",
        type = LevelType.ROBOT_MASTER_LEVEL,
        mugshotAtlas = "FACES_1",
        mugshotRegion = "Precious Woman",
        tmxMapSource = "PreciousWoman_v2.tmx",
        music = MusicAsset.MMX2_CRYSTAL_SNAIL_MUSIC,
        screenOnCompletion = RobotMasterLevelOnCompletion
    )

    val WILY_STAGE_1 = LevelDefinition(
        name = "WILY_STAGE_1",
        type = LevelType.WILY_LEVEL,
        tmxMapSource = "WilyStage1_v2.tmx",
        music = MusicAsset.MMX_SIGMA_FORTRESS_1_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val WILY_STAGE_2 = LevelDefinition(
        name = "WILY_STAGE_2",
        type = LevelType.WILY_LEVEL,
        tmxMapSource = "WilyStage2_v2.tmx",
        music = MusicAsset.CYBERNETIC_FACTORY_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val WILY_STAGE_3 = LevelDefinition(
        name = "WILY_STAGE_3",
        type = LevelType.WILY_LEVEL,
        tmxMapSource = "WilyStage3_v4.tmx",
        music = MusicAsset.MMX6_GATE_STAGE_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val TEST_1 = LevelDefinition(
        name = "TEST_1",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "Test1.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val TEST_2 = LevelDefinition(
        name = "TEST_2",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "QuickRun.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_029 = LevelDefinition(
        name = "REFACTOR_TEST_029",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest029.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                weapons = objectSetOf<WeaponDef<*>>(MegamanWeapons.FRIGID_SHOT, MegamanWeapons.MOON_SCYTHES)
            )
        )
    )

    val REFACTOR_TEST_031 = LevelDefinition(
        name = "REFACTOR_TEST_031",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest031.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                weapons = objectSetOf<WeaponDef<*>>(MegamanWeapons.FRIGID_SHOT, MegamanWeapons.MOON_SCYTHES)
            )
        )
    )

    val REFACTOR_TEST_084 = LevelDefinition(
        name = "REFACTOR_TEST_084",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest084.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_016 = LevelDefinition(
        name = "REFACTOR_TEST_016",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest016.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_051 = LevelDefinition(
        name = "REFACTOR_TEST_051",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest051.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_038 = LevelDefinition(
        name = "REFACTOR_TEST_038",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest038.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_047 = LevelDefinition(
        name = "REFACTOR_TEST_047",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest047.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_127 = LevelDefinition(
        name = "REFACTOR_TEST_127",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest127.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_068 = LevelDefinition(
        name = "REFACTOR_TEST_068",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest068.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_081 = LevelDefinition(
        name = "REFACTOR_TEST_081",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest081.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        characters = setOf(PlayerCharacter.X)
    )

    val REFACTOR_TEST_060 = LevelDefinition(
        name = "REFACTOR_TEST_060",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest060.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name },
        characters = setOf(PlayerCharacter.PROTOMAN)
    )

    val REFACTOR_TEST_134 = LevelDefinition(
        name = "REFACTOR_TEST_134",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest134.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_137 = LevelDefinition(
        name = "REFACTOR_TEST_137",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest137.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_079 = LevelDefinition(
        name = "REFACTOR_TEST_079",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest079.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_045 = LevelDefinition(
        name = "REFACTOR_TEST_045",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest045.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_077 = LevelDefinition(
        name = "REFACTOR_TEST_077",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest077.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_078 = LevelDefinition(
        name = "REFACTOR_TEST_078",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest078.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_109 = LevelDefinition(
        name = "REFACTOR_TEST_109",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest109.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_178 = LevelDefinition(
        name = "REFACTOR_TEST_178",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest178.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_182 = LevelDefinition(
        name = "REFACTOR_TEST_182",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest182.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_183 = LevelDefinition(
        name = "REFACTOR_TEST_183",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest183.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_191 = LevelDefinition(
        name = "REFACTOR_TEST_191",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest191.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_204 = LevelDefinition(
        name = "REFACTOR_TEST_204",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest204.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_017 = LevelDefinition(
        name = "REFACTOR_TEST_017",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest017.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_078J = LevelDefinition(
        name = "REFACTOR_TEST_078J",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest078j.tmx",
        music = MusicAsset.MMX5_DARK_DIZZY_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val REFACTOR_TEST_205 = LevelDefinition(
        name = "REFACTOR_TEST_205",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "RefactorTest205.tmx",
        music = MusicAsset.MMX5_DARK_DIZZY_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_SPAWNER_REARM = LevelDefinition(
        name = "FIX_TEST_SPAWNER_REARM",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "FixTestSpawnerRearm.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_LAVA_DROP_CULL = LevelDefinition(
        name = "FIX_TEST_LAVA_DROP_CULL",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "FixTestLavaDropCull.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_GRAVITY_OFFSETS = LevelDefinition(
        name = "FIX_TEST_GRAVITY_OFFSETS",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "FixTestGravityOffsets.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_GRAVITY_TURN = LevelDefinition(
        name = "FIX_TEST_GRAVITY_TURN",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "FixTestGravityTurn.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val FIX_TEST_BLOCK_SEAMS = LevelDefinition(
        name = "FIX_TEST_BLOCK_SEAMS",
        type = LevelType.TEST_LEVEL,
        tmxMapSource = "FixTestBlockSeams.tmx",
        music = MusicAsset.MM3_SNAKE_MAN_MUSIC,
        screenOnCompletion = { ScreenEnum.SAVE_GAME_SCREEN.name }
    )

    val SMB3_1 = LevelDefinition(
        name = "SMB3_1",
        type = LevelType.MARIO_LEVEL,
        tmxMapSource = "SMB3_1.tmx",
        screenOnCompletion = { ScreenEnum.LEVEL_SCREEN.name }
    )

    val GAUNTLET_1 = LevelDefinition(
        name = "GAUNTLET_1",
        type = LevelType.EXTRA_LEVEL,
        tmxMapSource = "Gauntlet1_v2.tmx",
        music = MusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
        screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                heartTanks = MegaHeartTank.entries.toSet(),
                healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
            ),
            difficultyMode = DifficultyMode.HARD,
            canSpawn = { it !is Life && it !is WeaponEnergyBulb }
        )
    )

    val X6_INTRO = LevelDefinition(
        name = "X6_INTRO",
        type = LevelType.EXTRA_LEVEL,
        tmxMapSource = "X6Intro_16x14_v1.tmx",
        music = MusicAsset.MMX6_INTRO_STAGE_MUSIC,
        screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
        characters = setOf(PlayerCharacter.X),
        // TODO: X starts the intro with every heart tank and health tank, a play-test aid for the D-1000 fight; consider removing this loadout override later (item 081)
        levelOverride = LevelOverride(
            loadout = LoadoutOverride(
                heartTanks = MegaHeartTank.entries.toSet(),
                healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
            )
        )
    )

    // TODO: the stage and the boss fight could use a bit more polish
    val CHRISTMAS_STAGE = LevelDefinition(
        name = "CHRISTMAS_STAGE",
        type = LevelType.EXTRA_LEVEL,
        tmxMapSource = "ChristmasStage_v1.tmx",
        music = MusicAsset.CHRISTMAS_STAGE_MUSIC,
        screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name }
    )

    // TODO: Gauntlet 2 is retired: its waves need JetMet, and CeilingCrusher has a pooled scratch object fault; restore
    //  JetMet before this entry (ticket #344)
    // val GAUNTLET_2 = LevelDefinition(
    //     name = "GAUNTLET_2",
    //     type = LevelType.EXTRA_LEVEL,
    //     tmxMapSource = "Gauntlet2.tmx",
    //     music = MusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
    //     screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
    //     levelOverride = LevelOverride(
    //         loadout = LoadoutOverride(
    //             heartTanks = MegaHeartTank.entries.toSet(),
    //             healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
    //         ),
    //         difficultyMode = DifficultyMode.HARD,
    //         canSpawn = {
    //             it !is Life && it !is WeaponEnergyBulb
    //         }
    //     ),
    // )

    // val RUMBLECADE_FACTORY = LevelDefinition(
    //     name = "RUMBLECADE_FACTORY",
    //     type = LevelType.EXTRA_LEVEL,
    //     tmxMapSource = "RumblecadeFactory.tmx",
    //     music = MusicAsset.MMX5_VOLT_KRAKEN_MUSIC,
    //     screenOnCompletion = { ScreenEnum.EXTRAS_SCREEN.name },
    //     levelOverride = LevelOverride(
    //         loadout = LoadoutOverride(
    //             heartTanks = MegaHeartTank.entries.toSet(),
    //             healthTanks = MegaHealthTank.entries.associateWith { ConstVals.MAX_HEALTH }
    //         ),
    //         difficultyMode = DifficultyMode.HARD,
    //         canSpawn = {
    //             it !is Life && it !is WeaponEnergyBulb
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
        REFACTOR_TEST_204,
        REFACTOR_TEST_017,
        REFACTOR_TEST_078J,
        REFACTOR_TEST_205,
        FIX_TEST_SPAWNER_REARM,
        FIX_TEST_LAVA_DROP_CULL,
        FIX_TEST_GRAVITY_OFFSETS,
        FIX_TEST_GRAVITY_TURN,
        FIX_TEST_BLOCK_SEAMS,
        SMB3_1,
        GAUNTLET_1,
        X6_INTRO,
        CHRISTMAS_STAGE
    )

    fun ofType(type: LevelType): Array<LevelDefinition> {
        val levels = Array<LevelDefinition>()
        all.values().forEach { level -> if (level.type == type) levels.add(level) }
        if (levels.isEmpty) throw IllegalArgumentException("No Maverick levels of type $type")
        return levels
    }
}

fun GameState.allRobotMasterLevelsCompleted() =
    MaverickLevels.ofType(LevelType.ROBOT_MASTER_LEVEL).all { level -> isLevelCompleted(level) }

fun GameState.getNextWilyStage(): LevelDefinition? {
    if (!allRobotMasterLevelsCompleted()) return null
    return MaverickLevels.ofType(LevelType.WILY_LEVEL).firstOrNull { wilyStage -> !isLevelCompleted(wilyStage) }
}
