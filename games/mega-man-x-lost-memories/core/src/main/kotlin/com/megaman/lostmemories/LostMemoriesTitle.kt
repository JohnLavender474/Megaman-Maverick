package com.megaman.lostmemories

import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.screens.IScreen
import com.megaman.lostmemories.screens.LostMemoriesSplashScreen
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.levels.SharedLevels
import com.megaman.maverick.game.levels.levelsByName
import com.megaman.maverick.game.titles.IGameTitle

object LostMemoriesTitle : IGameTitle {

    const val LOST_MEMORIES_SPLASH = "LOST_MEMORIES_SPLASH"
    const val SAVE_FILE_NAME = "Mega Man X Lost Memories - Save File"
    const val PLAYER_SETTINGS_FILE_NAME = "Mega Man X Lost Memories - Player Settings"
    const val EXTRA_LEVEL = "EXTRA_LEVEL"

    val X6_INTRO = SharedLevels.x6Intro(type = EXTRA_LEVEL, screenOnCompletion = { LOST_MEMORIES_SPLASH })

    override val saveFileName = SAVE_FILE_NAME

    override val playerSettingsFileName = PLAYER_SETTINGS_FILE_NAME

    override val levels: OrderedMap<String, LevelDefinition> = levelsByName(X6_INTRO)

    override val screenFactories = OrderedMap<String, (MegamanMaverickGame) -> IScreen>().apply {
        put(LOST_MEMORIES_SPLASH) { LostMemoriesSplashScreen(it) }
    }

    override val launchScreensThatNeedALevel = ObjectSet<String>()

    override val screenOnGameComplete = LOST_MEMORIES_SPLASH

    override val screenAfterGameOver = LOST_MEMORIES_SPLASH

    override val screenOnLevelExit = LOST_MEMORIES_SPLASH

    override val screenOnSettingsBack = LOST_MEMORIES_SPLASH

    override fun isExtraLevel(level: LevelDefinition) = level.type == EXTRA_LEVEL

    override fun isTestLevel(level: LevelDefinition) = false

    override fun usesMarioRules(level: LevelDefinition) = false

    override fun openDefaultStart(game: MegamanMaverickGame) {
        game.setCurrentScreen(LOST_MEMORIES_SPLASH)
    }
}
