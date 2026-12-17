package com.megaman.maverick.game.fights

fun interface Lease {

    fun release()
}

enum class FightLease { WORLD_SKIP, HEALTH_BAR }
