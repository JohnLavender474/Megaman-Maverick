package com.megaman.maverick.game.screens.other

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.screens.BaseScreen
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.controllers.MegaControllerButton
import com.maverick.game.engine.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.screens.ScreenEnum
import com.maverick.game.engine.utils.extensions.setToDefaultPosition

class SimpleInitGameScreen(private val game: MegamanMaverickGame) : BaseScreen(), Initializable {

    companion object {
        const val TAG = "SimpleInitGameScreen"
    }

    private lateinit var startGameText: MegaFontHandle
    private val uiCamera = game.getUiCamera()
    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) {
            GameLogger.debug(TAG, "init(): already initialized, do nothing")
            return
        }

        initialized = true

        startGameText = MegaFontHandle(
            "PRESS ENTER TO START GAME",
            positionX = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f,
            positionY = ConstVals.VIEW_HEIGHT * ConstVals.PPM / 2f
        )

        GameLogger.debug(TAG, "init(): initialized")
    }

    override fun show() {
        GameLogger.debug(TAG, "show()")
        if (!initialized) init()
        super.show()
        uiCamera.setToDefaultPosition()
    }

    override fun render(delta: Float) {
        super.render(delta)

        game.batch.projectionMatrix = uiCamera.combined
        game.batch.begin()
        startGameText.draw(game.batch)
        game.batch.end()

        if (game.players.menuInput.let {
                it.isJustReleased(MegaControllerButton.START) ||
                    it.isJustReleased(MegaControllerButton.A) ||
                    it.isJustReleased(MegaControllerButton.B)
            }
        ) {
            GameLogger.debug(TAG, "render(): set to next screen")
            game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
            game.setCurrentScreen(ScreenEnum.LOGO_SCREEN.name)
        }
    }
}
