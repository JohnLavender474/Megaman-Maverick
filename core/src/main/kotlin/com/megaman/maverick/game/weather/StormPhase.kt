package com.megaman.maverick.game.weather

import com.megaman.maverick.game.world.push.PushHazardPhase

enum class StormPhase(val hazardPhase: PushHazardPhase) {
    CALM(PushHazardPhase.CLEAR),
    TELEGRAPH(PushHazardPhase.WARNING),
    GUST(PushHazardPhase.ACTIVE)
}
