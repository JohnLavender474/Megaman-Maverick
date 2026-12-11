package com.megaman.maverick.game.screens.levels.stats

import kotlin.math.max

/** Tracks the bits that a health bar lost to damage, which show red for FLASH_TIME before they go. */
class HudBarDamageFlash {

    companion object {
        const val FLASH_TIME = 0.5f
        const val BLINK_TIME = 0.1f
    }

    /** The exclusive end index of the deducted bits; they run from the current count to this index. */
    var deductedBitsEnd = 0
        private set

    val active: Boolean
        get() = deductedBitsEnd > lastCount

    /** False during the off phases of the blink: the deducted bits are not drawn then. */
    val deductedBitsShown: Boolean
        get() = active && (time / BLINK_TIME).toInt() % 2 == 0

    private var lastCount = 0
    private var hasCount = false
    private var time = 0f

    fun reset() {
        deductedBitsEnd = 0
        hasCount = false
        time = 0f
    }

    fun update(delta: Float, count: Int) {
        if (hasCount && count < lastCount) {
            deductedBitsEnd = if (active) max(deductedBitsEnd, lastCount) else lastCount
            time = 0f
        }
        hasCount = true
        lastCount = count

        if (!active) {
            deductedBitsEnd = 0
            return
        }
        time += delta
        if (time >= FLASH_TIME) deductedBitsEnd = 0
    }
}
