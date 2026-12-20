package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleLashPath.LashPathPhase
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.acos

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

/** A floor stab at x 8, 0.75 tiles over the floor at 1; the anchor at 9.5; the lash inside 1.5 to 14.5. */
private const val STAB_X = 8f
private const val STAB_Y = 1.75f
private const val ANCHOR_Y = 9.5f
private const val BOUNDS_MIN = 1.5f
private const val BOUNDS_MAX = 14.5f

private class LashFrame(val phase: LashPathPhase, val tip: Vector2)

/** Runs one lash toward [direction] with Mega Man at [megamanX] and returns each frame (tiles), the first at the cue. */
private fun runLash(direction: Float, megamanX: Float, lashSpeed: Float = 9f): List<LashFrame> {
    val path = WilyCapsuleTentacleLashPath()
    path.beginWindup(
        fromX = STAB_X * T,
        fromY = STAB_Y * T,
        sweepDirection = direction,
        boundsMinX = BOUNDS_MIN * T,
        boundsMaxX = BOUNDS_MAX * T
    )
    val frames = ArrayList<LashFrame>()
    frames.add(LashFrame(path.phase, path.tip(Vector2()).scl(1f / T)))
    var guard = 0
    while (path.phase != LashPathPhase.DONE && guard++ < 600) {
        path.update(STEP)
        if (path.windupDone) path.beginSwing(
            anchorY = ANCHOR_Y * T,
            megamanX = megamanX * T,
            lashSpeed = lashSpeed
        )
        frames.add(LashFrame(path.phase, path.tip(Vector2()).scl(1f / T)))
    }
    return frames
}

private fun speeds(frames: List<LashFrame>) = (1 until frames.size).map { frames[it].tip.dst(frames[it - 1].tip) / STEP }

class WilyCapsuleTentacleLashPathTest : DescribeSpec({

    it("winds up 1 tile back at the stab height in 0.4 s, slow at both ends") {
        val frames = runLash(direction = 1f, megamanX = 2f)
        val windup = frames.filter { it.phase == LashPathPhase.WINDUP }
        windup.size shouldBeInRange 24..26
        for (frame in windup) frame.tip.y shouldBe (STAB_Y plusOrMinus 0.001f)
        windup.last().tip.x shouldBe ((STAB_X - WilyCapsuleTentacleLashPath.WINDUP_DISTANCE) plusOrMinus 0.01f)
        val windupSpeeds = speeds(windup)
        windupSpeeds.first() shouldBeLessThan windupSpeeds.max() * 0.25f
        windupSpeeds.last() shouldBeLessThan windupSpeeds.max() * 0.25f
    }

    it("sweeps at the stab height, then curves up into the rise with no corner, 6 tiles past the stab") {
        val frames = runLash(direction = 1f, megamanX = 2f)
        val swing = frames.filter { it.phase == LashPathPhase.SWING }
        var turnedMost = 0f
        for (i in 2 until swing.size) {
            val a = swing[i - 1].tip.cpy().sub(swing[i - 2].tip)
            val b = swing[i].tip.cpy().sub(swing[i - 1].tip)
            if (a.len() < 0.02f || b.len() < 0.02f) continue
            val turn = acos((a.dot(b) / (a.len() * b.len())).coerceIn(-1f, 1f)) * MathUtils.radiansToDegrees
            turnedMost = maxOf(turnedMost, turn)
        }
        withClue("largest turn between two frames, degrees") { turnedMost shouldBeLessThan 15f }
        val top = frames.last().tip
        top.x shouldBe ((STAB_X + WilyCapsuleTentacleLashPath.SWEEP_DISTANCE) plusOrMinus 0.001f)
        top.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
        for (frame in swing) if (frame.tip.x < top.x - WilyCapsuleTentacleLashPath.ARC_RADIUS_X - 0.01f)
            frame.tip.y shouldBe (STAB_Y plusOrMinus 0.001f)
    }

    it("eases the swing in and out: a slow start, a fast middle, an overshoot past the top and a settle back to it") {
        val frames = runLash(direction = -1f, megamanX = 14f)
        val swing = frames.filter { it.phase == LashPathPhase.SWING }
        val swingSpeeds = speeds(swing)
        val peak = swingSpeeds.max()
        swingSpeeds.first() shouldBeLessThan peak * 0.2f
        swingSpeeds.last() shouldBeLessThan peak * 0.2f
        val peakAt = swingSpeeds.indexOf(peak).toFloat() / swingSpeeds.size
        peakAt shouldBeGreaterThan 0.3f
        peakAt shouldBeLessThan 0.7f
        val apex = frames.maxOf { it.tip.y }
        apex shouldBe ((ANCHOR_Y + WilyCapsuleTentacleLashPath.OVERSHOOT) plusOrMinus 0.01f)
        frames.last().tip.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
        frames.count { it.phase == LashPathPhase.SETTLE } shouldBeInRange 14..17
    }

    it("never rises within 2 tiles of Mega Man on a sweep toward him, and keeps every x inside the bounds") {
        var megamanX = 0.5f
        while (megamanX <= 15.5f) {
            for (direction in floatArrayOf(-1f, 1f)) {
                if (direction * (megamanX - STAB_X) < -1f) continue
                val frames = runLash(direction = direction, megamanX = megamanX)
                for (frame in frames) withClue("Mega Man $megamanX, direction $direction, tip ${frame.tip}") {
                    frame.tip.x shouldBeGreaterThanOrEqual BOUNDS_MIN - 0.001f
                    frame.tip.x shouldBeLessThanOrEqual BOUNDS_MAX + 0.001f
                    if (frame.tip.y > STAB_Y + 0.25f)
                        abs(frame.tip.x - megamanX) shouldBeGreaterThanOrEqual
                            WilyCapsuleTentacleLashPath.RISE_CLEAR_X - 0.01f
                }
            }
            megamanX += 0.25f
        }
    }
})
