package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The set patterns of the mouth orbs of phase 3. [AIMED_FAN]: volleys centered on Mega Man, every other one with its gap
 * on him. [ALTERNATING_GAPS]: a fixed curtain whose gaps move by half a step each volley. [SWEEP]: one orb after another
 * from one side to the other, and back between the first ones in hard mode.
 *
 * The other patterns lob heavy orbs that land and burst (`WilyMechBurstOrb`, [WilyMechLobs]). [LOB_PAIR]: two at once,
 * one on Mega Man and one on the other side of the room. [LOB_WALK]: a line of landings from the side away from him to
 * the other wall. [LOB_SPLITTER]: a big one on him that breaks into two more orbs, and one more aimed orb in hard mode.
 */
enum class WilyMechMouthPattern(val lobs: Boolean) {
    AIMED_FAN(lobs = false),
    ALTERNATING_GAPS(lobs = false),
    SWEEP(lobs = false),
    LOB_PAIR(lobs = true),
    LOB_WALK(lobs = true),
    LOB_SPLITTER(lobs = true)
}

/**
 * The clock of a mouth pattern: it runs only while the jaw plate is fully open, and the boss keeps the plate open for at
 * least [openDuration], so that no pattern is cut. The first shot comes [WilyVolleyWarmUp.LEAD] after the plate is open,
 * behind the mouth glow of phase 1.
 *
 * @param fire Shoots one orb: its angle in degrees to the right of straight down, or of the line to Mega Man when the
 * second value is true.
 * @param lob Lobs the orbs of one shot of a lob pattern: the shot's index, the count of shots, and true when the
 * pattern starts at the left wall.
 */
class WilyMechMouthOrbs(
    private val fire: (Float, Boolean) -> Unit,
    private val lob: (Int, Int, Boolean) -> Unit
) {

    companion object {
        /** Tiles per second; a pellet flies at most 10. */
        const val SPEED = 7.5f
        const val SPEED_HARD = 9f

        /** From the last shot to the plate's close: the barrel ([WilyMechMouthBarrel]) is down by then. */
        private const val CLOSE_DELAY = 0.3f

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
    }

    var active = false
        private set
    var pattern = WilyMechMouthPattern.AIMED_FAN
        private set

    private var firesHardVersion = false
    private var sweepSign = 1f
    private var clock = 0f
    private var shotsFired = 0

    /** @param sweepsFromLeft where a sweep or a walk starts: away from Mega Man, so that he sees it come. */
    fun start(pattern: WilyMechMouthPattern, hardMode: Boolean, sweepsFromLeft: Boolean) {
        active = true
        this.pattern = pattern
        firesHardVersion = hardMode
        sweepSign = if (sweepsFromLeft) 1f else -1f
        clock = 0f
        shotsFired = 0
    }

    fun stop() {
        active = false
    }

    /** Seconds that the plate must stay open for the pattern that was started. */
    fun openDuration() = shotTime(shotCount() - 1) + CLOSE_DELAY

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
    }

    private fun shotTime(shot: Int) = WilyVolleyWarmUp.LEAD + shot * when (pattern) {
        WilyMechMouthPattern.AIMED_FAN -> if (firesHardVersion) FAN_INTERVAL_HARD else FAN_INTERVAL
        WilyMechMouthPattern.ALTERNATING_GAPS -> if (firesHardVersion) GAPS_INTERVAL_HARD else GAPS_INTERVAL
        WilyMechMouthPattern.SWEEP -> if (firesHardVersion) SWEEP_INTERVAL_HARD else SWEEP_INTERVAL
        WilyMechMouthPattern.LOB_PAIR -> if (firesHardVersion) PAIR_INTERVAL_HARD else PAIR_INTERVAL
        WilyMechMouthPattern.LOB_WALK -> if (firesHardVersion) WALK_INTERVAL_HARD else WALK_INTERVAL
        WilyMechMouthPattern.LOB_SPLITTER -> SPLITTER_INTERVAL
    }

    private fun fireShot(shot: Int) {
        val gapInMiddle = shot % 2 == 1
        when (pattern) {
            WilyMechMouthPattern.AIMED_FAN -> fireSpread(
                orbs = (if (firesHardVersion) 5 else 3) + if (gapInMiddle) 1 else 0,
                step = FAN_STEP,
                aimed = true
            )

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
        }
    }

    private fun fireSpread(orbs: Int, step: Float, aimed: Boolean) {
        for (i in 0 until orbs) fire((i - (orbs - 1) / 2f) * step, aimed)
    }
}
