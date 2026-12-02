package com.maverick.game.engine.fights

fun interface Lease {

    fun release()
}

enum class FightLease { WORLD_HOLD, HEALTH_BAR }
