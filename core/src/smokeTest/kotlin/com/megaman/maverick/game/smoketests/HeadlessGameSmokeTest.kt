package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input.Keys
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.screens.menus.AbstractMenuScreen
import com.megaman.maverick.game.LaunchOptions
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.ScreenEnum
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private const val NEW_KEY = Keys.P
private const val MAX_ROWS = 20

/** Longer than the start delay of the settings screen; a capture before its end can open the prompt again. */
private const val SETTINGS_START_DELAY = 0.5f

private fun HeadlessGame.keyOfA() = game.players.settings(PlayerSlot(0)).keyCodes[MegaControllerButton.A.index]

private fun HeadlessGame.selectRow(row: String) {
    fun currentRow() = (game.currentScreen as AbstractMenuScreen).getCurrentButtonKey()
    repeat(MAX_ROWS) { if (currentRow() != row) tap(Keys.DOWN) }
    currentRow() shouldBe row
    tap(Keys.ENTER)
}

class HeadlessGameSmokeTest : DescribeSpec({

    val preferencesFolder = tempdir()

    fun bootKeyboardSettings() = HeadlessGame(
        options = LaunchOptions(
            screen = ScreenEnum.KEYBOARD_SETTINGS_SCREEN.name,
            autoPerf = false
        ),
        preferencesFolder = preferencesFolder
    ).also { headless -> headless.until(SETTINGS_START_DELAY) { false } }

    describe("a first game") {
        val headless = bootKeyboardSettings()

        it("captures a new key in the keyboard settings") {
            headless.selectRow(MegaControllerButton.A.name)
            Gdx.input.inputProcessor.shouldNotBeNull()

            headless.tap(NEW_KEY)
            headless.keyOfA() shouldBe NEW_KEY
            Gdx.input.inputProcessor.shouldBeNull()
        }

        headless.dispose()
    }

    describe("a second game with the same preferences folder") {
        val headless = bootKeyboardSettings()

        it("loads the key that the first game saved") {
            headless.keyOfA() shouldBe MegaControllerButton.A.defaultKeyboardKey
            headless.selectRow("LOAD SAVED SETTINGS")
            headless.keyOfA() shouldBe NEW_KEY
        }

        it("starts a level with its blocks") {
            headless.game.startExtraLevel(MaverickLevels.CHRISTMAS_STAGE)
            headless.frame()
            MegaGameEntities.getOfType(EntityType.BLOCK).size shouldBeGreaterThan 0
        }

        it("opens the pause menu of the level with Esc") {
            headless.until(10f) { headless.megaman.inPlay && !headless.game.inputLocked } shouldBe true
            headless.game.clock.paused shouldBe false
            headless.tap(Keys.ESCAPE)
            headless.game.clock.paused shouldBe true
        }

        headless.dispose()
    }
})
