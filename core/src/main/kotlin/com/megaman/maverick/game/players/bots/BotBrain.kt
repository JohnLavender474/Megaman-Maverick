package com.megaman.maverick.game.players.bots

import com.maverick.game.engine.input.InputFrame

interface BotBrain {

    fun held(leaderFrame: InputFrame, delta: Float): Long

    fun reset()
}
