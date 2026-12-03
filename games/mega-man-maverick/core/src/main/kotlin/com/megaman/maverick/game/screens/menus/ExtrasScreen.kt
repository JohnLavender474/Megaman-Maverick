package com.megaman.maverick.game.screens.menus

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.screens.menus.IMenuButton
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.levels.LevelDefinition
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.titles.MaverickTitle
import com.megaman.maverick.game.screens.ScreenEnum
import com.maverick.game.engine.screens.utils.MenuScrollPane
import com.maverick.game.engine.utils.extensions.setToDefaultPosition
import com.maverick.game.engine.screens.menus.MegaMenuScreen

class ExtrasScreen(game: MegamanMaverickGame) : MegaMenuScreen(game, BACK), Initializable {

    companion object {
        const val TAG = "ExtrasScreen"
        private const val BACK = "BACK"
        private const val BKG_REG_KEY = "menu_screen_bkg_v2"
        private const val TEXT_ROW_START = 9f
        private const val TEXT_X = 3f
        private const val MAX_VISIBLE_ROWS = 6
        private const val WRAP = true
    }

    private val backgroundSprite = GameSprite()
    private lateinit var scrollPane: MenuScrollPane

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        GameLogger.debug(TAG, "init()")

        val uiAtlas = game.assets.getTextureAtlas(TextureAsset.UI_1.source)
        val backgroundRegion = uiAtlas.findRegion(BKG_REG_KEY)
        backgroundSprite.setBounds(0f, 0f, ConstVals.VIEW_WIDTH * ConstVals.PPM, ConstVals.VIEW_HEIGHT * ConstVals.PPM)
        backgroundSprite.setRegion(backgroundRegion)

        scrollPane = MenuScrollPane(
            assMan = game.assets,
            textX = TEXT_X,
            topRow = TEXT_ROW_START,
            maxVisibleRows = MAX_VISIBLE_ROWS,
            wrap = WRAP
        )

        scrollPane.addItem(BACK)
        val levels = OrderedMap<String, LevelDefinition>()
        MaverickLevels.all.values().filter { MaverickTitle.isExtraLevel(it) }.forEach { level ->
            val key = level.getFormattedName()
            scrollPane.addItem(key)
            levels.put(key, level)
        }

        scrollPane.keys.forEach { key ->
            buttons.put(key, object : IMenuButton {

                override fun onNavigate(direction: Direction, delta: Float) = scrollPane.navigate(key, direction)

                override fun onSelect(delta: Float): Boolean {
                    game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)

                    if (key == BACK) {
                        game.resetPlayerProgress()
                        game.setCurrentScreen(ScreenEnum.MAIN_MENU_SCREEN.name)
                    } else game.startExtraLevel(levels[key])

                    return true
                }
            })
        }
    }

    override fun show() {
        if (!initialized) init()
        GameLogger.debug(TAG, "show()")
        super.show()
        scrollPane.reset()
        game.getUiCamera().setToDefaultPosition()
        game.audio.playMusic(MaverickMusicAsset.MM3_SNAKE_MAN_MUSIC, true)
    }

    override fun render(delta: Float) {
        super.render(delta)

        scrollPane.update(delta, buttonKey)

        val batch = game.batch
        batch.projectionMatrix = game.getUiCamera().combined
        batch.begin()

        backgroundSprite.draw(batch)
        scrollPane.draw(batch, buttonKey)

        batch.end()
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
}
