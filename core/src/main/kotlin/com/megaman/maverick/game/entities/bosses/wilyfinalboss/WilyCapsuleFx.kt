package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals

/** The capsule's effect strips (phases 2 and 3), under `phase_2/`; each frame is a cell of the strip, left to right. */
enum class WilyCapsuleFxStrip(val key: String, val frameWidth: Int, val frameHeight: Int, val frames: Int) {
    JET_IDLE("phase_2/thrusters/idle", 16, 26, 2),
    JET_BURST("phase_2/thrusters/burst", 16, 26, 2),
    HIT_SPARK("phase_2/fx/hit_spark", 40, 40, 4),
    DAMAGE_SMOKE("phase_2/fx/damage_smoke", 32, 32, 6),
    BACKFIRE("phase_2/fx/backfire", 32, 32, 4)
}

/**
 * The capsule's thruster jets and damage effects (phases 2 and 3), in the capsule frame (NES px from its top left, y
 * down; the boss draws at 2 game px per NES px): the two jets under the hull, a hit spark where a shot hit, and damage
 * smoke and backfire that come more often as the boss loses health. The smoke is released where it spawns; the spark
 * and the backfire stay on the capsule. The boss owns visibility; this holds only the clocks and the spawns.
 */
class WilyCapsuleFx {

    companion object {
        const val JET_FRAME_DUR = 0.05f
        const val SPARK_FRAME_DUR = 0.05f
        const val SMOKE_FRAME_DUR = 0.1f
        const val BACKFIRE_FRAME_DUR = 0.05f

        /** Each jet cell's top left in the frame, left jet then right jet. */
        val JET_CELLS = intArrayOf(42, 100, 70, 100)

        /** Where the spark centers when the hit has no point on the capsule. */
        const val SPARK_FALLBACK_X = 64
        const val SPARK_FALLBACK_Y = 65

        /** The smoke vents, left then right; the smoke cell's pivot (16, 26) goes on the vent. */
        val SMOKE_VENTS = intArrayOf(42, 76, 83, 78)
        const val SMOKE_PIVOT_X = 16
        const val SMOKE_PIVOT_Y = 26

        /** The jet nozzles, left then right; the backfire cell's pivot (16, 4) goes on the nozzle. */
        val NOZZLES = intArrayOf(50, 108, 78, 108)
        const val BACKFIRE_PIVOT_X = 16
        const val BACKFIRE_PIVOT_Y = 4

        /**
         * The share of the phase's health lost from which each effect starts, and its seconds between spawns there and
         * at no health left; between, the gap shrinks in a line.
         */
        const val SMOKE_DAMAGE_START = 0.25f
        const val SMOKE_GAP_START = 1.2f
        const val SMOKE_GAP_END = 0.3f
        const val BACKFIRE_DAMAGE_START = 0.5f
        const val BACKFIRE_GAP_START = 1.6f
        const val BACKFIRE_GAP_END = 0.5f

        /** The most smoke puffs in the air at once: a puff lives 0.6 s, the shortest gap is 0.3 s. */
        const val SMOKE_SLOTS = 3

        /**
         * The seconds between spawns of an effect at [damage] (share of health lost), or a negative value below
         * [start].
         */
        fun gap(damage: Float, start: Float, gapStart: Float, gapEnd: Float): Float {
            if (damage < start) return -1f
            val t = ((damage - start) / (1f - start)).coerceIn(0f, 1f)
            return gapStart + (gapEnd - gapStart) * t
        }
    }

    /** The spark's center in world game px, and its age; a negative age shows no spark. */
    val sparkCenter = Vector2()
    var sparkAge = -1f
        private set

    /** Each smoke puff's pivot in world game px, and its age; a negative age shows no puff. */
    val smokePivots = Array(SMOKE_SLOTS) { Vector2() }
    val smokeAges = FloatArray(SMOKE_SLOTS) { -1f }

    /** Each nozzle's backfire age, left then right; a negative age shows none. */
    val backfireAges = floatArrayOf(-1f, -1f)

    var jetClock = 0f
        private set

    private var smokeClock = 0f
    private var backfireClock = 0f
    private var nextVent = 0
    private var nextNozzle = 0

    fun reset() {
        sparkAge = -1f
        smokeAges.fill(-1f)
        backfireAges.fill(-1f)
        jetClock = 0f
        smokeClock = 0f
        backfireClock = 0f
        nextVent = 0
        nextNozzle = 0
    }

    /** A shot hit the capsule at [x], [y] (world game px): the spark starts over there. */
    fun hit(x: Float, y: Float) {
        sparkCenter.set(x, y)
        sparkAge = 0f
    }

    /**
     * Ages the effects and spawns smoke and backfire for [damage] (share of the phase's health lost); [frameTopLeft] is
     * the capsule frame's top left in world game px, where a new puff is released. With [backfires] false (the jets are
     * off) no backfire spawns and its clock holds.
     */
    fun update(delta: Float, damage: Float, frameTopLeft: Vector2, backfires: Boolean) {
        jetClock = (jetClock + delta) % (JET_FRAME_DUR * WilyCapsuleFxStrip.JET_IDLE.frames)
        if (sparkAge >= 0f) {
            sparkAge += delta
            if (sparkAge >= SPARK_FRAME_DUR * WilyCapsuleFxStrip.HIT_SPARK.frames) sparkAge = -1f
        }
        for (i in 0 until SMOKE_SLOTS) if (smokeAges[i] >= 0f) {
            smokeAges[i] += delta
            if (smokeAges[i] >= SMOKE_FRAME_DUR * WilyCapsuleFxStrip.DAMAGE_SMOKE.frames) smokeAges[i] = -1f
        }
        for (i in 0..1) if (backfireAges[i] >= 0f) {
            backfireAges[i] += delta
            if (backfireAges[i] >= BACKFIRE_FRAME_DUR * WilyCapsuleFxStrip.BACKFIRE.frames) backfireAges[i] = -1f
        }

        val smokeGap = gap(
            damage = damage,
            start = SMOKE_DAMAGE_START,
            gapStart = SMOKE_GAP_START,
            gapEnd = SMOKE_GAP_END
        )
        if (smokeGap < 0f) smokeClock = 0f else {
            smokeClock += delta
            if (smokeClock >= smokeGap) {
                smokeClock = 0f
                spawnSmoke(frameTopLeft)
            }
        }

        val backfireGap = gap(
            damage = damage,
            start = BACKFIRE_DAMAGE_START,
            gapStart = BACKFIRE_GAP_START,
            gapEnd = BACKFIRE_GAP_END
        )
        if (backfireGap < 0f) backfireClock = 0f else if (backfires) {
            backfireClock += delta
            if (backfireClock >= backfireGap) {
                backfireClock = 0f
                backfireAges[nextNozzle] = 0f
                nextNozzle = 1 - nextNozzle
            }
        }
    }

    private fun spawnSmoke(frameTopLeft: Vector2) {
        var slot = 0
        for (i in 1 until SMOKE_SLOTS) if (smokeAges[i] < 0f && smokeAges[slot] >= 0f) slot = i
        if (smokeAges[slot] >= 0f) for (i in 1 until SMOKE_SLOTS) if (smokeAges[i] > smokeAges[slot]) slot = i
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        smokePivots[slot].set(
            frameTopLeft.x + SMOKE_VENTS[nextVent * 2] * px,
            frameTopLeft.y - SMOKE_VENTS[nextVent * 2 + 1] * px
        )
        smokeAges[slot] = 0f
        nextVent = 1 - nextVent
    }

    fun jetFrame() = (jetClock / JET_FRAME_DUR).toInt().coerceAtMost(WilyCapsuleFxStrip.JET_IDLE.frames - 1)

    /** The frame of an effect at [age], or -1 when [age] is negative. */
    fun frame(strip: WilyCapsuleFxStrip, age: Float): Int {
        if (age < 0f) return -1
        val duration = when (strip) {
            WilyCapsuleFxStrip.HIT_SPARK -> SPARK_FRAME_DUR
            WilyCapsuleFxStrip.DAMAGE_SMOKE -> SMOKE_FRAME_DUR
            WilyCapsuleFxStrip.BACKFIRE -> BACKFIRE_FRAME_DUR
            else -> JET_FRAME_DUR
        }
        return (age / duration).toInt().coerceAtMost(strip.frames - 1)
    }
}
