package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.LaunchOptions
import com.megaman.maverick.game.LaunchStart
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.resolveLaunchOptions
import com.megaman.maverick.game.screens.CoreScreenKeys
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.state.saves.SaveFile
import com.megaman.maverick.game.state.saves.SaveFileJson
import com.megaman.maverick.game.state.saves.SaveSlotContent
import com.megaman.maverick.game.titles.TestGameTitle
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class GameTitleLevelsTest : DescribeSpec({

    fun savedLevels(vararg levels: LevelDefinition) = SaveFileJson.write(
        SaveFile(
            savedAt = "t",
            levelsCompleted = gdxArrayOf(*levels),
            heartTanks = Array(),
            healthTanks = Array(),
            enhancements = Array(),
            currency = 0,
            difficulty = DifficultyMode.NORMAL
        )
    )

    fun loadSave(text: String, state: GameState) =
        (SaveFileJson.read(text, TestGameTitle) as SaveSlotContent.Used).save.applyTo(state)

    describe("launch options of another title") {
        it("start a level of the title, case-insensitively") {
            val result = resolveLaunchOptions(LaunchOptions(level = "x6_intro"), TestGameTitle)
            result.resolved!!.start shouldBe LaunchStart.StartLevel(TestGameTitle.X6_INTRO)
        }

        it("reject a level of another title") {
            val result = resolveLaunchOptions(LaunchOptions(level = "MOON_MAN"), TestGameTitle)
            result.errors[0] shouldContain "Invalid --level 'MOON_MAN'"
        }

        it("open a screen of the title") {
            val result = resolveLaunchOptions(LaunchOptions(screen = "test_title_menu"), TestGameTitle)
            result.resolved!!.start shouldBe LaunchStart.OpenScreen(TestGameTitle.MENU, null)
        }

        it("open a core screen") {
            val result = resolveLaunchOptions(LaunchOptions(screen = "GAME_OVER_SCREEN"), TestGameTitle)
            result.resolved!!.start shouldBe LaunchStart.OpenScreen(CoreScreenKeys.GAME_OVER_SCREEN, null)
        }

        it("reject a screen of another title") {
            val result = resolveLaunchOptions(LaunchOptions(screen = "MAIN_MENU_SCREEN"), TestGameTitle)
            result.errors[0] shouldContain "Invalid --screen 'MAIN_MENU_SCREEN'"
        }

        it("reject a title screen that needs a level when no level is given") {
            val result = resolveLaunchOptions(LaunchOptions(screen = TestGameTitle.PICKER), TestGameTitle)
            result.errors[0] shouldContain "--screen ${TestGameTitle.PICKER} needs --level"
        }
    }

    describe("the game state of another title") {
        it("does not record the completion of a level the title calls extra") {
            val state = GameState(TestGameTitle)
            loadSave(savedLevels(TestGameTitle.X6_INTRO), state)
            state.isLevelCompleted(TestGameTitle.X6_INTRO) shouldBe false
        }

        it("rejects a level of another title") {
            val state = GameState(TestGameTitle)
            shouldThrow<IllegalArgumentException> { state.addLevelCompleted(MaverickLevels.MOON_MAN) }
        }

        it("skips a saved level name that the title does not have") {
            val state = GameState(TestGameTitle)
            loadSave(savedLevels(MaverickLevels.MOON_MAN), state)
            state.toString() shouldBe ";;;;0;NORMAL"
        }
    }

    describe("the level state of another title") {
        it("reads the level types through the title") {
            val state = LevelState(TestGameTitle)
            state.isInExtraLevel shouldBe false
            state.currentLevel = TestGameTitle.X6_INTRO
            state.isInExtraLevel shouldBe true
            state.isInTestLevel shouldBe false
            state.isInMarioLevel shouldBe false
        }
    }

    describe("the Maverick title") {
        it("keeps the Maverick screen exits") {
            MaverickTitle.screenOnGameComplete shouldBe "ENDING_SCREEN"
            MaverickTitle.screenAfterGameOver shouldBe "SAVE_GAME_SCREEN"
            MaverickTitle.screenOnLevelExit shouldBe "SAVE_GAME_SCREEN"
            MaverickTitle.screenOnSettingsBack shouldBe "MAIN_MENU_SCREEN"
        }

        it("has no screen key of a core screen") {
            CoreScreenKeys.all.forEach { MaverickTitle.screenFactories.containsKey(it) shouldBe false }
        }
    }
})
