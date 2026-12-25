package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/** The steps of the jaw plate over the head: closed, the tell flash, the drop, open, the close. */
enum class WilyMechJawPlatePhase { CLOSED, TELL, DROP, OPEN, CLOSE }

/**
 * The jaw plate of the phase 3 mech: its clock, the frame of `phase_3/mech/jaw_plate/open` it shows, and when the head
 * under it is open to shots. Frames: 0 closed, 1 tell (white flash), 2 to 4 falling, 5 overshoot, 6 open; the close
 * plays them in reverse.
 */
class WilyMechJawPlate {

    companion object {
        const val REGION = "phase_3/mech/jaw_plate/open"

        /**
         * The plate's strip per damage level: [REGION], then the same frames cracked. No name ends in `_<digits>`:
         * TexturePacker reads that as a frame index and packs both strips as one indexed region.
         */
        val LEVEL_REGIONS = arrayOf(
            REGION,
            "phase_3/mech/jaw_plate/open_damage1",
            "phase_3/mech/jaw_plate/open_damage2"
        )
        /**
         * The plate in the light levels of the stand-up ([WilyMechStandUp.lightFrame]), one frame each, all drawn at the
         * drop of [OPEN_FRAME]; the last one (lit) has its rails out. They show only on the plate's way up: a shut plate is
         * lit as the capsule is.
         */
        const val LIGHT_REGION = "phase_3/mech/jaw_plate/light"
        const val LIGHT_FRAMES = 5

        const val CELL_WIDTH = 64
        const val CELL_HEIGHT = 112
        const val FRAMES = 7

        /** The plate cell's top left, in art px of the standing mech ([WilyMechPose]). */
        const val CELL_X = 96
        const val CELL_Y = 57

        const val CLOSED_FRAME = 0
        const val TELL_FRAME = 1
        const val FIRST_DROP_FRAME = 2
        const val OPEN_FRAME = 6

        /**
         * The head is open to shots while the drawn plate is at this frame or lower: from this frame of the drop, and
         * until the close brings the plate back above it. Frame 4 still hides the head's lower 9 art px.
         */
        const val FIRST_OPEN_TO_SHOTS_FRAME = 5

        /**
         * The frame that the cube printer ([WilyMechCubePrinter]) parts the plate to. The plate stands there, with
         * Dr. Wily in view over it, so he takes damage; a drop or a close only passes it.
         */
        const val PRINT_FRAME = 4

        /** The sparks at the plate's crack, at damage level 1 and 2 (`jaw_plate/seam_spark`). */
        const val SPARK_REGION = "phase_3/mech/jaw_plate/seam_spark"
        const val SPARK_CELL_SIZE = 16
        const val SPARK_FRAMES = 3
        const val SPARK_FRAME_DUR = 0.06f
        const val SPARK_X = 46
        const val SPARK_Y = 18

        /** Seconds from one spark to the next, at damage level 1 and 2. */
        const val SPARK_INTERVAL = 2f
        const val SPARK_INTERVAL_LEVEL_2 = 0.8f

        /** How far each frame of the plate has dropped, in art px: the spark rides on the crack. */
        private val FRAME_DROPS = intArrayOf(0, 0, 4, 14, 28, 45, 44)

        fun dropOf(frame: Int) = FRAME_DROPS[frame]

        /** The spark frame at [time] seconds of a clock that runs in phase 3, at [damageLevel]; -1 for no spark. */
        fun sparkFrame(time: Float, damageLevel: Int): Int {
            if (damageLevel <= 0) return -1
            val interval = if (damageLevel >= 2) SPARK_INTERVAL_LEVEL_2 else SPARK_INTERVAL
            val frame = ((time % interval) / SPARK_FRAME_DUR).toInt()
            return if (frame < SPARK_FRAMES) frame else -1
        }

        const val TELL_DUR = 0.3f
        const val DROP_FRAME_DUR = 0.08f
        const val DROP_DUR = (OPEN_FRAME - FIRST_DROP_FRAME) * DROP_FRAME_DUR

        const val CLOSE_DUR = 0.4f
    }

    var phase = WilyMechJawPlatePhase.CLOSED
        private set

    /** Seconds since the current phase started. */
    var time = 0f
        private set

    private var opensToTaunt = false
    private var openDuration = 0f

    /** The frame of the closed plate: the cube printer ([WilyMechCubePrinter]) parts it. */
    var partedFrame = CLOSED_FRAME

    val frame: Int
        get() = when (phase) {
            WilyMechJawPlatePhase.CLOSED -> partedFrame
            WilyMechJawPlatePhase.TELL -> if (opensToTaunt) partedFrame else TELL_FRAME
            WilyMechJawPlatePhase.DROP -> FIRST_DROP_FRAME + (time / DROP_FRAME_DUR).toInt()
            WilyMechJawPlatePhase.OPEN -> OPEN_FRAME
            WilyMechJawPlatePhase.CLOSE -> OPEN_FRAME - (time / (CLOSE_DUR / FRAMES)).toInt()
        }.coerceIn(CLOSED_FRAME, OPEN_FRAME)

    /** True while the plate is parted for the cube print: Dr. Wily is open over the plate and the mouth barrel only. */
    val openForPrint: Boolean
        get() = phase == WilyMechJawPlatePhase.CLOSED && partedFrame >= PRINT_FRAME

    val openToShots: Boolean
        get() = openForPrint || phase == WilyMechJawPlatePhase.OPEN ||
            ((phase == WilyMechJawPlatePhase.DROP || phase == WilyMechJawPlatePhase.CLOSE) &&
                frame >= FIRST_OPEN_TO_SHOTS_FRAME)

    /**
     * Starts the tell; the plate then drops, stays open [duration] seconds and closes by itself. The boss takes one hit
     * each 1.25 s, and Mega Man needs up to 0.6 s of the window to climb to the head: under 1.7 s only one hit fits.
     */
    fun open(duration: Float) {
        opensToTaunt = false
        startTell(duration)
    }

    /**
     * As [open], but there is no white flash in the tell: the flash always means an attack. The tell keeps its length,
     * in which the fists clear the walls.
     */
    fun openToTaunt(duration: Float) {
        opensToTaunt = true
        startTell(duration)
    }

    private fun startTell(openDuration: Float) {
        this.openDuration = openDuration
        phase = WilyMechJawPlatePhase.TELL
        time = 0f
    }

    /** Keeps the open plate open for at least [duration] more seconds. */
    fun keepOpen(duration: Float) {
        openDuration = maxOf(openDuration, time + duration)
    }

    /** The mech is defeated: the plate drops from where it hangs, and stays open. */
    fun hangOpen() {
        val hangsAt = frame
        openDuration = Float.MAX_VALUE
        if (phase == WilyMechJawPlatePhase.OPEN) return
        phase = WilyMechJawPlatePhase.DROP
        time = (hangsAt - FIRST_DROP_FRAME).coerceAtLeast(0) * DROP_FRAME_DUR
    }

    /** Closes the plate from open: the close frames, then closed. */
    fun close() {
        phase = WilyMechJawPlatePhase.CLOSE
        time = 0f
    }

    fun update(delta: Float) {
        if (phase == WilyMechJawPlatePhase.CLOSED) return
        time += delta
        while (phase != WilyMechJawPlatePhase.CLOSED && time >= durationOf(phase)) {
            time -= durationOf(phase)
            phase = WilyMechJawPlatePhase.entries[(phase.ordinal + 1) % WilyMechJawPlatePhase.entries.size]
        }
        if (phase == WilyMechJawPlatePhase.CLOSED) time = 0f
    }

    fun reset() {
        phase = WilyMechJawPlatePhase.CLOSED
        partedFrame = CLOSED_FRAME
        time = 0f
    }

    private fun durationOf(phase: WilyMechJawPlatePhase) = when (phase) {
        WilyMechJawPlatePhase.CLOSED -> Float.MAX_VALUE
        WilyMechJawPlatePhase.TELL -> TELL_DUR
        WilyMechJawPlatePhase.DROP -> DROP_DUR
        WilyMechJawPlatePhase.OPEN -> openDuration
        WilyMechJawPlatePhase.CLOSE -> CLOSE_DUR
    }
}
