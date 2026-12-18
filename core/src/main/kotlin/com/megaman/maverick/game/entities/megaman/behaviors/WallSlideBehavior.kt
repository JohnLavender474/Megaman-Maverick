package com.megaman.maverick.game.entities.megaman.behaviors

import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.entities.isBehaviorActive
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.constants.MegamanWallClimb
import com.megaman.maverick.game.entities.megaman.weapons.currentWeaponPrevents
import com.megaman.maverick.game.players.AButtonTask
import com.megaman.maverick.game.players.WallSlideParams
import com.megaman.maverick.game.players.aButtonTask
import com.megaman.maverick.game.players.playerWallSlideBehavior
import com.megaman.maverick.game.players.setAirDashTaskOutOfWater
import com.megaman.maverick.game.players.upSign
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing

internal fun Megaman.wallSlideBehavior(): IBehavior = playerWallSlideBehavior(
    this,
    WallSlideParams(
        blocked = {
            body.isSensing(BodySense.FEET_ON_SAND) || isBehaviorActive(BehaviorType.JETPACKING) ||
                !wallSlideNotAllowedTimer.isFinished() || currentWeaponPrevents(BehaviorType.WALL_SLIDING) ||
                !wallJumpTimer.isFinished()
        },
        allowedWhileJumping = { false },
        holdsWithoutInput = { false },
        onStart = {
            aButtonTask = AButtonTask.JUMP
            wallClimb = MegamanWallClimb.NONE
        },
        onAct = {
            aButtonTask = AButtonTask.JUMP
            wallClimb = wallClimbInput()
            when {
                currentWeapon.gripsWall -> gripWall()
                else -> {
                    val friction = MegamanValues.WALL_SLIDE_FRICTION_TO_APPLY * ConstVals.PPM
                    when {
                        direction.isVertical() -> body.physics.frictionOnSelf.y = friction
                        else -> body.physics.frictionOnSelf.x = friction
                    }
                }
            }
        },
        onEnd = {
            wallClimb = MegamanWallClimb.NONE
            setAirDashTaskOutOfWater()
        }
    )
)

private fun Megaman.wallClimbInput(): MegamanWallClimb {
    if (!currentWeapon.gripsWall || shooting) return MegamanWallClimb.NONE
    val up = input.isPressed(MegaControllerButton.UP)
    val down = input.isPressed(MegaControllerButton.DOWN)
    return when {
        up && !down -> MegamanWallClimb.UP
        down && !up -> MegamanWallClimb.DOWN
        else -> MegamanWallClimb.NONE
    }
}

private fun Megaman.gripWall() {
    val step = when (wallClimb) {
        MegamanWallClimb.UP -> 1f
        MegamanWallClimb.DOWN -> -1f
        MegamanWallClimb.NONE -> 0f
    }
    val velocity = step * direction.upSign() * MegamanValues.WALL_CLIMB_SPEED * ConstVals.PPM
    when {
        direction.isVertical() -> {
            body.physics.velocity.y = velocity
            body.physics.frictionOnSelf.y = 0f
        }
        else -> {
            body.physics.velocity.x = velocity
            body.physics.frictionOnSelf.x = 0f
        }
    }
    body.physics.gravityOn = false
}
