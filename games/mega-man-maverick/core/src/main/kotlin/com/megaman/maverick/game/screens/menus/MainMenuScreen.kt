package com.megaman.maverick.game.screens.menus

import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.screens.menus.IMenuButton
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.controllers.MegaControllerButton
import com.maverick.game.engine.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.screens.menus.title.TitleAnimation
import com.maverick.game.engine.screens.utils.BlinkingArrow
import com.maverick.game.engine.screens.utils.GameSettingsPanel
import com.maverick.game.engine.screens.utils.ScreenSlide
import com.maverick.game.engine.utils.extensions.getDefaultCameraPosition
import com.maverick.game.engine.utils.extensions.setToDefaultPosition
import com.maverick.game.engine.utils.interfaces.IShapeDebuggable
import com.maverick.game.engine.screens.menus.MegaMenuScreen

class MainMenuScreen(game: MegamanMaverickGame) : MegaMenuScreen(game, MainScreenButton.START_NEW_GAME.text),
    Initializable, IShapeDebuggable {

    private enum class MainScreenButton(val text: String) {
        START_NEW_GAME("START NEW GAME"),
        LOAD_SAVE_FILE("LOAD SAVE FILE"),
        EXTRAS("EXTRAS"),
        SETTINGS("SETTINGS"),
        CREDITS("CREDITS"),
        EXIT("EXIT")
    }

    companion object {
        const val TAG = "MainMenuScreen"
        private const val DEBUG_SHAPES = false
        private const val MAIN_MENU_TEXT_START_ROW = 6f
        private val MAIN_MENU_MUSIC = MaverickMusicAsset.VINNYZ_MAIN_MENU_MUSIC
    }

    private lateinit var titleAnimation: TitleAnimation
    private var selectionPressedAfterTitleFormed = false

    private val screenSlide = ScreenSlide(
        game.getUiCamera(),
        getDefaultCameraPosition(Vector3()),
        getDefaultCameraPosition(Vector3()).add(GameSettingsPanel.SLIDE_TRAJ),
        GameSettingsPanel.SLIDE_DUR,
        true
    )

    private val fontHandles = Array<MegaFontHandle>()
    private val blinkArrows = ObjectMap<String, BlinkingArrow>()

    private var doNotPlayPing = false
    private var initialized = false

    private val settingsPanel = GameSettingsPanel(
        game = game,
        onBack = {
            screenSlide.init()
            buttonKey = MainScreenButton.SETTINGS.text
        },
        onError = { doNotPlayPing = true },
        isInLevelScreen = false
    )

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        var row = MAIN_MENU_TEXT_START_ROW

        MainScreenButton.entries.forEach {
            fontHandles.add(
                MegaFontHandle(
                    it.text,
                    positionX = 2f * ConstVals.PPM,
                    positionY = row * ConstVals.PPM,
                    centerX = false,
                    centerY = false
                )
            )
            blinkArrows.put(
                it.text, BlinkingArrow(
                    game.assets,
                    Vector2(1.5f * ConstVals.PPM, (row - ConstVals.ARROW_CENTER_ROW_DECREMENT) * ConstVals.PPM)
                )
            )
            row -= ConstVals.TEXT_ROW_DECREMENT * ConstVals.PPM
        }

        fontHandles.add(
            MegaFontHandle(
                MegamanMaverickGame.VERSION,
                positionX = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f,
                positionY = 9f * ConstVals.PPM,
                centerX = true,
                centerY = true
            )
        )

        fontHandles.add(
            MegaFontHandle(
                "OLDLAVYGENES 20XX",
                positionX = 5f * ConstVals.PPM,
                positionY = 0.5f * ConstVals.PPM,
                centerX = false,
                centerY = false
            )
        )

        settingsPanel.init()
        settingsPanel.buttons.forEach { buttons.put(it.key, it.value) }

        val atlas = game.assets.getTextureAtlas(MaverickTextureAsset.UI_2.source)
        titleAnimation = TitleAnimation(
            game.assets.getTextureAtlas(MaverickTextureAsset.TITLE_LETTERS.source),
            atlas.findRegion("TitleScreenBackgroundv4")
        )

        buttons.put(MainScreenButton.START_NEW_GAME.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                game.gameState.reset()
                game.gameState.resetLives()
                game.setCurrentScreen(ScreenEnum.SELECT_DIFFICULTY_SCREEN.name)
                return true
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.EXIT.text
                Direction.DOWN -> MainScreenButton.LOAD_SAVE_FILE.text
                else -> buttonKey
            }
        })

        buttons.put(MainScreenButton.LOAD_SAVE_FILE.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                if (game.hasSavedState() && game.loadSavedState()) {
                    GameLogger.debug(TAG, "Loaded saved state")
                    when {
                        game.gameState.isLevelCompleted(MaverickLevels.INTRO_STAGE) ->
                            game.setCurrentScreen(ScreenEnum.LEVEL_SELECT_SCREEN.name)

                        else -> {
                            game.levelState.currentLevel = MaverickLevels.INTRO_STAGE
                            game.startLevel()
                        }
                    }
                    game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
                    game.levelState.weaponsAttained = null
                    return true
                } else {
                    GameLogger.error(TAG, "Failed to load saved state")
                    game.audio.playSound(SoundAsset.ERROR_SOUND, false)
                    doNotPlayPing = true
                    return false
                }
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.START_NEW_GAME.text
                Direction.DOWN -> MainScreenButton.EXTRAS.text
                else -> buttonKey
            }
        })

        buttons.put(MainScreenButton.EXTRAS.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                game.setCurrentScreen(ScreenEnum.EXTRAS_SCREEN.name)
                return true
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.LOAD_SAVE_FILE.text
                Direction.DOWN -> MainScreenButton.SETTINGS.text
                else -> buttonKey
            }
        })

        buttons.put(MainScreenButton.SETTINGS.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                screenSlide.init()
                settingsPanel.reset()
                buttonKey = GameSettingsPanel.BACK_KEY
                return false
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.EXTRAS.text
                Direction.DOWN -> MainScreenButton.CREDITS.text
                else -> buttonKey
            }
        })

        buttons.put(MainScreenButton.CREDITS.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                game.setCurrentScreen(ScreenEnum.CREDITS_SCREEN.name)
                return true
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.SETTINGS.text
                Direction.DOWN -> MainScreenButton.EXIT.text
                else -> buttonKey
            }
        })

        buttons.put(MainScreenButton.EXIT.text, object : IMenuButton {
            override fun onSelect(delta: Float): Boolean {
                Gdx.app.exit()
                return true
            }

            override fun onNavigate(direction: Direction, delta: Float) = when (direction) {
                Direction.UP -> MainScreenButton.CREDITS.text
                Direction.DOWN -> MainScreenButton.START_NEW_GAME.text
                else -> buttonKey
            }
        })
    }

    override fun show() {
        if (!initialized) init()
        super.show()

        screenSlide.reset()
        titleAnimation.reset()
        selectionPressedAfterTitleFormed = false

        game.getUiCamera().setToDefaultPosition()
        game.audio.playMusic(MAIN_MENU_MUSIC, false)

        GameLogger.debug(TAG, "current button key: $buttonKey")
        GameLogger.debug(TAG, "blinking arrows keys: ${blinkArrows.keys().toGdxArray()}")
    }

    override fun render(delta: Float) {
        if (titleAnimation.formed && selectionPressedNow()) selectionPressedAfterTitleFormed = true

        super.render(delta)

        if (!selectionHeld()) selectionPressedAfterTitleFormed = false

        if (!game.clock.paused) {
            titleAnimation.update(delta)
            screenSlide.update(delta)
            if (screenSlide.justFinished) screenSlide.reverse()

            if (titleAnimation.formed) {
                if (GameSettingsPanel.ALL_KEYS.contains(buttonKey)) settingsPanel.update(delta)
                else blinkArrows.get(buttonKey)?.update(delta)
            }
        }
    }

    override fun draw(drawer: Batch) {
        game.viewports.get(ConstKeys.UI).apply()
        drawer.projectionMatrix = game.getUiCamera().combined

        drawer.begin()

        titleAnimation.draw(drawer)

        if (titleAnimation.formed) {
            fontHandles.forEach { it.draw(drawer) }
            blinkArrows.get(buttonKey)?.draw(drawer)
        }

        settingsPanel.draw(drawer)

        drawer.end()
    }

    override fun draw(renderer: ShapeRenderer) {
        if (DEBUG_SHAPES) {
            val renderer = game.shapeRenderer
            renderer.projectionMatrix = game.getUiCamera().combined
            renderer.begin()

            blinkArrows.values().forEach { it.draw(renderer) }
            settingsPanel.draw(renderer)

            renderer.end()
        }
    }

    private fun selectionPressedNow() = game.players.menuInput.let {
        it.isJustPressed(MegaControllerButton.START) || it.isJustPressed(MegaControllerButton.A)
    }

    private fun selectionHeld() = game.players.menuInput.let {
        it.isPressed(MegaControllerButton.START) || it.isPressed(MegaControllerButton.A)
    }

    private fun interactionAllowed() = titleAnimation.formed && screenSlide.finished

    override fun getNavigationDirection() =
        if (interactionAllowed()) super.getNavigationDirection() else null

    override fun selectionRequested() =
        interactionAllowed() && selectionPressedAfterTitleFormed && super.selectionRequested()

    override fun backRequested() = interactionAllowed() && super.backRequested()

    override fun onBack(delta: Float) {
        if (!GameSettingsPanel.ALL_KEYS.contains(buttonKey)) return
        selectionMade = buttons[GameSettingsPanel.BACK_KEY].onSelect(delta)
        if (selectionMade) onAnySelection()
    }

    override fun onAnyMovement(direction: Direction) {
        GameLogger.debug(TAG, "Current button: $buttonKey")
        game.audio.playSound(SoundAsset.CURSOR_MOVE_BLOOP_SOUND)
    }

    override fun onAnySelection() {
        val allow = screenSlide.finished
        if (allow) {
            if (doNotPlayPing) doNotPlayPing = false
            else game.audio.playSound(SoundAsset.SELECT_PING_SOUND)
        }
    }
}
