package com.maverick.game.engine.players

import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.entities.special.PipePortal
import com.maverick.game.engine.entities.state.frozen
import com.maverick.game.engine.entities.state.inPlay
import com.maverick.game.engine.entities.state.teleporter
import com.maverick.game.engine.entities.state.teleporting

fun MegaPlayer.applyHideAndFlash(sprite: GameSprite) {
    sprite.setAlpha(if (damageRecovery.flash) 0f else 1f)
    sprite.hidden = shouldHideSprite()
}

private fun MegaPlayer.shouldHideSprite(): Boolean {
    if (frozen) return false
    if (!inPlay) return true
    return teleporting && teleporter !is PipePortal
}
