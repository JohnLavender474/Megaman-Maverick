package com.megaman.maverick.game.entities.megaman.behaviors

import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.entities.isBehaviorActive
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.maverick.game.engine.controllers.MegaControllerButton
import com.maverick.game.engine.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.Megaman
import com.maverick.game.engine.state.MegaEnhancement
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.weapons.currentWeaponPrevents
import com.maverick.game.engine.players.AButtonTask
import com.maverick.game.engine.players.JumpParams
import com.maverick.game.engine.players.aButtonTask
import com.maverick.game.engine.players.playerJumpBehavior

internal fun Megaman.jumpBehavior(): IBehavior = playerJumpBehavior(
    this,
    JumpParams(
        canStart = { aButtonTask == AButtonTask.JUMP },
        blocked = { currentWeaponPrevents(BehaviorType.JUMPING) },
        jumpSpeed = {
            when {
                services.gameState.containsEnhancement(MegaEnhancement.JUMP_BOOST) ->
                    jumpVel * MegaEnhancement.JUMP_BOOST_SCALAR

                else -> jumpVel
            }
        },
        wallJumpSpeed = { wallJumpVel },
        wallJumpHorizontal = MegamanValues.WALL_JUMP_HORIZONTAL,
        wallJumpAllowed = { isBehaviorActive(BehaviorType.WALL_SLIDING) },
        ignoreRelease = { false },
        startPressed = { input.isJustPressed(MegaControllerButton.A) },
        downBlocksGroundJump = true,
        endKeepsFall = false,
        onJump = {
            if (services.levelState.isInMarioLevel)
                requestToPlaySound(MaverickSoundAsset.SMB3_JUMP_SOUND, false)
            canMakeLandSound = true
        }
    )
)
