package com.megaman.maverick.game.entities.megaman.behaviors

import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.Megaman
import com.maverick.game.engine.state.MegaEnhancement
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.weapons.currentWeaponPrevents
import com.maverick.game.engine.players.AButtonTask
import com.maverick.game.engine.players.SwimParams
import com.maverick.game.engine.players.aButtonTask
import com.maverick.game.engine.players.playerSwimBehavior

internal fun Megaman.swimBehavior(): IBehavior = playerSwimBehavior(
    this,
    SwimParams(
        time = MegamanValues.SWIM_TIMER,
        speed = {
            when {
                services.gameState.containsEnhancement(MegaEnhancement.JUMP_BOOST) ->
                    swimVel * MegaEnhancement.JUMP_BOOST_SCALAR

                else -> swimVel
            }
        },
        blocked = { currentWeaponPrevents(BehaviorType.SWIMMING) },
        canStart = { aButtonTask == AButtonTask.SWIM }
    )
)
