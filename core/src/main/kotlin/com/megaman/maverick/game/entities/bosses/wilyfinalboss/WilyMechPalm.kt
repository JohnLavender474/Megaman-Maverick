package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset

/**
 * The steps of the palm attack: the fist blinks at rest ([TELL]), turns upright, flies out, opens, and its eye comes out
 * ([POP]). In [WATCH] the eye shoots and takes hits. Then it goes in ([RETRACT]), the hand closes and turns back.
 */
enum class WilyMechPalmBeat { TELL, TURN, FLY_OUT, OPEN, POP, WATCH, RETRACT, CLOSE, TURN_BACK }

/**
 * The clock of the palm attack of a phase 3 fist (`WilyMechFist`): its beats, its hover, and the shots of the eye. The
 * art is in [WilyMechPalmPose]. It runs only while the fist updates, so a freeze holds it.
 *
 * The shots are spread evenly over [WilyMechPalmBeat.WATCH]. Each has a charge of [CHARGE_DUR]; the aim follows Mega Man
 * until [AIM_LOCK_LEAD] before the shot, and again once the eye has shot.
 *
 * @param shoot Shoots one orb at the aim.
 */
class WilyMechPalm(
    private val playSound: (SoundAsset) -> Unit,
    private val stopSound: (SoundAsset) -> Unit,
    private val shoot: () -> Unit
) {

    companion object {
        /** The fist's own tell: with the tell of the part (0.4 s) a rider has 0.9 s (hard 0.8 s) to leave. */
        private const val TELL_DUR = 0.5f
        private const val TELL_DUR_HARD = 0.4f
        private const val TURN_DUR = WilyMechPalmPose.TURN_FRAMES * WilyMechPalmPose.TURN_FRAME_DUR
        private const val FLY_OUT_DUR = 0.55f
        private const val OPEN_DUR = WilyMechPalmPose.OPEN_FRAMES * WilyMechPalmPose.OPEN_FRAME_DUR
        private const val POP_DUR = WilyMechPalmPose.POP_FRAMES * WilyMechPalmPose.POP_FRAME_DUR

        /** The window: the eye takes hits for this long. */
        const val WATCH_DUR = 5.5f
        const val WATCH_DUR_HARD = 4.5f

        /**
         * The eye takes no hit for this long after one. A jump passes the eye's height twice, about 0.3 s apart, so
         * both passes count.
         */
        const val HIT_DUR = 0.2f

        const val CHARGE_DUR = 0.6f
        const val CHARGE_DUR_HARD = 0.5f
        const val AIM_LOCK_LEAD = 0.12f
        private const val SHOOT_DUR = 0.15f

        /** The last shot comes this long before the eye goes in, and each other one as long before its share ends. */
        private const val SHOT_TAIL = 0.3f

        /** The charge: its first frames once, then the last two in turn, as the sign of the shot. */
        private const val CHARGE_FRAME_DUR = 0.14f
        private const val CHARGE_HELD_FRAME = WilyMechPalmPose.CHARGE_FRAMES - 2
        private const val CHARGE_FLICKER_DUR = 0.05f

        /**
         * The fist's center as the left hand hovers, in art px of the room: the thumb is 6 px off the wall, and the
         * eye at y 165, where the shot of a jump (y 141 to 197) and one from a wall reach it.
         */
        const val HOVER_X = 6f + WilyMechPalmPose.CENTER_IN_CELL_X
        const val HOVER_EYE_Y = 165f
        const val HOVER_Y = HOVER_EYE_Y + WilyMechPalmPose.CENTER_IN_CELL_Y - WilyMechPalmPose.EYE_Y

        /** The drift of the hovering hand, which starts from rest. */
        const val DRIFT_Y = 5f
        const val DRIFT_X = 1.5f
        private const val DRIFT_Y_PERIOD = 3.2f
        private const val DRIFT_X_PERIOD = 2.3f
        private const val DRIFT_EASE_DUR = 0.6f

        /** The steepest line over or under level that an orb takes, also when Mega Man is under or behind the hand. */
        const val MAX_AIM_DEGREES = 75f
    }

    var beat = WilyMechPalmBeat.TELL
        private set

    /** Seconds into [beat]. */
    var time = 0f
        private set

    /** The line to Mega Man in degrees over level, toward the side that the palm faces. */
    var aimDegrees = 0f
        private set

    val look: WilyMechPalmLook
        get() = WilyMechPalmLook.nearest(aimDegrees)

    /** True from the end of the eye's pop until it goes in: the only time that it takes hits. */
    val eyeOut: Boolean
        get() = beat == WilyMechPalmBeat.WATCH

    val upright: Boolean
        get() = beat != WilyMechPalmBeat.TELL

    /** No flame in the turns, as in the other turns of a fist. */
    val flameShown: Boolean
        get() = beat != WilyMechPalmBeat.TURN && beat != WilyMechPalmBeat.TURN_BACK

    private var inHardMode = false
    private var shots = 0
    private var shotsFired = 0

    /** Seconds since the hand came to its hover place, and since the last shot. */
    private var hoverTime = 0f
    private var timeSinceShot = Float.MAX_VALUE
    private var chargeSounds = false

    fun start(shots: Int, inHardMode: Boolean) {
        this.shots = shots
        this.inHardMode = inHardMode
        beat = WilyMechPalmBeat.TELL
        time = 0f
        aimDegrees = 0f
        shotsFired = 0
        hoverTime = 0f
        timeSinceShot = Float.MAX_VALUE
        playSound(SoundAsset.WILY_FIST_TELL_SOUND)
    }

    /** The boss is frozen, or the fist goes: the charge makes no sound. */
    fun silence() {
        if (chargeSounds) stopSound(SoundAsset.WILY_EYE_CHARGE_SOUND)
        chargeSounds = false
    }

    /**
     * Runs the attack for [delta] seconds; [degreesToPlayer] is the line from the eye to Mega Man. Returns true once the
     * fist has turned back.
     */
    fun update(delta: Float, degreesToPlayer: Float): Boolean {
        time += delta
        timeSinceShot += delta
        if (beat > WilyMechPalmBeat.FLY_OUT) hoverTime += delta
        if (beat == WilyMechPalmBeat.WATCH) updateEye(degreesToPlayer)
        if (time < duration()) return false
        if (beat == WilyMechPalmBeat.TURN_BACK) return true
        time -= duration()
        beat = WilyMechPalmBeat.entries[beat.ordinal + 1]
        when (beat) {
            WilyMechPalmBeat.OPEN -> playSound(SoundAsset.WILY_FIST_PALM_OPEN_SOUND)
            WilyMechPalmBeat.CLOSE -> playSound(SoundAsset.WILY_FIST_PALM_CLOSE_SOUND)
            else -> {}
        }
        return false
    }

    private fun updateEye(degreesToPlayer: Float) {
        if (timeToShot() > AIM_LOCK_LEAD && !shooting())
            aimDegrees = degreesToPlayer.coerceIn(-MAX_AIM_DEGREES, MAX_AIM_DEGREES)
        if (charging() && !chargeSounds) {
            chargeSounds = true
            playSound(SoundAsset.WILY_EYE_CHARGE_SOUND)
        }
        if (timeToShot() > 0f) return
        silence()
        shotsFired++
        timeSinceShot = 0f
        playSound(SoundAsset.WILY_EYE_SHOOT_SOUND)
        shoot()
    }

    private fun duration() = when (beat) {
        WilyMechPalmBeat.TELL -> if (inHardMode) TELL_DUR_HARD else TELL_DUR
        WilyMechPalmBeat.TURN, WilyMechPalmBeat.TURN_BACK -> TURN_DUR
        WilyMechPalmBeat.FLY_OUT -> FLY_OUT_DUR
        WilyMechPalmBeat.OPEN, WilyMechPalmBeat.CLOSE -> OPEN_DUR
        WilyMechPalmBeat.POP, WilyMechPalmBeat.RETRACT -> POP_DUR
        WilyMechPalmBeat.WATCH -> watchDuration()
    }

    private fun watchDuration() = if (inHardMode) WATCH_DUR_HARD else WATCH_DUR

    private fun chargeDuration() = if (inHardMode) CHARGE_DUR_HARD else CHARGE_DUR

    /** Seconds until the next shot, or [Float.MAX_VALUE] after the last one. */
    private fun timeToShot() =
        if (shotsFired >= shots) Float.MAX_VALUE
        else (shotsFired + 1) * watchDuration() / shots - SHOT_TAIL - time

    private fun charging() = eyeOut && timeToShot() <= chargeDuration()

    fun timeLeft() = duration() - time

    /** How far the fist is on its way out to the hover place, 0 to 1. */
    fun flyOutRatio(): Float = Interpolation.smooth.apply((time / FLY_OUT_DUR).coerceAtMost(1f))

    /** The hover place of the fist of [side], with the drift, in art px of the room. */
    fun hoverPlace(side: WilyMechSide, out: Vector2): Vector2 {
        val ease = Interpolation.smooth.apply((hoverTime / DRIFT_EASE_DUR).coerceAtMost(1f))
        val x = WilyMechFistMotion.mirrorX(
            x = HOVER_X,
            side = side
        )
        return out.set(
            x + ease * DRIFT_X * MathUtils.sin(MathUtils.PI2 * hoverTime / DRIFT_X_PERIOD),
            HOVER_Y + ease * DRIFT_Y * MathUtils.sin(MathUtils.PI2 * hoverTime / DRIFT_Y_PERIOD)
        )
    }

    /** The frame of the turn strip, or -1 outside the turns. */
    fun turnFrame() = when (beat) {
        WilyMechPalmBeat.TURN -> step(WilyMechPalmPose.TURN_FRAME_DUR, WilyMechPalmPose.TURN_FRAMES)
        WilyMechPalmBeat.TURN_BACK ->
            WilyMechPalmPose.TURN_FRAMES - 1 - step(WilyMechPalmPose.TURN_FRAME_DUR, WilyMechPalmPose.TURN_FRAMES)

        else -> -1
    }

    /** The step of the opening: 0 the closed fist, the last one the open hand with its shutter closed. */
    fun openFrame() = when (beat) {
        WilyMechPalmBeat.OPEN -> step(WilyMechPalmPose.OPEN_FRAME_DUR, WilyMechPalmPose.OPEN_FRAMES)
        WilyMechPalmBeat.CLOSE ->
            WilyMechPalmPose.OPEN_FRAMES - 1 - step(WilyMechPalmPose.OPEN_FRAME_DUR, WilyMechPalmPose.OPEN_FRAMES)

        WilyMechPalmBeat.POP, WilyMechPalmBeat.WATCH, WilyMechPalmBeat.RETRACT -> WilyMechPalmPose.OPEN_FRAMES - 1
        else -> 0
    }

    /** The step of the eye's way out, or -1 while it is not on its way. */
    fun popFrame() = when (beat) {
        WilyMechPalmBeat.POP -> step(WilyMechPalmPose.POP_FRAME_DUR, WilyMechPalmPose.POP_FRAMES)
        WilyMechPalmBeat.RETRACT ->
            WilyMechPalmPose.POP_FRAMES - 1 - step(WilyMechPalmPose.POP_FRAME_DUR, WilyMechPalmPose.POP_FRAMES)

        else -> -1
    }

    /** The frame of the look's charge strip, or -1 while the eye does not charge. */
    fun chargeFrame(): Int {
        if (!charging()) return -1
        val chargeTime = chargeDuration() - timeToShot()
        val heldFor = chargeTime - CHARGE_HELD_FRAME * CHARGE_FRAME_DUR
        return if (heldFor < 0f) (chargeTime / CHARGE_FRAME_DUR).toInt()
        else CHARGE_HELD_FRAME + (heldFor / CHARGE_FLICKER_DUR).toInt() % 2
    }

    fun shooting() = eyeOut && timeSinceShot < SHOOT_DUR

    /** The frame of the muzzle's flash, or -1. */
    fun muzzleFrame(): Int {
        if (!eyeOut || timeSinceShot >= WilyMechPalmPose.MUZZLE_FRAMES * WilyMechPalmPose.MUZZLE_FRAME_DUR) return -1
        return (timeSinceShot / WilyMechPalmPose.MUZZLE_FRAME_DUR).toInt()
            .coerceAtMost(WilyMechPalmPose.MUZZLE_FRAMES - 1)
    }

    private fun step(frameDuration: Float, frames: Int) = (time / frameDuration).toInt().coerceAtMost(frames - 1)
}
