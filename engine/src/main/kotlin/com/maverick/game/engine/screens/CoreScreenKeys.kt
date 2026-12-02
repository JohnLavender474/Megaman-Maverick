package com.megaman.maverick.game.screens

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

object CoreScreenKeys {

    const val LEVEL_SCREEN = "LEVEL_SCREEN"
    const val GAME_OVER_SCREEN = "GAME_OVER_SCREEN"
    const val KEYBOARD_SETTINGS_SCREEN = "KEYBOARD_SETTINGS_SCREEN"
    const val CONTROLLER_SETTINGS_SCREEN = "CONTROLLER_SETTINGS_SCREEN"

    val all: Array<String> =
        gdxArrayOf(LEVEL_SCREEN, GAME_OVER_SCREEN, KEYBOARD_SETTINGS_SCREEN, CONTROLLER_SETTINGS_SCREEN)
}
