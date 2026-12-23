package com.megaman.maverick.game.players

import com.maverick.game.engine.components.require
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.IPlayer
import com.megaman.maverick.game.entities.state.*
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.state.SessionRules

// TODO: stun, freeze and damage can become MOVEMENT lock reasons, so that this rule reads only the lock (item 126)
val MegaPlayer.playerCanMove: Boolean
    get() = canMove()

internal fun MegaPlayer.canMove(except: MegaLockReason? = null): Boolean {
    val movementLocks = require(LocksComponent::class).getLockGroup(MegaLockGroup.MOVEMENT)
    val locked = if (except == null) movementLocks.isLocked() else movementLocks.isLockedExcept(except)
    val stun = require(StunComponent::class)
    val freeze = require(FreezeComponent::class)
    return !locked && !stun.stunned && !damaged && !freeze.frozen
}

val MegaPlayer.playerCanAttack: Boolean
    get() = inPlay && !stunned && !damaged && !teleporting && !frozen &&
        !services.gameCamera.rotating && !services.levelState.roomTransition

fun IPlayer.playerAllowsDamageFrom(damager: IDamagerEntity, rules: SessionRules) =
    existenceState.liveAfterUpdate && friendlyFireAllowsDamageFrom(damager, rules)

/** No liveness check: for a player that is not live, ask this about the player it will be again. */
// TODO: the owner chain of rootPlayer goes 2 levels deep (item 030)
fun IPlayer.friendlyFireAllowsDamageFrom(damager: IDamagerEntity, rules: SessionRules): Boolean {
    val source = damager.rootPlayer ?: return true
    return source != this && rules.friendlyFire
}
