package com.megaman.maverick.game.entities.megaman.behaviors

import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.entities.isBehaviorActive
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.leftSideFixture
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_SIZE
import com.megaman.maverick.game.entities.megaman.components.getSpriteXTranslation
import com.megaman.maverick.game.entities.megaman.components.getSpriteYTranslation
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.constants.MegamanWallClimb
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.entities.megaman.weapons.currentWeaponPrevents
import com.megaman.maverick.game.entities.rightSideFixture
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.players.AButtonTask
import com.megaman.maverick.game.players.WallSlideParams
import com.megaman.maverick.game.players.aButtonTask
import com.megaman.maverick.game.players.playerWallSlideBehavior
import com.megaman.maverick.game.players.setAirDashTaskOutOfWater
import com.megaman.maverick.game.players.upSign
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getTouchedSideBlocks
import com.megaman.maverick.game.world.body.isSensing

private const val CLAW_HEIGHT_ABOVE_SPRITE_BASE = MEGAMAN_SPRITE_SIZE * (29f / 48f)
private const val WALL_TOP_TOLERANCE = 0.01f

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
        onAct = { delta ->
            aButtonTask = AButtonTask.JUMP
            val climb = wallClimbInput()
            if (wallClimb == MegamanWallClimb.NONE && climb != MegamanWallClimb.NONE) wallClimbStartTimer.reset()
            wallClimb = climb
            if (climb != MegamanWallClimb.NONE) wallClimbStartTimer.update(delta * movementScalar)
            when {
                currentWeapon == MegamanWeapons.RODENT_CLAWS -> gripWall(delta)
                else -> {
                    wallClimbBlocked = false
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
            wallClimbBlocked = false
            setAirDashTaskOutOfWater()
        }
    )
)

/** The start animation plays in place before the climb moves; releasing the climb input cancels it. */
internal val Megaman.wallClimbStarting: Boolean
    get() = wallClimb != MegamanWallClimb.NONE && !wallClimbStartTimer.isFinished()

private fun Megaman.wallClimbInput(): MegamanWallClimb {
    if (currentWeapon != MegamanWeapons.RODENT_CLAWS || shooting) return MegamanWallClimb.NONE
    val up = input.isPressed(MegaControllerButton.UP)
    val down = input.isPressed(MegaControllerButton.DOWN)
    return when {
        up && !down -> MegamanWallClimb.UP
        down && !up -> MegamanWallClimb.DOWN
        else -> MegamanWallClimb.NONE
    }
}

private fun Megaman.gripWall(delta: Float) {
    val speed = MegamanValues.WALL_CLIMB_SPEED * ConstVals.PPM * movementScalar
    wallClimbBlocked = false
    val climb = when {
        wallClimbStarting -> 0f
        wallClimb == MegamanWallClimb.UP -> {
            val room = clawRoomToWallTop()
            wallClimbBlocked = room <= WALL_TOP_TOLERANCE * ConstVals.PPM
            if (room < speed * delta) room / delta else speed
        }
        wallClimb == MegamanWallClimb.DOWN -> -speed
        else -> 0f
    }
    val velocity = climb * direction.upSign()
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

/** The claws climb only on a block that the side sensor touches, so a different block above does not extend a wall. */
private fun Megaman.clawRoomToWallTop(): Float {
    val wallSide = if (isFacing(Facing.LEFT)) rightSideFixture else leftSideFixture
    val bounds = GameObjectPools.fetch(GameRectangle::class)
    var wallTop = Float.NEGATIVE_INFINITY
    for (block in wallSide.getTouchedSideBlocks()) {
        if (!block.isActive()) continue
        GravityFrame.toLocal(direction, block.getShape().getBoundingRectangle(bounds), bounds)
        wallTop = maxOf(wallTop, bounds.getMaxY())
    }
    GravityFrame.toLocal(direction, body.getBounds(), bounds)
    return (wallTop - bounds.getY() - clawHeight()).coerceAtLeast(0f)
}

private fun Megaman.clawHeight(): Float {
    val spriteTranslation = if (direction.isVertical()) getSpriteYTranslation() else getSpriteXTranslation()
    return (CLAW_HEIGHT_ABOVE_SPRITE_BASE + direction.upSign() * spriteTranslation) * ConstVals.PPM
}
