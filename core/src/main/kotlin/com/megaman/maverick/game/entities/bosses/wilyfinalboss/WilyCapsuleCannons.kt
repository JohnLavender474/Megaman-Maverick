package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/** The strips of the capsule's cannon art (phases 2 and 3). */
enum class WilyCapsuleCannonStrip(val key: String, val frameSize: Int, val frames: Int) {
    IDLE("phase_2/cannon/idle", 32, 4),
    CHARGE_UP("phase_2/cannon/charge_up", 64, 12),
    LAUNCH_MUZZLE("phase_2/cannon/launch_muzzle", 80, 7)
}

/**
 * The cannon art of the capsule: the holes, which strip a hole shows and its frame. The strips are drawn for the left
 * hole; the right hole flips them in x, and the bottom hole turns them a quarter turn so that they point down.
 */
object WilyCapsuleCannons {

    /** The side holes' centers, in game px from the body center (the hull sprite center is 16 game px above it). */
    const val SIDE_HOLE_X = 88f
    const val SIDE_HOLE_Y = -2f

    /**
     * The bottom barrel's mouth (hard mode), in game px from the body center: frame (64, 122) of the capsule art, the
     * same point as [WilyCapsuleHitShapes.bottomMouth] with the barrel not tucked.
     */
    const val BOTTOM_HOLE_Y = -100f

    /** The charge-up starts at this ratio of the phase 2 cannon clock, as the old glow did. */
    const val CHARGE_UP_START_RATIO = 0.8f

    /**
     * The length of the charge-up sound: the phase 2 cannon clock starts its last [CHARGE_UP_SOUND_DURATION] only when
     * the hover or rest has that long left, so that the sound always ends at the launch.
     */
    const val CHARGE_UP_SOUND_DURATION = 1.1f

    const val LAUNCH_MUZZLE_DURATION = 0.35f

    private const val IDLE_FRAME_DUR = 0.2f
    private const val CHARGE_UP_STAGES = 6
    private const val CHARGE_UP_FLICKER_DUR = 0.05f
    private const val LAUNCH_MUZZLE_FRAME_DUR = 0.05f

    /** The loop of the clock that the idle and flicker frames read: a whole number of both loops. */
    const val ART_CLOCK_LOOP = 0.8f

    fun idleFrame(artClock: Float) = Math.floorMod((artClock / IDLE_FRAME_DUR).toInt(), WilyCapsuleCannonStrip.IDLE.frames)

    /**
     * The charge-up frame at [progress] (0 to 1) of the charge: 6 stages of 2 frames, and the flicker between the 2
     * frames of a stage runs on [artClock], so a charge that the cannon clock holds still flickers.
     */
    fun chargeUpFrame(progress: Float, artClock: Float): Int {
        val stage = (progress * CHARGE_UP_STAGES).toInt().coerceIn(0, CHARGE_UP_STAGES - 1)
        val flicker = Math.floorMod((artClock / CHARGE_UP_FLICKER_DUR).toInt(), 2)
        return stage * 2 + flicker
    }

    /** The progress of the phase 2 charge-up at the cannon clock's [ratio]; below 0 before the charge-up. */
    fun phase2ChargeUpProgress(ratio: Float) = (ratio - CHARGE_UP_START_RATIO) / (1f - CHARGE_UP_START_RATIO)

    fun launchMuzzleFrame(timeSinceLaunch: Float) = (timeSinceLaunch / LAUNCH_MUZZLE_FRAME_DUR).toInt()
        .coerceIn(0, WilyCapsuleCannonStrip.LAUNCH_MUZZLE.frames - 1)
}
