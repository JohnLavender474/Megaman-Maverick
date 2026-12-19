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

        /** The head is open to shots from this frame of the drop until the close starts. */
        const val FIRST_OPEN_TO_SHOTS_FRAME = 4

        const val TELL_DUR = 0.3f
        const val DROP_FRAME_DUR = 0.08f
        const val DROP_DUR = (OPEN_FRAME - FIRST_DROP_FRAME) * DROP_FRAME_DUR
        const val OPEN_DUR = 3f
        const val OPEN_DUR_HARD = 2.5f
        const val CLOSE_DUR = 0.4f
    }

    var phase = WilyMechJawPlatePhase.CLOSED
        private set

    /** Seconds since the current phase started. */
    var time = 0f
        private set

    private var openDuration = OPEN_DUR

    val frame: Int
        get() = when (phase) {
            WilyMechJawPlatePhase.CLOSED -> CLOSED_FRAME
            WilyMechJawPlatePhase.TELL -> TELL_FRAME
            WilyMechJawPlatePhase.DROP -> FIRST_DROP_FRAME + (time / DROP_FRAME_DUR).toInt()
            WilyMechJawPlatePhase.OPEN -> OPEN_FRAME
            WilyMechJawPlatePhase.CLOSE -> OPEN_FRAME - (time / (CLOSE_DUR / FRAMES)).toInt()
        }.coerceIn(CLOSED_FRAME, OPEN_FRAME)

    val openToShots: Boolean
        get() = phase == WilyMechJawPlatePhase.OPEN ||
            (phase == WilyMechJawPlatePhase.DROP && frame >= FIRST_OPEN_TO_SHOTS_FRAME)

    /** Starts the tell; the plate then drops, stays open [openDuration] seconds and closes by itself. */
    fun open(openDuration: Float) {
        this.openDuration = openDuration
        phase = WilyMechJawPlatePhase.TELL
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
