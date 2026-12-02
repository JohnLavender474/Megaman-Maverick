package com.megaman.lostmemories.screens

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.screens.menus.IMenuButton
import com.megaman.lostmemories.LostMemoriesLevels
import com.megaman.lostmemories.LostMemoriesTitle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.screens.menus.MegaMenuScreen
import com.megaman.maverick.game.screens.utils.MenuScrollPane
import com.megaman.maverick.game.utils.extensions.setToDefaultPosition

class LostMemoriesLevelPickerScreen(game: MegamanMaverickGame) :
    MegaMenuScreen(game, firstButtonKey = LostMemoriesLevels.X6_INTRO.name), Initializable {

    companion object {
        const val TAG = "LostMemoriesLevelPickerScreen"
        private const val HEADER = "SELECT STAGE"
        private const val BACK = "BACK"
        private const val CLEAR = "CLEAR"
        private const val SAVE_SLOT = 1
        private const val HEADER_ROW = 11f
        private const val TEXT_ROW_START = 9f
        private const val TEXT_X = 3f
        private const val CLEAR_X = 11f
        private val MUSIC = MusicAsset.MMX5_STAGE_SELECT_1_MUSIC
    }

    private val levels = Array<LevelDefinition>()
    private val completedLevels = Array<LevelDefinition>()
    private val clearMarks = ObjectMap<String, MegaFontHandle>()
    private lateinit var header: MegaFontHandle
    private lateinit var scrollPane: MenuScrollPane

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        LostMemoriesLevels.all.values().forEach { levels.add(it) }

        header = MegaFontHandle(
            text = HEADER,
            positionX = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f,
            positionY = HEADER_ROW * ConstVals.PPM,
            centerX = true,
            centerY = true
        )

        scrollPane = MenuScrollPane(
            assMan = game.assets,
            textX = TEXT_X,
            topRow = TEXT_ROW_START,
            maxVisibleRows = levels.size + 1,
            wrap = true
        )

        for (index in 0 until levels.size) {
            val level = levels[index]
            scrollPane.addItem(level.name, LostMemoriesLevels.displayName(level))
            val rowY = TEXT_ROW_START - index * ConstVals.TEXT_ROW_DECREMENT * ConstVals.PPM
            clearMarks.put(
                level.name,
                MegaFontHandle(
                    text = CLEAR,
                    positionX = CLEAR_X * ConstVals.PPM,
                    positionY = rowY * ConstVals.PPM,
                    centerX = false,
                    centerY = false
                )
            )
            buttons.put(level.name, object : IMenuButton {

                override fun onNavigate(direction: Direction, delta: Float) =
                    scrollPane.navigate(level.name, direction)

                override fun onSelect(delta: Float): Boolean {
                    game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
                    startPickedLevel(level)
                    return true
                }
            })
        }

        scrollPane.addItem(BACK)
        buttons.put(BACK, object : IMenuButton {

            override fun onNavigate(direction: Direction, delta: Float) = scrollPane.navigate(BACK, direction)

            override fun onSelect(delta: Float): Boolean {
                game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
                game.setCurrentScreen(LostMemoriesTitle.TITLE_MENU)
                return true
            }
        })
    }

    override fun show() {
        if (!initialized) init()
        super.show()
        saveCompletedLevels()
        scrollPane.reset()
        game.getUiCamera().setToDefaultPosition()
        game.audio.playMusic(MUSIC, true)
    }

    override fun render(delta: Float) {
        super.render(delta)
        scrollPane.update(delta, buttonKey)
    }

    override fun draw(drawer: Batch) {
        game.viewports.get(ConstKeys.UI).apply()
        drawer.projectionMatrix = game.getUiCamera().combined
        drawer.begin()
        header.draw(drawer)
        scrollPane.draw(drawer, buttonKey)
        levels.forEach { level -> if (game.gameState.isLevelCompleted(level)) clearMarks[level.name].draw(drawer) }
        drawer.end()
    }

    override fun onBack(delta: Float) {
        selectionMade = buttons[BACK].onSelect(delta)
        if (selectionMade) onAnySelection()
    }

    override fun onNavigate(button: IMenuButton, direction: Direction, delta: Float) {
        val oldKey = buttonKey
        super.onNavigate(button, direction, delta)
        if (buttonKey != oldKey) game.audio.playSound(SoundAsset.CURSOR_MOVE_BLOOP_SOUND)
    }

    private fun saveCompletedLevels() {
        completedLevels.clear()
        levels.forEach { level -> if (game.gameState.isLevelCompleted(level)) completedLevels.add(level) }
        game.resetPlayerProgress()
        game.loadSavedState(slot = SAVE_SLOT)
        completedLevels.forEach { level -> game.gameState.addLevelCompleted(level) }
        game.saveState(slot = SAVE_SLOT)
    }

    private fun startPickedLevel(level: LevelDefinition) {
        val override = level.levelOverride
        if (override != null) game.applyLevelOverride(override)
        game.startLevel(level)
    }
}
