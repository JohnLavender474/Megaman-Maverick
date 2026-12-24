package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.max

/** The steps of the mouth as a printer: off, the tell, printing, the barrel down and the plate back up. */
enum class WilyMechCubePrinterPhase { OFF, TELL, PRINT, CLOSE }

/**
 * The mouth of the phase 3 mech as the 3D printer of the cubes: the plate parts to [PARTED_FRAME], the mouth barrel
 * ([WilyMechMouthBarrel]) rises over its teeth, under Dr. Wily, and its slot fills with light until [TELL_DUR]; it stays
 * lit while a cube prints. Dr. Wily takes damage while the plate stands at [PARTED_FRAME]
 * ([WilyMechJawPlate.openForPrint]). Each cube prints on its own clock and draws
 * its own beam (`WilyMechCube`); this is only the clock of the mouth.
 */
class WilyMechCubePrinter {

    companion object {
        /** The standard printer warm-up, before it starts to make a cube. */
        const val TELL_DUR = 0.6f

        private const val FIRST_PARTED_FRAME = 2

        /** Over the plate at this frame, the barrel is clear of Dr. Wily (art y 57 to 70). */
        private const val PARTED_FRAME = WilyMechJawPlate.PRINT_FRAME
        private const val PLATE_FRAME_DUR = 0.08f
        private const val PART_DUR = (PARTED_FRAME - FIRST_PARTED_FRAME) * PLATE_FRAME_DUR

        /** The barrel is up in the tell: its slot starts to light. */
        private const val LIGHT_START = PART_DUR + WilyMechMouthBarrel.DEPLOY_DUR

        /** The barrel sinks this long before the plate comes up: then no step of it reaches Dr. Wily. */
        private const val CLOSE_HOLD_DUR = 0.1f
        private const val CLOSE_DUR = CLOSE_HOLD_DUR + PART_DUR

        /** The emitter, in art px of the standing mech: the middle of the barrel's slot over the parted plate. */
        const val MOUTH_X = WilyMechMouthBarrel.CELL_X + WilyMechMouthBarrel.SLOT_X
        val MOUTH_Y = WilyMechMouthBarrel.CELL_Y + WilyMechMouthBarrel.SLOT_Y +
            WilyMechJawPlate.dropOf(PARTED_FRAME) - WilyMechJawPlate.dropOf(WilyMechJawPlate.OPEN_FRAME)

        private const val TICK_INTERVAL = 0.12f
    }

    var phase = WilyMechCubePrinterPhase.OFF
        private set

    private var time = 0f
    private var nextTickTime = 0f
    private var cubesOrdered = false

    /** The frame of the jaw plate under the printer. */
    val plateFrame: Int
        get() = when (phase) {
            WilyMechCubePrinterPhase.OFF -> WilyMechJawPlate.CLOSED_FRAME
            WilyMechCubePrinterPhase.TELL ->
                (FIRST_PARTED_FRAME + (time / PLATE_FRAME_DUR).toInt()).coerceAtMost(PARTED_FRAME)

            WilyMechCubePrinterPhase.PRINT -> PARTED_FRAME
            WilyMechCubePrinterPhase.CLOSE ->
                if (time < CLOSE_HOLD_DUR) PARTED_FRAME
                else (PARTED_FRAME - 1 - ((time - CLOSE_HOLD_DUR) / PLATE_FRAME_DUR).toInt())
                    .coerceAtLeast(FIRST_PARTED_FRAME)
        }

    /** True while the mouth barrel is to be out: over the parted plate, until the close. */
    val barrelWanted: Boolean
        get() = phase == WilyMechCubePrinterPhase.PRINT ||
            (phase == WilyMechCubePrinterPhase.TELL && plateFrame == PARTED_FRAME)

    /** The light in the slot, 0 to 1: it grows in the tell once the barrel is up, and is full while the mouth prints. */
    val glow: Float
        get() = when (phase) {
            WilyMechCubePrinterPhase.TELL -> ((time - LIGHT_START) / (TELL_DUR - LIGHT_START)).coerceIn(0f, 1f)
            WilyMechCubePrinterPhase.PRINT -> 1f
            else -> 0f
        }

    /** Returns true when the tell starts, false when it already runs. */
    fun startTell(): Boolean {
        if (phase == WilyMechCubePrinterPhase.TELL) return false
        enterPhase(WilyMechCubePrinterPhase.TELL)
        cubesOrdered = false
        return true
    }

    /**
     * The cubes are ordered: the mouth prints once its tell is over. Returns the seconds until then: about 0 after a
     * full tell.
     */
    fun startPrint(): Float {
        cubesOrdered = true
        return max(0f, TELL_DUR - time)
    }

    /** @param cubesPrinting true while a cube is not finished. Returns true when a print tick sounds. */
    fun update(delta: Float, cubesPrinting: Boolean): Boolean {
        if (phase == WilyMechCubePrinterPhase.OFF) return false
        time += delta
        when (phase) {
            WilyMechCubePrinterPhase.TELL ->
                if (cubesOrdered && time >= TELL_DUR) enterPhase(WilyMechCubePrinterPhase.PRINT)

            WilyMechCubePrinterPhase.PRINT -> if (!cubesPrinting) close()
            else -> if (time >= CLOSE_DUR) enterPhase(WilyMechCubePrinterPhase.OFF)
        }
        if (phase != WilyMechCubePrinterPhase.PRINT || time < nextTickTime) return false
        nextTickTime += TICK_INTERVAL
        return true
    }

    /** The barrel starts to sink, then the plate closes over it; a tell that has no barrel out yet only closes the plate. */
    fun close() {
        if (phase != WilyMechCubePrinterPhase.TELL && phase != WilyMechCubePrinterPhase.PRINT) return
        val barrelStowed = !barrelWanted
        enterPhase(WilyMechCubePrinterPhase.CLOSE)
        if (barrelStowed) time = CLOSE_DUR - PLATE_FRAME_DUR
    }

    fun reset() = enterPhase(WilyMechCubePrinterPhase.OFF)

    private fun enterPhase(phase: WilyMechCubePrinterPhase) {
        this.phase = phase
        time = 0f
        nextTickTime = 0f
    }
}
