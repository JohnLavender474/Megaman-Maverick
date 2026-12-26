package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The set patterns of the mouth orbs of phase 3. [AIMED_FAN]: volleys centered on Mega Man, every other one with its gap
 * on him. [ALTERNATING_GAPS]: a fixed curtain whose gaps move by half a step each volley. [SWEEP]: one orb after another
 * from one side to the other, and back between the first ones in hard mode.
 *
 * The other patterns lob heavy orbs that bounce across the room and burst (`WilyMechBurstOrb`, [WilyMechLobs]).
 * [LOB_PAIR]: two at once, one on Mega Man and one on the other side of the room, which cross. [LOB_WALK]: a train that
 * bounces from the side away from him to the other wall. [LOB_SPLITTER]: a big one on him that breaks into two more orbs,
 * and one more aimed orb in hard mode. Each ends with shots at both walls at once, so that nobody waits high on a wall;
 * these orbs rebound and bounce back into the room, once the floor orbs have burst.
 *
 * [LOB_TAUNT] is one orb to the side of the room away from Mega Man, in some of the taunts, with no shots at the walls.
 * [ELECTRIC_AND_FAN] has its own card: an electric orb (`WilyMechElectricOrb`) and an aimed fan, wider
 * than that of [AIMED_FAN], take turns.
 */
enum class WilyMechMouthPattern(val lobs: Boolean) {
    AIMED_FAN(lobs = false),
    ALTERNATING_GAPS(lobs = false),
    SWEEP(lobs = false),
    LOB_PAIR(lobs = true),
    LOB_WALK(lobs = true),
    LOB_SPLITTER(lobs = true),
    LOB_TAUNT(lobs = true),
    ELECTRIC_AND_FAN(lobs = false)
}

/**
 * The clock of a mouth pattern: it runs only while the jaw plate is fully open, and the boss keeps the plate open for at
 * least [openDuration], so that no pattern is cut. The first shot comes [WilyVolleyWarmUp.LEAD] after the plate is open,
 * behind the glow of the barrel.
 *
 * @param fire Shoots one orb: its angle in degrees to the right of straight down, or of the line to Mega Man when the
 * second value is true.
 * @param lob Lobs the floor orbs of one shot of a lob pattern: the shot's index, and true when the pattern starts at the
 * left wall.
 * @param lobAtWalls Lobs one orb at each wall.
 * @param shootElectricOrb Shoots one electric orb: its index in the pattern.
 */
class WilyMechMouthOrbs(
    private val fire: (Float, Boolean) -> Unit,
    private val lob: (Int, Boolean) -> Unit,
    private val lobAtWalls: () -> Unit,
    private val shootElectricOrb: (Int) -> Unit
) {

    companion object {
        /** From the last shot to the plate's close: the barrel ([WilyMechMouthBarrel]) is down by then. */
        private const val CLOSE_DELAY = 0.3f

        private const val FLAME_STEP = 0.025f
        private val IGNITION = intArrayOf(0, 1, 2, 3, 2, 4, 3, 5)
        private val FLICKER = intArrayOf(4, 6, 5, 6, 5, 4, 5, 6, 4, 5, 6)
        private val FADE = intArrayOf(5, 2)

        private const val FAN_STEP = 20f
        private const val FAN_VOLLEYS = 3
        private const val FAN_VOLLEYS_HARD = 4
        private const val FAN_INTERVAL = 0.8f
        private const val FAN_INTERVAL_HARD = 0.6f

        /**
         * The fans behind the pillars (owner, 2026-12-25: "a bit more spread out and dodge-able"). Under the mouth they
         * leave Mega Man a place 1.6 times his width, in hard mode 2 times; [FAN_STEP] leaves 1.25 times.
         */
        private const val ELECTRIC_FAN_STEP = 24f
        private const val ELECTRIC_FAN_STEP_HARD = 28f

        private const val GAPS_STEP = 20f
        private const val GAPS_VOLLEYS = 4
        private const val GAPS_VOLLEYS_HARD = 5
        private const val GAPS_INTERVAL = 0.65f
        private const val GAPS_INTERVAL_HARD = 0.5f

        /** The stream's step leaves more than Mega Man's width between two orbs on the floor under the mouth. */
        private const val SWEEP_STEP = 16f
        private const val SWEEP_ORBS = 10
        private const val SWEEP_INTERVAL = 0.2f
        private const val SWEEP_INTERVAL_HARD = 0.155f

        private const val PAIRS = 1
        private const val PAIR_WALL_SHOTS = 1
        private const val PAIR_WALL_SHOTS_HARD = 2

        private const val WALK_ORBS = 3
        private const val WALK_ORBS_HARD = 4
        private const val WALK_INTERVAL = 0.42f
        private const val WALK_INTERVAL_HARD = 0.33f
        private const val WALK_WALL_SHOTS = 1
        private const val WALK_WALL_SHOTS_HARD = 2

        private const val SPLITTER_ORBS = 1
        private const val SPLITTER_ORBS_HARD = 2
        private const val SPLITTER_INTERVAL = 0.55f
        private const val SPLITTER_WALL_SHOTS = 2

        private const val TAUNT_ORBS = 1

        /**
         * From the last floor shot to the first one at the walls: the wall orbs come down to the floor as the last floor
         * orb bursts, so that the two kinds never bounce there together. It follows from the times of
         * `WilyMechBurstOrbKind`: the life of that floor orb less the flight and the fall of a wall orb.
         */
        private const val WALL_DELAY = 1.85f
        private const val WALL_DELAY_HARD = 1.6f
        private const val SPLITTER_WALL_DELAY = 2.85f
        private const val SPLITTER_WALL_DELAY_HARD = 1.9f

        /**
         * Between two shots at the walls: two bounces, so that all wall orbs touch the floor at the same moments, and
         * Mega Man has a way between their places.
         */
        private const val WALL_INTERVAL = 1.4f
        private const val WALL_INTERVAL_HARD = 1.2f
    }

    var patternIsRunning = false
        private set
    var pattern = WilyMechMouthPattern.AIMED_FAN
        private set

    private var firesHardVersion = false
    private var sweepSign = 1f
    private var clock = 0f
    private var shotsFired = 0
    private var electricShots = 0
    private var electricVolleyDelay = 0f
    private var electricOrbDelay = 0f

    val lastShotWasElectric: Boolean
        get() = shotsFired > 0 && isElectric(shotsFired - 1)

    /** @param sweepsFromLeft where a sweep or a walk starts: away from Mega Man, so that he sees it come. */
    fun start(pattern: WilyMechMouthPattern, hardMode: Boolean, sweepsFromLeft: Boolean) {
        patternIsRunning = true
        this.pattern = pattern
        firesHardVersion = hardMode
        sweepSign = if (sweepsFromLeft) 1f else -1f
        clock = 0f
        shotsFired = 0
    }

    /**
     * Starts [WilyMechMouthPattern.ELECTRIC_AND_FAN] with [shots] orbs and volleys in all, an orb first.
     *
     * @param volleyDelay From an orb to its volley. The pillar has burned out before the pellets are down at Mega Man when
     * it is at least 1.4 s, or 1.2 s in hard mode: the longest flight, the warning and the burn of a pillar, less the
     * flight of a pellet.
     * @param orbDelay From a volley to the next orb. That orb leaves after the last pillar has burned out (no third threat
     * beside the volley) when both delays together are at least 2.1 s, or 1.92 s in hard mode: the longest flight, the
     * warning and the burn of a pillar.
     */
    fun startElectric(shots: Int, volleyDelay: Float, orbDelay: Float, hardMode: Boolean) {
        start(
            pattern = WilyMechMouthPattern.ELECTRIC_AND_FAN,
            hardMode = hardMode,
            sweepsFromLeft = true
        )
        electricShots = shots
        electricVolleyDelay = volleyDelay
        electricOrbDelay = orbDelay
    }

    fun stop() {
        patternIsRunning = false
    }

    /** Seconds that the plate must stay open for the pattern that was started. */
    fun openDuration() = shotTime(shotCount() - 1) + CLOSE_DELAY

    /** Returns true when at least one orb was shot. */
    fun update(delta: Float): Boolean {
        if (!patternIsRunning) return false
        clock += delta
        var firesNow = false
        while (shotsFired < shotCount() && clock >= shotTime(shotsFired)) {
            fireShot(shotsFired)
            shotsFired++
            firesNow = true
        }
        return firesNow
    }

    /** True with no pattern set, and once the pattern's last orb left [delay] seconds ago. */
    fun spent(delay: Float) = !patternIsRunning ||
        (shotsFired >= shotCount() && clock - shotTime(shotsFired - 1) >= delay)

    /**
     * True while the mouth glow is that of an electric orb: from its warm-up to the end of its recoil, also when the next
     * shot is due.
     */
    fun glowsForElectricOrb(): Boolean {
        val nextWarmsUp = shotsFired < shotCount() &&
            WilyVolleyWarmUp.beforeShot(shotTime(shotsFired) - clock) != WilyVolleyWarmUp.NONE
        return if (nextWarmsUp) isElectric(shotsFired) else lastShotWasElectric
    }

    /** The time of the mouth glow ([WilyVolleyWarmUp]); it stays bright through a sweep and the train of a walk. */
    fun warmUpTime(): Float {
        if (!patternIsRunning) return WilyVolleyWarmUp.NONE
        if (shotsFired < shotCount()) {
            val inStream = pattern == WilyMechMouthPattern.SWEEP ||
                (pattern == WilyMechMouthPattern.LOB_WALK && shotsFired < floorShotCount())
            if (inStream && shotsFired > 0) return WilyVolleyWarmUp.LEAD
            val time = WilyVolleyWarmUp.beforeShot(shotTime(shotsFired) - clock)
            if (time != WilyVolleyWarmUp.NONE) return time
        }
        if (shotsFired == 0) return WilyVolleyWarmUp.NONE
        return WilyVolleyWarmUp.afterShot(clock - shotTime(shotsFired - 1))
    }

    /** A stream holds warmUpTime at LEAD. Only the pattern clock keeps advancing through every shot. */
    fun flameFrame(warmUpTime: Float): Int {
        if (warmUpTime < 0f) return -1
        if (shotsFired > 0) {
            val sinceShot = clock - shotTime(shotsFired - 1)
            val step = (sinceShot / FLAME_STEP).toInt()
            if (step == 0) return if (shotsFired % 2 == 1) WilyVolleyWarmUp.SHOT_FRAME else 7
            if (warmUpTime > WilyVolleyWarmUp.LEAD) return FADE.getOrElse(step - 1) { -1 }
        }
        val ignition = (warmUpTime / FLAME_STEP).toInt()
        if (ignition < IGNITION.size) return IGNITION[ignition]
        return FLICKER[(clock / FLAME_STEP).toInt() % FLICKER.size]
    }

    private fun shotCount() = when (pattern) {
        WilyMechMouthPattern.AIMED_FAN -> if (firesHardVersion) FAN_VOLLEYS_HARD else FAN_VOLLEYS
        WilyMechMouthPattern.ALTERNATING_GAPS -> if (firesHardVersion) GAPS_VOLLEYS_HARD else GAPS_VOLLEYS
        WilyMechMouthPattern.SWEEP -> if (firesHardVersion) 2 * SWEEP_ORBS else SWEEP_ORBS
        WilyMechMouthPattern.LOB_PAIR ->
            floorShotCount() + if (firesHardVersion) PAIR_WALL_SHOTS_HARD else PAIR_WALL_SHOTS

        WilyMechMouthPattern.LOB_WALK ->
            floorShotCount() + if (firesHardVersion) WALK_WALL_SHOTS_HARD else WALK_WALL_SHOTS

        WilyMechMouthPattern.LOB_SPLITTER -> floorShotCount() + SPLITTER_WALL_SHOTS
        WilyMechMouthPattern.LOB_TAUNT -> floorShotCount()
        WilyMechMouthPattern.ELECTRIC_AND_FAN -> electricShots
    }

    private fun isElectric(shot: Int) = pattern == WilyMechMouthPattern.ELECTRIC_AND_FAN && shot % 2 == 0

    /** The shots of a lob pattern before those at the walls. */
    private fun floorShotCount() = when (pattern) {
        WilyMechMouthPattern.LOB_PAIR -> PAIRS
        WilyMechMouthPattern.LOB_WALK -> if (firesHardVersion) WALK_ORBS_HARD else WALK_ORBS
        WilyMechMouthPattern.LOB_SPLITTER -> if (firesHardVersion) SPLITTER_ORBS_HARD else SPLITTER_ORBS
        WilyMechMouthPattern.LOB_TAUNT -> TAUNT_ORBS
        WilyMechMouthPattern.AIMED_FAN, WilyMechMouthPattern.ALTERNATING_GAPS, WilyMechMouthPattern.SWEEP,
        WilyMechMouthPattern.ELECTRIC_AND_FAN -> 0
    }

    private fun shotTime(shot: Int): Float {
        if (pattern == WilyMechMouthPattern.ELECTRIC_AND_FAN)
            return WilyVolleyWarmUp.LEAD + (shot + 1) / 2 * electricVolleyDelay + shot / 2 * electricOrbDelay
        if (!pattern.lobs) return WilyVolleyWarmUp.LEAD + shot * shotInterval()
        val lastFloorShot = floorShotCount() - 1
        val floorTime = minOf(shot, lastFloorShot) * shotInterval()
        val lastFloorTime = WilyVolleyWarmUp.LEAD + floorTime
        if (shot <= lastFloorShot) return lastFloorTime
        val wallInterval = if (firesHardVersion) WALL_INTERVAL_HARD else WALL_INTERVAL
        return lastFloorTime + wallDelay() + (shot - lastFloorShot - 1) * wallInterval
    }

    private fun wallDelay() = when {
        pattern == WilyMechMouthPattern.LOB_SPLITTER ->
            if (firesHardVersion) SPLITTER_WALL_DELAY_HARD else SPLITTER_WALL_DELAY

        firesHardVersion -> WALL_DELAY_HARD
        else -> WALL_DELAY
    }

    private fun shotInterval() = when (pattern) {
        WilyMechMouthPattern.AIMED_FAN -> if (firesHardVersion) FAN_INTERVAL_HARD else FAN_INTERVAL
        WilyMechMouthPattern.ALTERNATING_GAPS -> if (firesHardVersion) GAPS_INTERVAL_HARD else GAPS_INTERVAL
        WilyMechMouthPattern.SWEEP -> if (firesHardVersion) SWEEP_INTERVAL_HARD else SWEEP_INTERVAL
        WilyMechMouthPattern.LOB_PAIR, WilyMechMouthPattern.LOB_TAUNT, WilyMechMouthPattern.ELECTRIC_AND_FAN -> 0f
        WilyMechMouthPattern.LOB_WALK -> if (firesHardVersion) WALK_INTERVAL_HARD else WALK_INTERVAL
        WilyMechMouthPattern.LOB_SPLITTER -> SPLITTER_INTERVAL
    }

    private fun fireShot(shot: Int) {
        val gapInMiddle = shot % 2 == 1
        when (pattern) {
            WilyMechMouthPattern.AIMED_FAN -> fireFan(
                gapInMiddle = gapInMiddle,
                step = FAN_STEP
            )

            WilyMechMouthPattern.ALTERNATING_GAPS -> fireSpread(
                orbs = if (gapInMiddle) 8 else 7,
                step = GAPS_STEP,
                isAimed = false
            )

            WilyMechMouthPattern.SWEEP -> {
                val first = -SWEEP_STEP * (SWEEP_ORBS - 1) / 2f
                val angle = if (shot < SWEEP_ORBS) first + shot * SWEEP_STEP
                else -first - (shot - SWEEP_ORBS + 0.5f) * SWEEP_STEP
                fire(sweepSign * angle, false)
            }

            WilyMechMouthPattern.LOB_PAIR, WilyMechMouthPattern.LOB_WALK, WilyMechMouthPattern.LOB_SPLITTER,
            WilyMechMouthPattern.LOB_TAUNT ->
                if (shot < floorShotCount()) lob(shot, sweepSign > 0f) else lobAtWalls()

            WilyMechMouthPattern.ELECTRIC_AND_FAN ->
                if (isElectric(shot)) shootElectricOrb(shot / 2) else fireFan(
                    gapInMiddle = shot / 2 % 2 == 1,
                    step = if (firesHardVersion) ELECTRIC_FAN_STEP_HARD else ELECTRIC_FAN_STEP
                )
        }
    }

    private fun fireFan(gapInMiddle: Boolean, step: Float) = fireSpread(
        orbs = (if (firesHardVersion) 5 else 3) + if (gapInMiddle) 1 else 0,
        step = step,
        isAimed = true
    )

    private fun fireSpread(orbs: Int, step: Float, isAimed: Boolean) {
        for (i in 0 until orbs) fire((i - (orbs - 1) / 2f) * step, isAimed)
    }
}
