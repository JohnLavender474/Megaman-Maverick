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

    val hopping: Boolean
        get() = !hopTimer.isFinished()

    private val hopFrom = Vector2()
    private val hopTo = Vector2()
    private val hopTimer = Timer().setToEnd()
    private var bobClock = 0f
    private var bobWeight = 0f
    private var bobOffset = 0f
    private val pull = Vector2()

    fun reset(at: Vector2) {
        anchor.set(at)
        hopTimer.setToEnd()
        bobClock = 0f
        bobWeight = 0f
        bobOffset = 0f
        pull.setZero()
    }

    fun startHop(to: Vector2, duration: Float) {
        hopFrom.set(anchor)
        hopTo.set(to)
        hopTimer.resetDuration(duration)
    }

    /** Eases the anchor in and out from the hop start to its station; the anchor holds while this is not called. */
    fun updateHop(delta: Float) {
        if (hopTimer.isFinished()) return
        hopTimer.update(delta)
        val ratio = hopTimer.getRatio()
        val eased = ratio * ratio * (3f - 2f * ratio)
        anchor.set(hopFrom).lerp(hopTo, eased)
    }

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
