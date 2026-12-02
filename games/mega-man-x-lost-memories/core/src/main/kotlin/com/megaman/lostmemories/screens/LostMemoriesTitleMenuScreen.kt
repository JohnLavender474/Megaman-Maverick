package com.megaman.lostmemories.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.Batch
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.screens.menus.IMenuButton
import com.megaman.lostmemories.LostMemoriesTitle
import com.megaman.lostmemories.assets.LostMemoriesMusicAsset
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.screens.CoreScreenKeys
import com.megaman.maverick.game.screens.menus.MegaMenuScreen
import com.megaman.maverick.game.screens.utils.MenuScrollPane
import com.megaman.maverick.game.utils.extensions.setToDefaultPosition

class LostMemoriesTitleMenuScreen(game: MegamanMaverickGame) :
    MegaMenuScreen(game, firstButtonKey = START), Initializable {

    companion object {
        const val TAG = "LostMemoriesTitleMenuScreen"
        private const val START = "START"
        private const val KEYBOARD_SETTINGS = "KEYBOARD SETTINGS"
        private const val CONTROLLER_SETTINGS = "CONTROLLER SETTINGS"
        private const val EXIT = "EXIT"
        private const val MEGA_MAN_X = "MEGA MAN X"
        private const val LOST_MEMORIES = "LOST MEMORIES"
        private const val TITLE_ROW = 11f
        private const val TEXT_ROW_START = 7f
        private const val TEXT_X = 4f
        private val MUSIC = LostMemoriesMusicAsset.MMX3_ZERO_THEME_MUSIC
    }

    private lateinit var megaManXText: MegaFontHandle
    private lateinit var lostMemoriesText: MegaFontHandle
    private lateinit var scrollPane: MenuScrollPane

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        val centerX = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f
        megaManXText = MegaFontHandle(
            text = MEGA_MAN_X,
            positionX = centerX,
            positionY = TITLE_ROW * ConstVals.PPM,
            centerX = true,
            centerY = true
        )
        lostMemoriesText = MegaFontHandle(
            text = LOST_MEMORIES,
            positionX = centerX,
            positionY = (TITLE_ROW - 1f) * ConstVals.PPM,
            centerX = true,
            centerY = true
        )

        scrollPane = MenuScrollPane(
            assMan = game.assets,
            textX = TEXT_X,
            topRow = TEXT_ROW_START,
            maxVisibleRows = 4,
            wrap = true
        )

        putButton(START) { game.setCurrentScreen(LostMemoriesTitle.LEVEL_PICKER) }
        putButton(KEYBOARD_SETTINGS) { game.setCurrentScreen(CoreScreenKeys.KEYBOARD_SETTINGS_SCREEN) }
        putButton(CONTROLLER_SETTINGS) { game.setCurrentScreen(CoreScreenKeys.CONTROLLER_SETTINGS_SCREEN) }
        putButton(EXIT) { Gdx.app.exit() }
    }

    override fun show() {
        if (!initialized) init()
        super.show()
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
        megaManXText.draw(drawer)
        lostMemoriesText.draw(drawer)
        scrollPane.draw(drawer, buttonKey)
        drawer.end()
    }

    override fun onBack(delta: Float) {
        game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
        game.setCurrentScreen(LostMemoriesTitle.LOST_MEMORIES_SPLASH)
        selectionMade = true
    }

    override fun onNavigate(button: IMenuButton, direction: Direction, delta: Float) {
        val oldKey = buttonKey
        super.onNavigate(button, direction, delta)
        if (buttonKey != oldKey) game.audio.playSound(SoundAsset.CURSOR_MOVE_BLOOP_SOUND)
    }

    private fun putButton(key: String, action: () -> Unit) {
        scrollPane.addItem(key)
        buttons.put(key, object : IMenuButton {

            override fun onNavigate(direction: Direction, delta: Float) = scrollPane.navigate(key, direction)

            override fun onSelect(delta: Float): Boolean {
                game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
                action()
                return true
            }
        })
    }
}
