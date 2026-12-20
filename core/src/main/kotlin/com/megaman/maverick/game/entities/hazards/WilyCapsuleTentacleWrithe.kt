package com.megaman.maverick.game.entities.hazards

import com.megaman.maverick.game.ConstVals

/**
 * How much one Wily capsule claw writhes, and its tell. A hanging claw writhes a little ([IDLE]), a claw that acts or
 * is warned fully ([BUSY]), a limp one not at all. The level eases toward its goal, so the full writhe never starts
 * at once: a [warn] at the start of an attack's tell raises it over [RAMP_UP_TIME], inside the shortest tell, and
 * shivers the chain's sprites for [SHIVER_TIME]. A warn ends when the claw starts to act, or after [WARN_HOLD]; a
 * claw that still acts at the warn (a chained attack's tell) keeps it until its next start.
 */
class WilyCapsuleTentacleWrithe {

    companion object {
        const val IDLE = 0.4f
        const val BUSY = 1f
        const val RAMP_UP_TIME = 0.8f
        const val RAMP_DOWN_TIME = 0.5f
        const val WARN_HOLD = 3f

        /** The tell's shiver: each part steps this far (game px, whole NES px) to one side, then the other. */
        const val SHIVER_TIME = 0.4f
        const val SHIVER_OFFSET = 2f * ConstVals.GAME_PX_PER_NES_PX
        const val SHIVER_STEP_TIME = 2f / 60f
    }

    /** The scale of the writhe, 0 (still) to [BUSY]. */
    var level = IDLE
        private set

    /** A [warn] holds: the claw is about to act. */
    var warned = false
        private set

    private var warnTime = 0f
    private var wasActing = false

    fun reset() {
        level = IDLE
        warned = false
        warnTime = 0f
        wasActing = false
    }

    fun warn() {
        warned = true
        warnTime = 0f
    }

    /**
     * @param acting the claw moves on its own (a stab, a lash, a held move, a return); its start ends a warn.
     * @param limp the claw hangs with no drift; it stops the writhe at once unless the claw acts or is warned.
     */
    fun update(delta: Float, acting: Boolean, limp: Boolean) {
        if (warned) {
            warnTime += delta
            if ((acting && !wasActing) || warnTime >= WARN_HOLD) warned = false
        }
        wasActing = acting
        val goal = when {
            acting || warned -> BUSY
            limp -> 0f
            else -> IDLE
        }
        level = when {
            goal == 0f -> 0f
            level < goal -> minOf(goal, level + (BUSY - IDLE) / RAMP_UP_TIME * delta)
            else -> maxOf(goal, level - (BUSY - IDLE) / RAMP_DOWN_TIME * delta)
        }
    }

    /** The side step (game px) of the part at [partIndex] for the tell's shiver; neighbours step opposite ways. */
    fun shiverOffsetX(partIndex: Int): Float {
        if (!warned || warnTime >= SHIVER_TIME) return 0f
        val step = (warnTime / SHIVER_STEP_TIME).toInt() + partIndex
        return if (step % 2 == 0) SHIVER_OFFSET else -SHIVER_OFFSET
    }
}
