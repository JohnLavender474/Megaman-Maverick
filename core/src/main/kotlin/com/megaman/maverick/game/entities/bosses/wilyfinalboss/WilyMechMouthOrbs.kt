package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.max

/**
 * The set patterns of the mouth orbs of phase 3. [AIMED_FAN]: volleys centered on Mega Man, every other one with its gap
 * on him. [ALTERNATING_GAPS]: a fixed curtain whose gaps move by half a step each volley. [SWEEP]: one orb after another
 * from one side to the other, and back between the first ones in hard mode.
 *
 * The other patterns lob heavy orbs that land and burst (`WilyMechBurstOrb`, [WilyMechLobs]). [LOB_PAIR]: two at once,
 * one on Mega Man and one on the other side of the room. [LOB_WALK]: a line of landings from the side away from him to
 * the other wall. [LOB_SPLITTER]: a big one on him that breaks into two more orbs, and one more aimed orb in hard mode.
 *
 * [ELECTRIC_AND_FAN] has its own card: an electric orb (`WilyMechElectricOrb`) and a volley of the [AIMED_FAN] take turns.
 */
enum class WilyMechMouthPattern(val lobs: Boolean) {
    AIMED_FAN(lobs = false),
    ALTERNATING_GAPS(lobs = false),
    SWEEP(lobs = false),
    LOB_PAIR(lobs = true),
    LOB_WALK(lobs = true),
    LOB_SPLITTER(lobs = true),
    ELECTRIC_AND_FAN(lobs = false)
}

/**
 * The clock of a mouth pattern: it runs only while the jaw plate is fully open, and every pattern ends within
 * [WilyMechJawPlate.OPEN_DUR], but the electric one, whose card holds the plate open for
 * [electricOpenDuration]. The first shot comes [WilyVolleyWarmUp.LEAD] after the plate is open, behind the mouth glow of
 * phase 1.
 *
 * @param fire Shoots one orb: its angle in degrees to the right of straight down, or of the line to Mega Man when the
 * second value is true.
 * @param lob Lobs the orbs of one shot of a lob pattern: the shot's index, the count of shots, and true when the
 * pattern starts at the left wall.
 * @param shootElectricOrb Shoots one electric orb: its index in the pattern.
 */
class WilyMechMouthOrbs(
    private val fire: (Float, Boolean) -> Unit,
    private val lob: (Int, Int, Boolean) -> Unit,
    private val shootElectricOrb: (Int) -> Unit
) {

    companion object {
        /** Tiles per second; a pellet flies at most 10. */
        const val SPEED = 7.5f
        const val SPEED_HARD = 9f

        private const val FAN_STEP = 20f
        private const val FAN_VOLLEYS = 3
        private const val FAN_VOLLEYS_HARD = 4
        private const val FAN_INTERVAL = 0.8f
        private const val FAN_INTERVAL_HARD = 0.6f

        private const val GAPS_STEP = 20f
        private const val GAPS_VOLLEYS = 4
        private const val GAPS_VOLLEYS_HARD = 5
        private const val GAPS_INTERVAL = 0.65f
        private const val GAPS_INTERVAL_HARD = 0.5f

        /** The stream's step leaves more than Mega Man's width between two orbs on the floor under the mouth. */
        private const val SWEEP_STEP = 16f
        private const val SWEEP_ORBS = 10
        private const val SWEEP_INTERVAL = 0.2f
        private const val SWEEP_INTERVAL_HARD = 0.12f

        private const val PAIRS = 2
        private const val PAIRS_HARD = 3
        private const val PAIR_INTERVAL = 1.5f
        private const val PAIR_INTERVAL_HARD = 1.1f

        private const val WALK_ORBS = 4
        private const val WALK_ORBS_HARD = 5
        private const val WALK_INTERVAL = 0.55f
        private const val WALK_INTERVAL_HARD = 0.45f

        private const val SPLITTER_SHOTS = 1
        private const val SPLITTER_SHOTS_HARD = 2
        private const val SPLITTER_INTERVAL = 1.3f

        /**
         * From an electric orb to the volley, and from that to the next orb. The pillar of an orb is out 1.75 s (hard
         * 1.5 s) after its shot at the latest, and its fade is harmless, so it never burns while the next orb flies.
         */
        private const val ELECTRIC_INTERVAL = 0.95f
        private const val ELECTRIC_INTERVAL_HARD = 0.75f

        /** From the last shot to the plate's close: the mouth barrel is down by then. */
        private const val ELECTRIC_CLOSE_DELAY = 0.5f
    }

    var active = false
        private set
    var pattern = WilyMechMouthPattern.AIMED_FAN
        private set

    private var firesHardVersion = false
    private var sweepSign = 1f
    private var clock = 0f
    private var shotsFired = 0
    private var electricShots = 0

    val lastShotWasElectric: Boolean
        get() = shotsFired > 0 && isElectric(shotsFired - 1)

    /** @param sweepsFromLeft where a sweep or a walk starts: away from Mega Man, so that he sees it come. */
    fun start(pattern: WilyMechMouthPattern, hardMode: Boolean, sweepsFromLeft: Boolean) {
        active = true
        this.pattern = pattern
        firesHardVersion = hardMode
        sweepSign = if (sweepsFromLeft) 1f else -1f
        clock = 0f
        shotsFired = 0
    }

    /** Starts [WilyMechMouthPattern.ELECTRIC_AND_FAN] with [shots] orbs and volleys in all, an orb first. */
    fun startElectric(shots: Int, hardMode: Boolean) {
        start(
            pattern = WilyMechMouthPattern.ELECTRIC_AND_FAN,
            hardMode = hardMode,
            sweepsFromLeft = true
        )
        electricShots = shots
    }

    /** How long the plate stays open for the electric pattern that was started; never shorter than for the others. */
    fun electricOpenDuration() =
        max(WilyMechJawPlate.OPEN_DUR, shotTime(electricShots - 1) + ELECTRIC_CLOSE_DELAY)

    fun stop() {
        active = false
    }

    /** Returns true when at least one orb was shot. */
    fun update(delta: Float): Boolean {
        if (!active) return false
        clock += delta
        var fired = false
        while (shotsFired < shotCount() && clock >= shotTime(shotsFired)) {
            fireShot(shotsFired)
            shotsFired++
            fired = true
        }
        return fired
    }

    /** True with no pattern set, and once the pattern's last orb left [delay] seconds ago. */
    fun spent(delay: Float) = !active || (shotsFired >= shotCount() && clock - shotTime(shotsFired - 1) >= delay)

    /**
     * True while the mouth glow is that of an electric orb: from its warm-up to the end of its recoil, also when the next
     * shot is due.
     */
    fun glowsForElectricOrb(): Boolean {
        val nextWarmsUp = shotsFired < shotCount() &&
            WilyVolleyWarmUp.beforeShot(shotTime(shotsFired) - clock) != WilyVolleyWarmUp.NONE
        return if (nextWarmsUp) isElectric(shotsFired) else lastShotWasElectric
    }

    /** The time of the mouth glow ([WilyVolleyWarmUp]); it stays bright through a sweep. */
    fun warmUpTime(): Float {
        if (!active) return WilyVolleyWarmUp.NONE
        if (shotsFired < shotCount()) {
            if (pattern == WilyMechMouthPattern.SWEEP && shotsFired > 0) return WilyVolleyWarmUp.LEAD
            val time = WilyVolleyWarmUp.beforeShot(shotTime(shotsFired) - clock)
            if (time != WilyVolleyWarmUp.NONE) return time
        }
        if (shotsFired == 0) return WilyVolleyWarmUp.NONE
        return WilyVolleyWarmUp.afterShot(clock - shotTime(shotsFired - 1))
    }

    private fun shotCount() = when (pattern) {
        WilyMechMouthPattern.AIMED_FAN -> if (firesHardVersion) FAN_VOLLEYS_HARD else FAN_VOLLEYS
        WilyMechMouthPattern.ALTERNATING_GAPS -> if (firesHardVersion) GAPS_VOLLEYS_HARD else GAPS_VOLLEYS
        WilyMechMouthPattern.SWEEP -> if (firesHardVersion) 2 * SWEEP_ORBS else SWEEP_ORBS
        WilyMechMouthPattern.LOB_PAIR -> if (firesHardVersion) PAIRS_HARD else PAIRS
        WilyMechMouthPattern.LOB_WALK -> if (firesHardVersion) WALK_ORBS_HARD else WALK_ORBS
        WilyMechMouthPattern.LOB_SPLITTER -> if (firesHardVersion) SPLITTER_SHOTS_HARD else SPLITTER_SHOTS
        WilyMechMouthPattern.ELECTRIC_AND_FAN -> electricShots
    }

    private fun isElectric(shot: Int) = pattern == WilyMechMouthPattern.ELECTRIC_AND_FAN && shot % 2 == 0

    private fun shotTime(shot: Int) = WilyVolleyWarmUp.LEAD + shot * when (pattern) {
        WilyMechMouthPattern.AIMED_FAN -> if (firesHardVersion) FAN_INTERVAL_HARD else FAN_INTERVAL
        WilyMechMouthPattern.ALTERNATING_GAPS -> if (firesHardVersion) GAPS_INTERVAL_HARD else GAPS_INTERVAL
        WilyMechMouthPattern.SWEEP -> if (firesHardVersion) SWEEP_INTERVAL_HARD else SWEEP_INTERVAL
        WilyMechMouthPattern.LOB_PAIR -> if (firesHardVersion) PAIR_INTERVAL_HARD else PAIR_INTERVAL
        WilyMechMouthPattern.LOB_WALK -> if (firesHardVersion) WALK_INTERVAL_HARD else WALK_INTERVAL
        WilyMechMouthPattern.LOB_SPLITTER -> SPLITTER_INTERVAL
        WilyMechMouthPattern.ELECTRIC_AND_FAN -> if (firesHardVersion) ELECTRIC_INTERVAL_HARD else ELECTRIC_INTERVAL
    }

    private fun fireShot(shot: Int) {
        val gapInMiddle = shot % 2 == 1
        when (pattern) {
            WilyMechMouthPattern.AIMED_FAN -> fireFan(gapInMiddle)

            WilyMechMouthPattern.ALTERNATING_GAPS -> fireSpread(
                orbs = if (gapInMiddle) 8 else 7,
                step = GAPS_STEP,
                aimed = false
            )

            WilyMechMouthPattern.SWEEP -> {
                val first = -SWEEP_STEP * (SWEEP_ORBS - 1) / 2f
                val angle = if (shot < SWEEP_ORBS) first + shot * SWEEP_STEP
                else -first - (shot - SWEEP_ORBS + 0.5f) * SWEEP_STEP
                fire(sweepSign * angle, false)
            }

            WilyMechMouthPattern.LOB_PAIR, WilyMechMouthPattern.LOB_WALK, WilyMechMouthPattern.LOB_SPLITTER ->
                lob(shot, shotCount(), sweepSign > 0f)

            WilyMechMouthPattern.ELECTRIC_AND_FAN ->
                if (isElectric(shot)) shootElectricOrb(shot / 2) else fireFan(gapInMiddle = shot / 2 % 2 == 1)
        }
    }

    private fun fireFan(gapInMiddle: Boolean) = fireSpread(
        orbs = (if (firesHardVersion) 5 else 3) + if (gapInMiddle) 1 else 0,
        step = FAN_STEP,
        aimed = true
    )

    private fun fireSpread(orbs: Int, step: Float, aimed: Boolean) {
        for (i in 0 until orbs) fire((i - (orbs - 1) / 2f) * step, aimed)
    }
}
