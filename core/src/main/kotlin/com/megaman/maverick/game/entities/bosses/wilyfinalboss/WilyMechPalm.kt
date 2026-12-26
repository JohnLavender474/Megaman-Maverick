package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset

/**
 * The steps of the palm attack: the fist stirs ([TELL]: it draws back slowly and waits), turns upright, flies out, opens, and its
 * eye comes out ([POP]). In [WATCH] the eye shoots and takes hits. Then its shutter closes and it goes in ([RETRACT]),
 * and the hand closes and turns back.
 */
enum class WilyMechPalmBeat { TELL, TURN, FLY_OUT, OPEN, POP, WATCH, RETRACT, CLOSE, TURN_BACK }

/**
 * The clock of the palm attack of a phase 3 fist (`WilyMechFist`): its beats, its hover, and the shots of the eye. The
 * art is in [WilyMechPalmPose]. It runs only while the fist updates, so a freeze holds it.
 *
 * The shots are spread evenly over [WilyMechPalmBeat.WATCH]. Each has a charge of [CHARGE_DUR]; the aim follows
 * Mega Man until [AIM_LOCK_LEAD] before the shot, and again once the flash of the shot is over.
 *
 * @param shoot Shoots one orb at the aim.
 */
class WilyMechPalm(
    private val playSound: (SoundAsset) -> Unit,
    private val stopSound: (SoundAsset) -> Unit,
    private val shoot: () -> Unit
) {

    companion object {
        /** The fist draws back, then waits there: a rider has this long to leave before the hand turns. */
        private const val TELL_DUR = 0.9f
        private const val TELL_DUR_HARD = 0.8f
        private const val DRAW_BACK_DUR = 0.5f
        private const val DRAW_BACK_DUR_HARD = 0.4f
        private const val TURN_DUR = WilyMechPalmPose.TURN_FRAMES * WilyMechPalmPose.TURN_FRAME_DUR
        private const val FLY_OUT_DUR = 0.55f
        private const val OPEN_DUR = WilyMechPalmPose.OPEN_FRAMES * WilyMechPalmPose.OPEN_FRAME_DUR
        private val POP_DUR = WilyMechPalmPose.POP_FRAME_DURS.sum()
        private val RETRACT_DUR = WilyMechPalmPose.SHUTTER_MOVE_DUR + WilyMechPalmPose.RETRACT_FRAME_DURS.sum()

        /** The window: the eye takes hits for this long. With 5 shots, under 4 s cuts the charge of the first one. */
        const val WATCH_DUR = 4.4f
        const val WATCH_DUR_HARD = 4f

        /**
         * The eye takes no hit for this long after one. A jump passes the eye's height twice, about 0.3 s apart, so
         * both passes count.
         */
        const val HIT_DUR = 0.2f

        const val CHARGE_DUR = 0.6f
        const val CHARGE_DUR_HARD = 0.5f
        const val AIM_LOCK_LEAD = 0.12f

        /** The last shot comes this long before the eye goes in, and each other one as long before its share ends. */
        private const val SHOT_TAIL = 0.3f

        /**
         * The fist's center as the left hand hovers, in art px of the room: the thumb is 6 px off the wall, and the
         * eye at y 165, where the shot of a jump (y 141 to 197) and one from a wall reach it.
         */
        const val HOVER_X = 8f + WilyMechPalmPose.CENTER_IN_CELL_X
        const val HOVER_EYE_Y = 165f
        const val HOVER_Y = HOVER_EYE_Y + WilyMechPalmPose.CENTER_IN_CELL_Y - WilyMechPalmPose.EYE_Y

        /**
         * The hand comes to its hover place this much higher and lowers itself as it opens. Its flame points down and
         * would come down on a Mega Man who stands there: it stops 2 art px over him first, so he sees it and walks off.
         * The hand rises again as it closes, so that it turns back over him.
         */
        private const val LOWER_Y = 26f
        private val LOWER_DUR = OPEN_DUR + POP_DUR
        private val RAISE_DUR = RETRACT_DUR + OPEN_DUR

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

    /** True from the first look after the pop until the shutter closes: the only time that the eye takes hits. */
    val eyeOut: Boolean
        get() = beat == WilyMechPalmBeat.WATCH

    /** True while the open hand has an empty socket and the eye is drawn over it. */
    val eyeDrawn: Boolean
        get() = beat in WilyMechPalmBeat.POP..WilyMechPalmBeat.RETRACT

    val shutterHalfOpen: Boolean
        get() = (beat == WilyMechPalmBeat.WATCH || beat == WilyMechPalmBeat.RETRACT) &&
            time < WilyMechPalmPose.SHUTTER_MOVE_DUR

    val isUpright: Boolean
        get() = beat != WilyMechPalmBeat.TELL

    val isTurning: Boolean
        get() = beat == WilyMechPalmBeat.TURN || beat == WilyMechPalmBeat.TURN_BACK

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
    }

    /** The boss is frozen, or the fist goes: the charge makes no sound. */
    fun silence() {
        if (chargeSounds) stopSound(SoundAsset.WILY_EYE_CHARGE_SOUND)
        chargeSounds = false
    }

    /**
     * Runs the attack for [delta] seconds; [degreesToPlayer] is the line from the eye to Mega Man. Returns true once
     * the fist has turned back.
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
        if (timeToShot() > AIM_LOCK_LEAD && muzzleFrame() < 0)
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
        WilyMechPalmBeat.POP -> POP_DUR
        WilyMechPalmBeat.RETRACT -> RETRACT_DUR
        WilyMechPalmBeat.WATCH -> watchDuration()
    }

    private fun watchDuration() = if (inHardMode) WATCH_DUR_HARD else WATCH_DUR

    private fun chargeDuration() = if (inHardMode) CHARGE_DUR_HARD else CHARGE_DUR

    /** Seconds until the next shot, or [Float.MAX_VALUE] after the last one. */
    private fun timeToShot() =
        if (shotsFired >= shots) Float.MAX_VALUE
        else (shotsFired + 1) * watchDuration() / shots - SHOT_TAIL - time

    private fun charging() = eyeOut && timeToShot() <= chargeDuration()

    /** How much of its draw-back the fist has done, 0 to 1: a slow one, at the start of the tell. */
    fun drawBackRatio() =
        if (beat != WilyMechPalmBeat.TELL) 1f
        else WilyMechFistCurves.drawBackRatio(
            time = time,
            duration = if (inHardMode) DRAW_BACK_DUR_HARD else DRAW_BACK_DUR
        )

    /** How far the fist is on its way out to the hover place, 0 to 1. */
    fun flyOutRatio(): Float = smooth(time / FLY_OUT_DUR)

    /** How far the hand is down from its first hover place, 0 to 1 ([LOWER_Y]). */
    private fun loweredRatio() = when (beat) {
        WilyMechPalmBeat.RETRACT -> 1f - smooth(time / RAISE_DUR)
        WilyMechPalmBeat.CLOSE -> 1f - smooth((RETRACT_DUR + time) / RAISE_DUR)
        WilyMechPalmBeat.TURN_BACK -> 0f
        else -> smooth(hoverTime / LOWER_DUR)
    }

    private fun smooth(ratio: Float): Float = Interpolation.smooth.apply(ratio.coerceAtMost(1f))

    /** The hover place of the fist of [side], with the drift, in art px of the room. */
    fun hoverPlace(side: WilyMechSide, out: Vector2): Vector2 {
        val ease = smooth(hoverTime / DRIFT_EASE_DUR)
        val x = WilyMechFistMotion.mirrorX(
            x = HOVER_X,
            side = side
        )
        return out.set(
            x + ease * DRIFT_X * MathUtils.sin(MathUtils.PI2 * hoverTime / DRIFT_X_PERIOD),
            HOVER_Y - LOWER_Y * (1f - loweredRatio()) +
                ease * DRIFT_Y * MathUtils.sin(MathUtils.PI2 * hoverTime / DRIFT_Y_PERIOD)
        )
    }

    /** The frame of the turn strip, or -1 outside the turns. */
    fun turnFrame() = when (beat) {
        WilyMechPalmBeat.TURN -> step(
            frameDuration = WilyMechPalmPose.TURN_FRAME_DUR,
            frames = WilyMechPalmPose.TURN_FRAMES
        )
        WilyMechPalmBeat.TURN_BACK ->
            WilyMechPalmPose.TURN_FRAMES - 1 - step(
                frameDuration = WilyMechPalmPose.TURN_FRAME_DUR,
                frames = WilyMechPalmPose.TURN_FRAMES
            )

        else -> -1
    }

    /** The step of the opening: 0 the closed fist, the last one the open hand. */
    fun openFrame() = when (beat) {
        WilyMechPalmBeat.OPEN -> step(
            frameDuration = WilyMechPalmPose.OPEN_FRAME_DUR,
            frames = WilyMechPalmPose.OPEN_FRAMES
        )
        WilyMechPalmBeat.CLOSE ->
            WilyMechPalmPose.OPEN_FRAMES - 1 - step(
                frameDuration = WilyMechPalmPose.OPEN_FRAME_DUR,
                frames = WilyMechPalmPose.OPEN_FRAMES
            )

        WilyMechPalmBeat.POP, WilyMechPalmBeat.WATCH, WilyMechPalmBeat.RETRACT -> WilyMechPalmPose.OPEN_FRAMES - 1
        else -> 0
    }

    /** The frame of the pop strip on the eye's way out and in, or -1 while the ball shows a look. */
    fun popFrame() = when (beat) {
        WilyMechPalmBeat.POP -> frameAt(
            durations = WilyMechPalmPose.POP_FRAME_DURS,
            at = time
        )

        WilyMechPalmBeat.RETRACT -> if (shutterHalfOpen) -1 else WilyMechPalmPose.RETRACT_FRAMES[
            frameAt(
                durations = WilyMechPalmPose.RETRACT_FRAME_DURS,
                at = time - WilyMechPalmPose.SHUTTER_MOVE_DUR
            )
        ]

        else -> -1
    }

    /** The frame of the look's charge strip, or -1 while the eye does not charge. */
    fun chargeFrame(): Int {
        if (!charging()) return -1
        val chargeTime = chargeDuration() - timeToShot()
        val heldFor = chargeTime - WilyMechPalmPose.CHARGE_HELD_FRAME * WilyMechPalmPose.CHARGE_FRAME_DUR
        return if (heldFor < 0f) (chargeTime / WilyMechPalmPose.CHARGE_FRAME_DUR).toInt()
        else WilyMechPalmPose.CHARGE_HELD_FRAME + (heldFor / WilyMechPalmPose.CHARGE_FLICKER_DUR).toInt() % 2
    }

    fun shooting() = eyeOut && timeSinceShot < WilyMechPalmPose.SHOOT_FRAME_DUR

    /** The frame of the muzzle's flash, or -1. */
    fun muzzleFrame(): Int {
        if (!eyeOut || timeSinceShot >= WilyMechPalmPose.MUZZLE_FRAMES * WilyMechPalmPose.MUZZLE_FRAME_DUR) return -1
        return (timeSinceShot / WilyMechPalmPose.MUZZLE_FRAME_DUR).toInt()
            .coerceAtMost(WilyMechPalmPose.MUZZLE_FRAMES - 1)
    }

    /** The spark at the dent of a cracked eye, or -1. */
    fun sparkFrame(): Int {
        val sparkTime = hoverTime % WilyMechPalmPose.SPARK_PERIOD
        return if (!eyeOut || sparkTime >= WilyMechPalmPose.SPARK_DUR) -1
        else (sparkTime / WilyMechPalmPose.SPARK_FRAME_DUR).toInt() % WilyMechPalmPose.SPARK_FRAMES
    }

    /** The frame at [at] seconds of a strip with a duration per frame. */
    private fun frameAt(durations: FloatArray, at: Float): Int {
        var end = 0f
        for (i in durations.indices) {
            end += durations[i]
            if (at < end) return i
        }
        return durations.lastIndex
    }

    private fun step(frameDuration: Float, frames: Int) = (time / frameDuration).toInt().coerceAtMost(frames - 1)
}
