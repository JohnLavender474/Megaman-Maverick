package com.megaman.maverick.game.entities.megaman.components

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.components.require
import com.maverick.game.engine.entities.input
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.constants.MegaChargeStatus
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.constants.MegamanWallClimb
import com.megaman.maverick.game.entities.megaman.sprites.MegamanAnimationDefs
import com.megaman.maverick.game.entities.megaman.sprites.MegamanAnimations
import com.megaman.maverick.game.entities.megaman.weapons.currentLook
import com.megaman.maverick.game.players.heldByBlackHole

private const val AXE_THROW_KEY = "axe_throw"
private const val AXE_HOLD_KEY = "axe_hold"
internal const val RUN_AXE_HOLD_KEY = "run_$AXE_HOLD_KEY"

internal fun Megaman.onChangeAnimationKey(
    currentKey: String?, nextKey: String?, animations: OrderedMap<String, IAnimation>
) {
    // A time at the end of a frame still shows that frame, so the down climb also starts on the entry frame.
    if (isWallClimbCycleKey(nextKey)) animations[nextKey]?.let {
        val entry = MegamanAnimationDefs.WALL_CLIMB_ENTRY_INDEX
        when (wallClimb) {
            MegamanWallClimb.DOWN -> it.setCurrentTime((entry + 1) * MegamanAnimationDefs.WALL_CLIMB_FRAME_DUR)
            else -> it.setIndex(entry)
        }
    }

    // Special case for Axe Throw weapon: need to ensure that if Megaman is "shooting" (throwing),
    // then if the animation key changes, the new animation starts at the same time stamp as what
    // the current animation is at.
    if (currentLook.keepsAnimTimeAcrossKeys &&
        currentKey != null && nextKey != null &&
        (currentKey.contains(AXE_THROW_KEY) || currentKey.contains(AXE_HOLD_KEY))
    ) {
        val timeKey = currentKey.replace(AXE_HOLD_KEY, AXE_THROW_KEY)
        val time = if (holdingAxe) 0f else animations[timeKey]?.getCurrentTime()
        time?.let { t -> animations[nextKey]?.setCurrentTime(t) }
    }
}

private fun Megaman.isWallClimbCycleKey(key: String?) =
    key == MegamanAnimations.buildFullKey(MegamanAnimationDefs.WALL_CLIMB_KEY, currentWeapon)

internal fun Megaman.shouldUpdateAnimation(key: String, animation: IAnimation, delta: Float): Boolean {
    // Held by a black hole, the pain pose stays on its first frame: the other two are the white and black flashes.
    if (heldByBlackHole && key.contains("damaged")) {
        animation.setCurrentTime(0f)
        return false
    }
    if (isWallClimbCycleKey(key)) {
        when (wallClimb) {
            MegamanWallClimb.UP -> return true
            MegamanWallClimb.NONE -> return false
            MegamanWallClimb.DOWN -> {
                val duration = animation.getDuration()
                val time = (animation.getCurrentTime() - delta * movementScalar) % duration
                animation.setCurrentTime(if (time < 0f) time + duration else time)
                return false
            }
        }
    }
    if (!holdingAxe || !key.contains(AXE_THROW_KEY)) return true
    animation.setCurrentTime(0f)
    return false
}

internal fun Megaman.setAxeThrowAnimationToThrowFrame() {
    val animator = require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator
    val key = animator.currentKey ?: return
    when {
        key.contains(AXE_THROW_KEY) -> animator.currentAnimation?.setCurrentTime(MegamanValues.AXE_WINDUP_TIME)
        key.contains(AXE_HOLD_KEY) -> animator.animations[key.replace(AXE_HOLD_KEY, AXE_THROW_KEY)]
            ?.setCurrentTime(MegamanValues.AXE_WINDUP_TIME)
    }
}

internal fun Megaman.shouldEqualAnimKeysTriggerChange(key: String?): Boolean {
    // When the player is equipped with the Rodent Claws, then the animation should be
    // reset each time the player presses the SHOOT button EXCEPT when the player is
    // standing. This is because every slash sequence besides the STAND animation uses
    // the same animation repeatedly. Without this check, then Mega Man will appear to
    // be frozen still if the player rapid fires the SHOOT button.
    return key != null && currentLook.restartsSameKeyOnPress &&
        weaponsHandler.canFireWeapon(currentWeapon, MegaChargeStatus.NOT_CHARGED) &&
        input.isPressed(MegaControllerButton.B) &&
        key.contains("slash") && !key.contains("stand")
}

internal fun Megaman.postProcessAnimationKey(currentKey: String?, nextKey: String?): String? {
    if (currentKey?.contains("_shoot") == true && nextKey?.contains("needle_spin") == true) {
        shootAnimTimer.setToEnd()
        return currentKey.replace("_shoot", "")
    }

    return nextKey
}
