package com.megaman.maverick.game.entities.megaman.sprites

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.components.require
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.locks.LocksComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.behaviors.wallClimbStarting
import com.megaman.maverick.game.entities.megaman.constants.MegamanPushPose
import com.megaman.maverick.game.entities.megaman.constants.MegamanWallClimb
import com.megaman.maverick.game.players.bodyOverGround
import com.megaman.maverick.game.players.heldByBlackHole
import com.megaman.maverick.game.entities.megaman.components.fullyCharged
import com.megaman.maverick.game.entities.megaman.components.halfCharged
import com.megaman.maverick.game.entities.megaman.components.holdingAxe
import com.megaman.maverick.game.entities.special.PipePortal
import com.megaman.maverick.game.entities.state.frozen
import com.megaman.maverick.game.entities.state.roomTransitionPaused
import com.megaman.maverick.game.entities.state.running
import com.megaman.maverick.game.entities.state.stunned
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.entities.state.teleporter
import com.megaman.maverick.game.entities.state.teleporting
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.entities.megaman.weapons.currentLook

const val MEGAMAN_ANIM_KEY_SUPPLIER_TAG = "MEGA_MAN_ANIM_KEY_SUPPLIER"

internal class SuffixedAnimationKeys(private val suffix: String) {

    private val keys = ObjectMap<String, String>()

    fun keyFor(baseKey: String): String = keys.get(baseKey) ?: (baseKey + suffix).also { keys.put(baseKey, it) }
}

private val SHOOT_KEYS = SuffixedAnimationKeys("_shoot")
private val CHARGE_FULL_KEYS = SuffixedAnimationKeys("_charge_full")
private val CHARGE_HALF_KEYS = SuffixedAnimationKeys("_charge_half")

private val PIPE_PORTAL_ENTERING_KEYS =
    Direction.entries.map { "pipe_portal_entering_${it.name.lowercase()}" }.toTypedArray()
private val PIPE_PORTAL_EXITING_KEYS =
    Direction.entries.map { "pipe_portal_exiting_${it.name.lowercase()}" }.toTypedArray()

fun Megaman.getAnimationKey(priorAnimKey: String?) = when {
    roomTransitionPaused -> null

    priorAnimKey != null && services.levelState.roomTransition -> {
        var key = priorAnimKey
        if (key.contains("stand")) key = key.replace("stand", "run")
        if (key.contains("slip")) key = key.replace("slip", "run")
        if (key.contains("brace")) key = key.replace("brace", "run")
        key
    }

    services.gameCamera.rotating -> amendKey(if (damaged) "damaged" else "jump")

    !inPlay -> "spawn"

    frozen -> "frozen"

    stunned -> "stunned"

    damaged || heldByBlackHole -> "damaged"

    ridingSandTornado -> "spin"

    teleporting && teleporter is PipePortal -> {
        val pipePortal = teleporter as PipePortal

        val keys = when {
            pipePortal.isEntering(this) -> PIPE_PORTAL_ENTERING_KEYS
            pipePortal.isExiting(this) -> PIPE_PORTAL_EXITING_KEYS
            else -> PIPE_PORTAL_ENTERING_KEYS
        }

        val direction = pipePortal.direction.getOpposite()

        keys[direction.ordinal]
    }

    isBehaviorActive(BehaviorType.JETPACKING) -> amendKey("jetpack")

    isBehaviorActive(BehaviorType.CLIMBING) -> {
        val ladder = body.getProperty(ConstKeys.LADDER, IBodyEntity::class)
        val inLadder = ladder != null && ladder.body.getBounds().contains(body.getCenter())

        when {
            !inLadder && !shooting && !holdingAxe -> amendKey("climb_finish")
            else -> {
                val movement = if (direction.isHorizontal()) body.physics.velocity.x else body.physics.velocity.y
                val key = if (movement != 0f) "climb" else "climb_still"
                amendKey(key)
            }
        }
    }

    isBehaviorActive(BehaviorType.AIR_DASHING) -> amendKey(currentLook.airDashKey)

    isBehaviorActive(BehaviorType.CROUCHING) -> amendKey("crouch")

    isBehaviorActive(BehaviorType.GROUND_SLIDING) -> amendKey("groundslide")

    isBehaviorActive(BehaviorType.WALL_SLIDING) -> amendKey(wallSlideKey())

    isBehaviorActive(BehaviorType.SWIMMING) -> amendKey("swim")

    isBehaviorActive(BehaviorType.JUMPING) || !bodyOverGround -> amendKey("jump")

    running -> amendKey("run")

    slipSliding -> amendKey("slip")

    pushPose == MegamanPushPose.BRACE -> braceKey()

    else -> amendKey("stand")
}

private fun Megaman.wallSlideKey() = when {
    wallClimbStarting -> MegamanAnimationDefs.WALL_CLIMB_START_KEY
    wallClimbBlocked -> MegamanAnimationDefs.WALL_CLIMB_BLOCKED_KEY
    wallClimb != MegamanWallClimb.NONE -> MegamanAnimationDefs.WALL_CLIMB_KEY
    else -> "wallslide"
}

internal val Megaman.ridingSandTornado: Boolean
    get() = require(LocksComponent::class).getLockGroup(MegaLockGroup.MOVEMENT).isLockedBy(MegaLockReason.SAND_TORNADO)

private fun Megaman.braceKey() = when {
    (shooting || holdingAxe) && currentLook.shootKey == null -> "brace_shoot"
    shooting || holdingAxe || fullyCharged || halfCharged -> amendKey("stand")
    else -> "brace"
}

fun Megaman.amendKey(baseKey: String) = when {
    shooting || holdingAxe -> currentLook.shootKey?.invoke(this, baseKey)
        ?: if (baseKey == "jump" && isProperty("${ConstKeys.SHOOT}_${ConstKeys.DOWN}", true)) "jump_shoot_down"
        else SHOOT_KEYS.keyFor(baseKey)

    baseKey == "jump" &&
        input.isPressed(MegaControllerButton.DOWN) &&
        currentLook.jumpDownChargeKeys -> {
        if (fullyCharged) "jump_down_charge_full"
        else if (halfCharged) "jump_down_charge_half"
        else "jump_down"
    }
    fullyCharged -> CHARGE_FULL_KEYS.keyFor(baseKey)
    halfCharged -> CHARGE_HALF_KEYS.keyFor(baseKey)
    else -> baseKey
}

