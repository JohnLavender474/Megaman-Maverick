package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.entities.state.PlayPhase
import com.maverick.game.engine.entities.state.PlayPhaseComponent
import com.maverick.game.engine.locks.MegaLockGroup
import com.maverick.game.engine.players.PlayerAButtonComponent

fun Megaman.addRuleComponents() {
    if (!hasComponent(LocksComponent::class)) addComponent(LocksComponent(MegaLockGroup.entries.size))
    if (!hasComponent(PlayPhaseComponent::class)) addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
    if (!hasComponent(PlayerAButtonComponent::class)) addComponent(PlayerAButtonComponent())
    addComponent(damageRecovery)
    addComponent(defineStunComponent())
    addComponent(defineFreezeComponent())
}
