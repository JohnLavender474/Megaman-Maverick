package com.megaman.maverick.game.players

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.controllers.MegaControllerButton

object PlayerValues {

    const val START_HEALTH = 14
    const val MAX_WEAPON_AMMO = 30

    const val DAMAGE_DURATION = 0.5f
    const val DAMAGE_RECOVERY_TIME = 1.5f
    const val DAMAGE_FLASH_DURATION = 0.05f

    const val HITS_TO_UNFREEZE = 3
    const val FROZEN_PUSH_DUR = 0.2f
    val BUTTONS_TO_UNFREEZE = gdxArrayOf(MegaControllerButton.B)
}
