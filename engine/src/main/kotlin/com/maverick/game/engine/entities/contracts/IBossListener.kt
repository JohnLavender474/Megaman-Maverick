package com.maverick.game.engine.entities.contracts

interface IBossListener : IMegaGameEntity {

    fun onBossDefeated(boss: AbstractBoss) {
        destroy()
    }
}
