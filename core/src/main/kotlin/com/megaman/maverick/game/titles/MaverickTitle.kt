package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.screens.IScreen
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.IMusicAsset
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.MegamanMaverickGame.RunType
import com.megaman.maverick.game.PreferenceFiles
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.levels.MaverickLevelTypes
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.screens.menus.ExtrasScreen
import com.megaman.maverick.game.screens.menus.MainMenuScreen
import com.megaman.maverick.game.screens.menus.SaveGameScreen
import com.megaman.maverick.game.screens.menus.SelectDifficultyScreen
import com.megaman.maverick.game.screens.menus.level.LevelSelectScreenV2
import com.megaman.maverick.game.screens.other.CreditsScreen
import com.megaman.maverick.game.screens.other.EndingScreen
import com.megaman.maverick.game.screens.other.GetWeaponScreen
import com.megaman.maverick.game.screens.other.LogoScreen
import com.megaman.maverick.game.screens.other.OpeningScreen
import com.megaman.maverick.game.screens.other.RobotMasterIntroScreen
import com.megaman.maverick.game.screens.other.SimpleInitGameScreen

object MaverickTitle : IGameTitle {

    override val saveFileName = PreferenceFiles.MEGAMAN_MAVERICK_SAVE_FILE

    override val playerSettingsFileName = PreferenceFiles.MEGAMAN_MAVERICK_PLAYER_SETTINGS

    override val entityPackageRoots: Array<String> = gdxArrayOf(EntityClassResolver.CORE_PACKAGE_ROOT)

    override val stageBossFightMusic = ObjectMap<String, IMusicAsset>()

    override val levels: OrderedMap<String, LevelDefinition>
        get() = MaverickLevels.all

    override val screenFactories = OrderedMap<String, (MegamanMaverickGame) -> IScreen>().apply {
        put(ScreenEnum.LOGO_SCREEN.name) { LogoScreen(it) }
        put(ScreenEnum.OPENING_SCREEN.name) { OpeningScreen(it) }
        put(ScreenEnum.MAIN_MENU_SCREEN.name) { MainMenuScreen(it) }
        put(ScreenEnum.SAVE_GAME_SCREEN.name) { SaveGameScreen(it) }
        put(ScreenEnum.SELECT_DIFFICULTY_SCREEN.name) { SelectDifficultyScreen(it) }
        put(ScreenEnum.LEVEL_SELECT_SCREEN.name) { LevelSelectScreenV2(it) }
        // put(ScreenEnum.ROBOT_MASTER_INTRO_SCREEN.name) { RobotMasterIntroScreenV2(it) }
        put(ScreenEnum.ROBOT_MASTER_INTRO_SCREEN.name) { RobotMasterIntroScreen(it) }
        put(ScreenEnum.GET_WEAPONS_SCREEN.name) { GetWeaponScreen(it) }
        put(ScreenEnum.SIMPLE_INIT_GAME_SCREEN.name) { SimpleInitGameScreen(it) }
        put(ScreenEnum.ENDING_SCREEN.name) { EndingScreen(it) }
        put(ScreenEnum.CREDITS_SCREEN.name) { CreditsScreen(it) }
        put(ScreenEnum.EXTRAS_SCREEN.name) { ExtrasScreen(it) }
    }

    override val launchScreensThatNeedALevel: ObjectSet<String> =
        objectSetOf(ScreenEnum.ROBOT_MASTER_INTRO_SCREEN.name)

    override val screenOnGameComplete = ScreenEnum.ENDING_SCREEN.name

    override val screenAfterGameOver = ScreenEnum.SAVE_GAME_SCREEN.name

    override val screenOnLevelExit = ScreenEnum.SAVE_GAME_SCREEN.name

    override val screenOnSettingsBack = ScreenEnum.MAIN_MENU_SCREEN.name

    override fun isExtraLevel(level: LevelDefinition) = level.type == MaverickLevelTypes.EXTRA_LEVEL

    override fun isTestLevel(level: LevelDefinition) = level.type == MaverickLevelTypes.TEST_LEVEL

    override fun usesMarioRules(level: LevelDefinition) = level.type == MaverickLevelTypes.MARIO_LEVEL

    override fun canAlwaysExit(level: LevelDefinition) = isExtraLevel(level) || isTestLevel(level)

    override fun openDefaultStart(game: MegamanMaverickGame) {
        when (game.params.runType) {
            RunType.GAME -> game.setCurrentScreen(ScreenEnum.SIMPLE_INIT_GAME_SCREEN.name)
            RunType.TEST -> game.startLevel(MaverickLevels.TEST_1)
        }
    }
}
