package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.time.Timer
import com.megaman.maverick.game.ConstVals

/**
 * Where the phase 2 hull is, in game px: an [anchor] that the hops and the attacks move, plus a small bob while the
 * capsule is settled, plus a pull toward a claw stuck in the floor. The boss sets the body center to [hullCenter]
 * each frame, so the fixtures move with the hull.
 */
class WilyCapsuleHullMotion {

    companion object {
        const val BOB_AMPLITUDE = 0.25f * ConstVals.PPM
        const val BOB_PERIOD = 1.6f
        const val BOB_EASE_DUR = 0.3f
        const val PULL_SPEED = 8f * ConstVals.PPM
        const val PULL_RELEASE_SPEED = 4f * ConstVals.PPM
    }

    /** The attacks move it directly; a hop sets it at each [updateHop] until the hop ends. */
    val anchor = Vector2()

    /** True from the start of a hop's lean to the end of the hop. */
    val hopping: Boolean
        get() = !leanTimer.isFinished() || !hopTimer.isFinished()

    /** True in the first half of a hop after its lean, while the eased hop speeds up. */
    val hopAccelerating: Boolean
        get() = leanTimer.isFinished() && !hopTimer.isFinished() && hopTimer.getRatio() < 0.5f

    /** The seconds left of the hop, its lean included; 0 when no hop runs. */
    val hopTimeLeft: Float
        get() = leanTimer.duration - leanTimer.time + hopTimer.duration - hopTimer.time

    private val hopFrom = Vector2()
    private val hopTo = Vector2()
    private val leanTo = Vector2()
    private val leanTimer = Timer().setToEnd()
    private val hopTimer = Timer().setToEnd()
    private var bobClock = 0f
    private var bobWeight = 0f
    private var bobOffset = 0f
    private val pull = Vector2()

    fun reset(at: Vector2) {
        anchor.set(at)
        leanTimer.setToEnd()
        hopTimer.setToEnd()
        bobClock = 0f
        bobWeight = 0f
        bobOffset = 0f
        pull.setZero()
    }

    /**
     * Starts a hop to [to] that takes [duration] seconds. With a [leanDuration], the hull first leans up to
     * [leanDistance] (game px) toward [to] in that time, and the hop starts from the lean.
     */
    fun startHop(to: Vector2, duration: Float, leanDuration: Float = 0f, leanDistance: Float = 0f) {
        hopFrom.set(anchor)
        hopTo.set(to)
        leanTo.set(to).sub(anchor)
        val length = leanTo.len()
        if (length > 0f) leanTo.scl(minOf(leanDistance, length) / length)
        leanTo.add(anchor)
        leanTimer.resetDuration(leanDuration)
        hopTimer.resetDuration(duration)
    }

    /**
     * Eases the anchor in and out to the lean, then from there to the station; the anchor holds while this is not
     * called.
     */
    fun updateHop(delta: Float) {
        if (!leanTimer.isFinished()) {
            leanTimer.update(delta)
            anchor.set(hopFrom).lerp(leanTo, smoothstep(leanTimer.getRatio()))
            if (leanTimer.isFinished()) hopFrom.set(leanTo)
            return
        }
        if (hopTimer.isFinished()) return
        hopTimer.update(delta)
        anchor.set(hopFrom).lerp(hopTo, smoothstep(hopTimer.getRatio()))
    }

    private fun smoothstep(ratio: Float) = ratio * ratio * (3f - 2f * ratio)

    /**
     * The bob runs only when [bobOn] and no hop runs; its weight eases. The pull moves toward [pullGoal] (an offset
     * in game px, zero for none) at [PULL_SPEED], and back to zero at [PULL_RELEASE_SPEED].
     */
    fun updateBobAndPull(delta: Float, bobOn: Boolean, pullGoal: Vector2) {
        bobClock = (bobClock + delta) % BOB_PERIOD
        val weightStep = delta / BOB_EASE_DUR
        bobWeight = if (bobOn && !hopping) minOf(1f, bobWeight + weightStep) else maxOf(0f, bobWeight - weightStep)
        val eased = bobWeight * bobWeight * (3f - 2f * bobWeight)
        bobOffset = BOB_AMPLITUDE * eased * MathUtils.sin(MathUtils.PI2 * bobClock / BOB_PERIOD)

        val speed = if (pullGoal.isZero) PULL_RELEASE_SPEED else PULL_SPEED
        val dx = pullGoal.x - pull.x
        val dy = pullGoal.y - pull.y
        val distance = Vector2.len(dx, dy)
        val step = speed * delta
        if (distance <= step) pull.set(pullGoal)
        else pull.add(dx / distance * step, dy / distance * step)
    }

    fun hullCenter(out: Vector2): Vector2 = out.set(anchor).add(pull).add(0f, bobOffset)
}
