package com.megaman.maverick.game.entities.hazards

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
import kotlin.math.sqrt

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

/** A floor stab at x 8, 0.75 tiles over the floor at 1; the anchor 8 tiles up; the lash inside 1.5 to 14.5. */
private const val STAB_X = 8f
private const val STAB_Y = 1.75f
private const val ANCHOR_Y = 9.5f
private const val BOUNDS_MIN = 1.5f
private const val BOUNDS_MAX = 14.5f

private class LashFrame(val phase: LashPathPhase, val tip: Vector2)

/**
 * Runs one lash from a stab at ([stabX], [STAB_Y]) under an anchor at ([anchorX], [ANCHOR_Y]), toward [direction],
 * with Mega Man at [megamanX], and returns each frame (tiles), the first at the cue.
 */
private fun runLash(
    direction: Float,
    megamanX: Float,
    anchorX: Float = STAB_X,
    stabX: Float = STAB_X,
    lashSpeed: Float = 9f
): List<LashFrame> {
    val path = WilyCapsuleTentacleLashPath()
    val lineX = stabX - anchorX
    val lineY = STAB_Y - ANCHOR_Y
    val lineLength = sqrt(lineX * lineX + lineY * lineY)
    path.beginWindup(
        fromX = stabX * T,
        fromY = STAB_Y * T,
        lineX = lineX / lineLength,
        lineY = lineY / lineLength,
        lineLength = lineLength * T,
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

/** The radius (tiles) of the circle through three points; infinite for points on a line. */
private fun circumradius(a: Vector2, b: Vector2, c: Vector2): Float {
    val cross = abs((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x))
    return if (cross < 1e-7f) Float.MAX_VALUE else a.dst(b) * b.dst(c) * c.dst(a) / (2f * cross)
}

/** The tightest turn (tiles) of the swing, from circles through points 0.25 tiles apart along it. */
private fun tightestTurn(frames: List<LashFrame>): Float {
    val points = ArrayList<Vector2>()
    for (frame in frames.filter { it.phase == LashPathPhase.SWING })
        if (points.isEmpty() || points.last().dst(frame.tip) >= 0.25f) points.add(frame.tip)
    var tightest = Float.MAX_VALUE
    for (i in 1 until points.size - 1) {
        val a = Vector2(points[i]).sub(points[i - 1])
        val b = Vector2(points[i + 1]).sub(points[i])
        if (a.dot(b) < 0f) continue
        tightest = minOf(tightest, circumradius(points[i - 1], points[i], points[i + 1]))
    }
    return tightest
}

class WilyCapsuleTentacleLashPathTest : DescribeSpec({

    it("winds up back along its straight body, toward the anchor, at least 1 tile, in 0.4 s, slow at both ends") {
        val frames = runLash(direction = 1f, megamanX = 2f, anchorX = 6f)
        val windup = frames.filter { it.phase == LashPathPhase.WINDUP }
        windup.size shouldBeInRange 24..26
        val stab = Vector2(STAB_X, STAB_Y)
        val anchor = Vector2(6f, ANCHOR_Y)
        val line = Vector2(anchor).sub(stab).nor()
        for (frame in windup) {
            val off = Vector2(frame.tip).sub(stab)
            abs(off.crs(line)) shouldBeLessThan 0.001f
        }
        windup.last().tip.dst(stab) shouldBeGreaterThanOrEqual WilyCapsuleTentacleLashPath.WINDUP_DISTANCE - 0.01f
        val windupSpeeds = speeds(windup)
        windupSpeeds.first() shouldBeLessThan windupSpeeds.max() * 0.25f
        windupSpeeds.last() shouldBeLessThan windupSpeeds.max() * 0.25f
    }

    it("sweeps at the stab height, never under it, and rises over the anchor's height 6 tiles past the stab") {
        val frames = runLash(direction = 1f, megamanX = 2f)
        val swing = frames.filter { it.phase == LashPathPhase.SWING }
        for (frame in swing) frame.tip.y shouldBeGreaterThanOrEqual STAB_Y - 0.001f
        val top = frames.last().tip
        top.x shouldBe ((STAB_X + WilyCapsuleTentacleLashPath.SWEEP_DISTANCE) plusOrMinus 0.001f)
        top.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
        swing.count { abs(it.tip.y - STAB_Y) < 0.001f } shouldBeInRange 1..200
    }

    it("turns no tighter than 1.5 tiles anywhere on the swing: any anchor, stab, sweep and Mega Man") {
        var tightest = Float.MAX_VALUE
        var worst = ""
        for (anchorX in floatArrayOf(3f, 5f, 8f, 11f, 13f)) for (stabX in floatArrayOf(2.5f, 5f, 8f, 11f, 13.5f))
            for (direction in floatArrayOf(-1f, 1f)) for (megamanX in floatArrayOf(1f, 4f, 8f, 12f, 15f)) {
                val turn = tightestTurn(runLash(direction, megamanX, anchorX = anchorX, stabX = stabX))
                if (turn < tightest) {
                    tightest = turn
                    worst = "anchor $anchorX, stab $stabX, direction $direction, Mega Man $megamanX"
                }
            }
        withClue("tightest turn (tiles) at $worst") {
            tightest shouldBeGreaterThan WilyCapsuleTentacleLashPath.TURN_RADIUS - 0.02f
        }
    }

    it("sweeps the other way when the bound leaves no room for its turns") {
        val frames = runLash(direction = -1f, megamanX = 8f, anchorX = 5f, stabX = 2.5f)
        frames.last().tip.x shouldBeGreaterThan 2.5f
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
        apex shouldBe ((ANCHOR_Y + 0.75f) plusOrMinus 0.01f)
        frames.last().tip.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
        frames.count { it.phase == LashPathPhase.SETTLE } shouldBeInRange 14..17
    }

    it("never rises within 2 tiles of Mega Man past the sweep's start on a sweep toward him, and keeps every x inside the bounds") {
        var megamanX = 0.5f
        while (megamanX <= 15.5f) {
            for (direction in floatArrayOf(-1f, 1f)) {
                if (direction * (megamanX - STAB_X) < -1f) continue
                val frames = runLash(direction = direction, megamanX = megamanX)
                var swept = false
                for (frame in frames) withClue("Mega Man $megamanX, direction $direction, tip ${frame.tip}") {
                    frame.tip.x shouldBeGreaterThanOrEqual BOUNDS_MIN - 0.001f
                    frame.tip.x shouldBeLessThanOrEqual BOUNDS_MAX + 0.001f
                    if (frame.phase == LashPathPhase.SWING && frame.tip.y < STAB_Y + 0.001f) swept = true
                    if (swept && frame.tip.y > STAB_Y + 0.25f)
                        abs(frame.tip.x - megamanX) shouldBeGreaterThanOrEqual
                            WilyCapsuleTentacleLashPath.RISE_CLEAR_X - 0.01f
                }
            }
            megamanX += 0.25f
        }
    }
})
