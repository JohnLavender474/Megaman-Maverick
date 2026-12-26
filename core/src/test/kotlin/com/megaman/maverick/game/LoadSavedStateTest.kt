package com.megaman.maverick.game

import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.players.FakePreferencesFiles
import com.megaman.maverick.game.state.GameState
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LoadSavedStateTest : DescribeSpec({

    lateinit var files: FakePreferencesFiles
    lateinit var game: MegamanMaverickGame

    beforeEach {
        files = FakePreferencesFiles()
        files.install()
        game = MegamanMaverickGame()
        game.gameState = GameState()
        game.levelState.currentLevel = MaverickLevels.GAUNTLET_1
    }

    describe("loadSavedState after an extra level") {
        it("loads the progress and leaves the extra level, so that the save screen has its normal rows") {
            val saved = GameState().apply { addLevelCompleted(MaverickLevels.INTRO_STAGE) }
            files.file(PreferenceFiles.MEGAMAN_MAVERICK_SAVE_FILE).put(
                key = ConstKeys.STATE,
                value = saved.toString()
            )
            game.levelState.isInExtraLevel shouldBe true
            game.loadSavedState() shouldBe true
            game.gameState.isLevelCompleted(MaverickLevels.INTRO_STAGE) shouldBe true
            game.levelState.isInExtraLevel shouldBe false
        }

        it("keeps the level when there is no save to load") {
            game.loadSavedState() shouldBe false
            game.levelState.currentLevel shouldBe MaverickLevels.GAUNTLET_1
        }
    }
})
