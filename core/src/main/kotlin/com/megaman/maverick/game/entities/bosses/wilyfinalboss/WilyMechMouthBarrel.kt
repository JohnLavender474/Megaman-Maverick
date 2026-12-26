package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The barrel in the mouth of the phase 3 mech: a wide slot muzzle on a block that rides on the jaw plate, behind its
 * teeth. It rises out of the open plate for a mouth pattern ([WilyMechMouthOrbs]), locks its lugs on the plate's rails,
 * and sinks back when the last orb is out. It also rises out of the parted plate to print the cubes
 * ([WilyMechCubePrinter]). The middle of its slot is the mouth, where the glow sits and every orb spawns;
 * the slot is as wide as the glow and faces the room, so it does not turn for any angle.
 *
 * It only draws, and it changes no clock of the plate or of the pattern. On the open plate its top
 * stays under the head's damageable box but for 3 art px of the skirt, and the cockpit stays in view. On the parted plate
 * it covers the console, and Dr. Wily stays in view; there the boss puts a shield on it
 * ([WilyCapsuleHitShapes.placeMouthBarrelShield]), and he takes damage over it.
 */
class WilyMechMouthBarrel {

    companion object {
        const val REGION = "phase_3/mech/jaw_plate/barrel"
        const val CELL_WIDTH = 48
        const val CELL_HEIGHT = 16
        const val FRAMES = 5

        /**
         * The cell's top left when the barrel is locked on the open plate, in art px of the standing mech
         * ([WilyMechPose]): the middle of the slot is then the mouth (128, 98).
         */
        const val CELL_X = 104
        const val CELL_Y = 91

        /** The middle of the slot in the cell. */
        const val SLOT_X = 24
        const val SLOT_Y = 7

        /** Frames: lugs in while it moves, lugs out; the slot dark, warming, hot before a shot, white at the shot. */
        const val MOVING_FRAME = 0
        const val LOCKED_FRAME = 1
        const val CHARGE_FRAME = 2
        const val HOT_FRAME = 3
        const val FLASH_FRAME = 4

        /** Art px under its locked place at each step of the rise: hidden behind the plate, then up and past, to lock. */
        private val RISE_DROPS = intArrayOf(16, 12, 7, 3, -1)
        private const val RISE_STEP_DUR = 1f / 30f
        const val DEPLOY_DUR = 5 * RISE_STEP_DUR

        /** Art px that a shot kicks it down, one step each. */
        private val RECOIL_DROPS = intArrayOf(2, 1)
        private const val RECOIL_STEP_DUR = 0.05f
        const val FLASH_DUR = 0.05f

        /** Seconds the slot stays warm after a shot. */
        const val COOL_DUR = 0.2f

        /**
         * Seconds from the last orb to the stow. With [DEPLOY_DUR] it is shorter than the time that
         * [WilyMechMouthOrbs.openDuration] leaves after the last orb, so the barrel is down before the plate closes.
         */
        const val STOW_DELAY = 0.1f

        /**
         * True while the barrel is to be out for a pattern: one is set that has orbs left (or just fired its last), and the
         * [plate] is down far enough to leave the head open. The barrel orbs of the punch and plate and the sortie
         * set no pattern, so they show no barrel; the cube printer asks for it itself
         * ([WilyMechCubePrinter.barrelWanted]).
         */
        fun wanted(plate: WilyMechJawPlate, orbs: WilyMechMouthOrbs) = !orbs.spent(STOW_DELAY) &&
            (plate.phase == WilyMechJawPlatePhase.DROP || plate.phase == WilyMechJawPlatePhase.OPEN) &&
            plate.frame >= WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME
    }

    /** Seconds of the rise that are done: 0 stowed, [DEPLOY_DUR] locked. */
    private var extension = 0f
    private var timeSinceShot = COOL_DUR

    val isShown: Boolean
        get() = extension > 0f

    val isLocked: Boolean
        get() = extension >= DEPLOY_DUR

    /** Rises while [wanted], sinks otherwise; the same steps both ways. */
    fun update(delta: Float, wanted: Boolean) {
        extension = (extension + if (wanted) delta else -delta).coerceIn(0f, DEPLOY_DUR)
        if (timeSinceShot < COOL_DUR) timeSinceShot += delta
    }

    /** A volley or a sweep orb left the slot: the flash and the recoil start. */
    fun fire() {
        timeSinceShot = 0f
    }

    fun reset() {
        extension = 0f
        timeSinceShot = COOL_DUR
    }

    /**
     * Art px of the barrel (and of the glow in its slot) under its locked place, with the plate at [plateFrame]: the
     * rise, the recoil, and the plate's own drop, since it rides on the plate.
     */
    fun dropOn(plateFrame: Int): Int {
        val own = when {
            !isLocked -> RISE_DROPS[(extension / RISE_STEP_DUR).toInt().coerceAtMost(RISE_DROPS.size - 1)]
            else -> RECOIL_DROPS.getOrElse((timeSinceShot / RECOIL_STEP_DUR).toInt()) { 0 }
        }
        return own + WilyMechJawPlate.dropOf(plateFrame) - WilyMechJawPlate.dropOf(WilyMechJawPlate.OPEN_FRAME)
    }

    /** The frame for the [warmUpTime] of the mouth glow ([WilyVolleyWarmUp]; `NONE` in a freeze and at the defeat). */
    fun frame(warmUpTime: Float) = when {
        !isLocked -> MOVING_FRAME
        timeSinceShot < FLASH_DUR -> FLASH_FRAME
        warmUpTime >= 0f && warmUpTime < WilyVolleyWarmUp.LEAD ->
            if (warmUpTime >= WilyVolleyWarmUp.LEAD / 2f) HOT_FRAME else CHARGE_FRAME

        timeSinceShot < COOL_DUR -> CHARGE_FRAME
        else -> LOCKED_FRAME
    }

    fun flameSlot(flameFrame: Int) = when {
        !isLocked -> MOVING_FRAME
        flameFrame < 0 -> LOCKED_FRAME
        timeSinceShot < FLASH_DUR -> FLASH_FRAME
        flameFrame >= 5 -> HOT_FRAME
        else -> CHARGE_FRAME
    }

    /** The frame for the light of the cube printer ([WilyMechCubePrinter.glow]; 0 in a freeze and at the defeat). */
    fun printFrame(glow: Float) = when {
        !isLocked -> MOVING_FRAME
        glow <= 0f -> LOCKED_FRAME
        glow < 0.5f -> CHARGE_FRAME
        else -> HOT_FRAME
    }
}
