package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.max

/** The steps of the mouth as a printer: off, the tell, printing, the plate back up. */
enum class WilyMechCubePrinterPhase { OFF, TELL, PRINT, CLOSE }

/**
 * The mouth of the phase 3 mech as the 3D printer of the cubes: the plate parts to [PARTED_FRAME], the slit fills with
 * light for [TELL_DUR], and it stays lit while a cube prints. The plate never reaches
 * [WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME], so the head stays covered. Each cube prints on its own clock and draws
 * its own beam (`WilyMechCube`); this is only the clock of the mouth.
 */
class WilyMechCubePrinter {

    companion object {
        /** The standard printer warm-up, before it starts to make a cube. */
        const val TELL_DUR = 0.6f

        /** The emitter, in art px of the standing mech: the middle of the slit between the skull and the parted plate. */
        const val MOUTH_X = 128
        const val MOUTH_Y = 65

        private const val HALF_PARTED_FRAME = 2
        private const val PARTED_FRAME = 3
        private const val PLATE_FRAME_DUR = 0.08f
        private const val TICK_INTERVAL = 0.12f
    }

    var phase = WilyMechCubePrinterPhase.OFF
        private set

    private var tellDuration = TELL_DUR
    private var time = 0f
    private var nextTickTime = 0f
    private var cubesOrdered = false

    /** The frame of the jaw plate under the printer. */
    val plateFrame: Int
        get() = when (phase) {
            WilyMechCubePrinterPhase.OFF -> WilyMechJawPlate.CLOSED_FRAME
            WilyMechCubePrinterPhase.TELL -> if (time < PLATE_FRAME_DUR) HALF_PARTED_FRAME else PARTED_FRAME
            WilyMechCubePrinterPhase.PRINT -> PARTED_FRAME
            WilyMechCubePrinterPhase.CLOSE -> HALF_PARTED_FRAME
        }

    /** The light in the slit, 0 to 1: it grows in the tell and is full while the mouth prints. */
    val glow: Float
        get() = when (phase) {
            WilyMechCubePrinterPhase.TELL -> (time / tellDuration).coerceAtMost(1f)
            WilyMechCubePrinterPhase.PRINT -> 1f
            else -> 0f
        }

    /** Returns true when the tell starts, false when it already runs. */
    fun startTell(duration: Float = TELL_DUR): Boolean {
        if (phase == WilyMechCubePrinterPhase.TELL) return false
        tellDuration = duration
        enterPhase(WilyMechCubePrinterPhase.TELL)
        cubesOrdered = false
        return true
    }

    /**
     * The cubes are ordered: the mouth prints once its tell is over. Returns the seconds until then: about 0 after a
     * full tell, more when the card became a cube card late in the vein pulse.
     */
    fun startPrint(): Float {
        cubesOrdered = true
        return max(0f, tellDuration - time)
    }

    /** @param cubesPrinting true while a cube is not finished. Returns true when a print tick sounds. */
    fun update(delta: Float, cubesPrinting: Boolean): Boolean {
        if (phase == WilyMechCubePrinterPhase.OFF) return false
        time += delta
        when (phase) {
            WilyMechCubePrinterPhase.TELL ->
                if (cubesOrdered && time >= tellDuration) enterPhase(WilyMechCubePrinterPhase.PRINT)

            WilyMechCubePrinterPhase.PRINT -> if (!cubesPrinting) close()
            else -> if (time >= PLATE_FRAME_DUR) enterPhase(WilyMechCubePrinterPhase.OFF)
        }
        if (phase != WilyMechCubePrinterPhase.PRINT || time < nextTickTime) return false
        nextTickTime += TICK_INTERVAL
        return true
    }

    fun close() {
        if (phase == WilyMechCubePrinterPhase.TELL || phase == WilyMechCubePrinterPhase.PRINT)
            enterPhase(WilyMechCubePrinterPhase.CLOSE)
    }

    fun reset() = enterPhase(WilyMechCubePrinterPhase.OFF)

    private fun enterPhase(phase: WilyMechCubePrinterPhase) {
        this.phase = phase
        time = 0f
        nextTickTime = 0f
    }
}
