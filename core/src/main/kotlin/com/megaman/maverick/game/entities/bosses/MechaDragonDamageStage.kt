package com.megaman.maverick.game.entities.bosses

internal enum class MechaDragonDamageStage(val keySuffix: String) {
    NONE(""),
    HURT("_hurt"),
    PANIC("_panic");

    companion object {
        const val HURT_HEALTH_RATIO = 0.5f
        const val PANIC_HEALTH_RATIO = 0.25f

        fun of(healthRatio: Float) = when {
            healthRatio <= PANIC_HEALTH_RATIO -> PANIC
            healthRatio <= HURT_HEALTH_RATIO -> HURT
            else -> NONE
        }
    }
}
