package com.maverick.game.engine.screens.levels.camera

import com.maverick.game.engine.camera.CameraSubject
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.entities.focus
import com.maverick.game.engine.entities.roomSubject
import com.maverick.game.engine.players.MegaPlayers

class PlayersCameraSubject(private val players: MegaPlayers, private val playersFocus: PlayersFocus?) {

    private val playerDrawOffset = PlayerDrawOffset(players)

    fun applyTo(subject: CameraSubject) {
        val lead = players.get(PlayerSlot(0))!!
        subject.set(playersFocus ?: lead.focus, playersFocus ?: lead.roomSubject, playersFocus ?: playerDrawOffset)
    }
}
