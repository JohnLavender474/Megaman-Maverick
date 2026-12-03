package com.megaman.maverick.game.entities.megaman.behaviors

import com.maverick.game.engine.behaviors.BehaviorType
import com.maverick.game.engine.behaviors.IBehavior
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.components.holdingAxe
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.weapons.currentWeaponPrevents
import com.maverick.game.engine.players.ClimbParams
import com.maverick.game.engine.players.aButtonTask
import com.maverick.game.engine.players.offGroundAButtonTask
import com.maverick.game.engine.players.playerClimbBehavior

internal fun Megaman.climbBehavior(): IBehavior = playerClimbBehavior(
    this,
    ClimbParams(
        speed = { MegamanValues.CLIMB_VEL * movementScalar },
        blocked = { currentWeaponPrevents(BehaviorType.CLIMBING) },
        feetGrabAllowed = { true },
        holdStill = { shooting || holdingAxe },
        leavesOnFloor = false,
        onStart = {
            aButtonTask = offGroundAButtonTask()
            canMakeLandSound = false
        },
        onEnd = { _ -> aButtonTask = offGroundAButtonTask() }
    )
)
