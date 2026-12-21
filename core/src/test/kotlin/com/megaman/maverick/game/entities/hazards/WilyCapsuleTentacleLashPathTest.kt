package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleLashPath.LashPathPhase
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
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

/** A stab in the air, high enough for a downward curl. */
private const val AIR_STAB_Y = 6f

/** The grounds of the real room (tiles: left, right, top): the floor, its two bumps and the wall steps. */
private val ROOM_GROUNDS = arrayOf(
    floatArrayOf(0f, 16f, 1f),
    floatArrayOf(4f, 6f, 2f),
    floatArrayOf(10f, 12f, 2f),
    floatArrayOf(0f, 1f, 3f),
    floatArrayOf(15f, 16f, 3f)
)

private fun roomGrounds() = Array<GameRectangle>().also { grounds ->
    for (ground in ROOM_GROUNDS)
        grounds.add(GameRectangle(ground[0] * T, 0f, (ground[1] - ground[0]) * T, ground[2] * T))
}

/** The top (tiles) of the ground at [x]. */
private fun groundTopAt(x: Float) = ROOM_GROUNDS.filter { x >= it[0] && x <= it[1] }.maxOf { it[2] }

private class LashFrame(val phase: LashPathPhase, val tip: Vector2)

/**
 * Runs one lash from a stab at ([stabX], [stabY]) under an anchor at ([anchorX], [ANCHOR_Y]), toward [direction],
 * with Mega Man's center at ([megamanX], [megamanY]), over the grounds of the real room, and returns each frame (tiles),
 * the first at the cue.
 */
private fun runLash(
    direction: Float,
    megamanX: Float,
    anchorX: Float = STAB_X,
    stabX: Float = STAB_X,
    lashSpeed: Float = 9f,
    stabY: Float = STAB_Y,
    megamanY: Float = stabY
): List<LashFrame> {
    val path = WilyCapsuleTentacleLashPath()
    val lineX = stabX - anchorX
    val lineY = stabY - ANCHOR_Y
    val lineLength = sqrt(lineX * lineX + lineY * lineY)
    path.beginWindup(
        fromX = stabX * T,
        fromY = stabY * T,
        lineX = lineX / lineLength,
        lineY = lineY / lineLength,
        lineLength = lineLength * T,
        sweepDirection = direction,
        boundsMinX = BOUNDS_MIN * T,
        boundsMaxX = BOUNDS_MAX * T
    )
    val grounds = roomGrounds()
    val frames = ArrayList<LashFrame>()
    frames.add(LashFrame(path.phase, path.tip(Vector2()).scl(1f / T)))
    var guard = 0
    while (path.phase != LashPathPhase.DONE && guard++ < 600) {
        path.update(STEP)
        if (path.windupDone) path.beginSwing(
            anchorY = ANCHOR_Y * T,
            megamanX = megamanX * T,
            megamanY = megamanY * T,
            lashSpeed = lashSpeed,
            grounds = grounds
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

    for (direction in floatArrayOf(-1f, 1f)) {
        val megamanX = STAB_X + direction * 0.5f

        it("curls up from a stab in the air when Mega Man is above it or level with it (direction $direction)") {
            for (megamanY in floatArrayOf(AIR_STAB_Y + 3f, AIR_STAB_Y, AIR_STAB_Y - 0.4f)) {
                val frames = runLash(
                    direction = direction,
                    megamanX = megamanX,
                    stabY = AIR_STAB_Y,
                    megamanY = megamanY
                )
                withClue("Mega Man at $megamanY") {
                    frames.last().tip.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
                    frames.last().tip.x shouldBe ((STAB_X + direction * 6f) plusOrMinus 0.001f)
                    frames.minOf { it.tip.y } shouldBeGreaterThanOrEqual AIR_STAB_Y - 0.001f
                }
            }
        }

        it("curls down from a stab in the air when Mega Man is below it, as the mirror of the upward curl (direction $direction)") {
            for (megamanY in floatArrayOf(AIR_STAB_Y - 0.6f, 1.75f)) {
                val frames = runLash(
                    direction = direction,
                    megamanX = megamanX,
                    stabY = AIR_STAB_Y,
                    megamanY = megamanY
                )
                withClue("Mega Man at $megamanY") {
                    val end = frames.last().tip
                    end.x shouldBe ((STAB_X + direction * 6f) plusOrMinus 0.001f)
                    end.y shouldBe ((2f + 0.75f + 0.75f) plusOrMinus 0.001f)
                    frames.minOf { it.tip.y } shouldBe ((2f + 0.75f) plusOrMinus 0.01f)
                    val swing = frames.filter { it.phase == LashPathPhase.SWING }
                    val sweepStart = swing.indexOfFirst { abs(it.tip.y - AIR_STAB_Y) < 0.001f }
                    for (frame in swing.drop(sweepStart)) frame.tip.y shouldBeLessThanOrEqual AIR_STAB_Y + 0.001f
                    swing.count { abs(it.tip.y - AIR_STAB_Y) < 0.001f } shouldBeGreaterThan 3
                    val swingSpeeds = speeds(swing)
                    swingSpeeds.max() shouldBe (18f plusOrMinus 0.2f)
                    swingSpeeds.last() shouldBeLessThan swingSpeeds.max() * 0.2f
                }
            }
        }

        it("keeps the upward curl of a stab with too little height under it (direction $direction)") {
            for (stabY in floatArrayOf(STAB_Y, 3f, 4.9f)) {
                val frames = runLash(
                    direction = direction,
                    megamanX = megamanX,
                    stabY = stabY,
                    megamanY = stabY - 1f
                )
                withClue("stab at $stabY") {
                    frames.last().tip.y shouldBe (ANCHOR_Y plusOrMinus 0.001f)
                    frames.minOf { it.tip.y } shouldBeGreaterThanOrEqual stabY - 0.001f
                }
            }
        }
    }

    it("keeps a downward curl over the ground, inside the bounds, 2 tiles off Mega Man and no tighter than 1.5 tiles: any stab in the air") {
        var down = 0
        var lashes = 0
        for (anchorX in floatArrayOf(5f, 8f, 11f)) for (stabX in floatArrayOf(2.5f, 5f, 8f, 11f, 13.5f))
            for (stabY in floatArrayOf(4f, 5f, 6f, 7.5f)) for (direction in floatArrayOf(-1f, 1f)) {
                var megamanX = 1f
                while (megamanX <= 15f) {
                    val frames = runLash(
                        direction = direction,
                        megamanX = megamanX,
                        anchorX = anchorX,
                        stabX = stabX,
                        stabY = stabY,
                        megamanY = 1.75f
                    )
                    lashes++
                    val curlsDown = frames.last().tip.y < stabY
                    if (curlsDown) down++
                    if (curlsDown) withClue("anchor $anchorX, stab $stabX, $stabY, direction $direction, Mega Man $megamanX") {
                        val swing = frames.filter { it.phase == LashPathPhase.SWING }
                        val curl = swing.dropWhile { it.tip.y > stabY + 0.01f }
                        tightestTurn(curl) shouldBeGreaterThan WilyCapsuleTentacleLashPath.TURN_RADIUS - 0.02f
                        val up = runLash(
                            direction = direction,
                            megamanX = megamanX,
                            anchorX = anchorX,
                            stabX = stabX,
                            stabY = stabY,
                            megamanY = stabY
                        )
                        withClue("the whole swing against the upward one") {
                            tightestTurn(frames) shouldBeGreaterThan
                                minOf(tightestTurn(up), WilyCapsuleTentacleLashPath.TURN_RADIUS) - 0.02f
                        }
                        for (frame in frames) withClue("tip ${frame.tip}") {
                            for (side in floatArrayOf(-0.49f, 0f, 0.49f))
                                frame.tip.y shouldBeGreaterThanOrEqual groundTopAt(frame.tip.x + side) + 0.75f - 0.01f
                            if (frame.phase != LashPathPhase.WINDUP && frame.tip.y < stabY - 0.01f) {
                                frame.tip.x shouldBeGreaterThanOrEqual BOUNDS_MIN - 0.001f
                                frame.tip.x shouldBeLessThanOrEqual BOUNDS_MAX + 0.001f
                                abs(frame.tip.x - megamanX) shouldBeGreaterThanOrEqual
                                    WilyCapsuleTentacleLashPath.RISE_CLEAR_X - 0.01f
                            }
                        }
                    }
                    megamanX += 0.5f
                }
            }
        withClue("downward curls of $lashes lashes") { down shouldBeGreaterThan lashes / 4 }
    }

    for ((slope, room) in listOf(0f to 2.5f, 1f to 1.62f, -1f to 4.62f)) {
        it("gives no lash to a stab with less than $room tiles of line, too short to turn 1.5 tiles into the sweep (line slope $slope)") {
            for (direction in floatArrayOf(-1f, 1f)) for (length in floatArrayOf(0.8f, 1.5f, room - 0.05f, room + 0.05f, 7f)) {
                val line = Vector2(direction * slope, -1f).nor()
                val path = WilyCapsuleTentacleLashPath()
                val lashes = path.beginWindup(
                    fromX = STAB_X * T,
                    fromY = AIR_STAB_Y * T,
                    lineX = line.x,
                    lineY = line.y,
                    lineLength = length * T,
                    sweepDirection = direction,
                    boundsMinX = BOUNDS_MIN * T,
                    boundsMaxX = BOUNDS_MAX * T
                )
                withClue("direction $direction, line of $length tiles") {
                    lashes shouldBe (length > room)
                    path.phase shouldBe if (lashes) LashPathPhase.WINDUP else LashPathPhase.DONE
                }
            }
        }
    }

    it("lashes from a level stab next to the anchor, which needs no turn") {
        WilyCapsuleTentacleLashPath().beginWindup(
            fromX = STAB_X * T,
            fromY = AIR_STAB_Y * T,
            lineX = 1f,
            lineY = 0f,
            lineLength = 1.5f * T,
            sweepDirection = 1f,
            boundsMinX = BOUNDS_MIN * T,
            boundsMaxX = BOUNDS_MAX * T
        ) shouldBe true
    }

    for ((lashSpeed, reaction) in listOf(9f to 0.4f, 11f to 0.3f)) {
        it("gives $reaction s plus 0.2 s from the cue before a downward curl's tip is 1.5 tiles past its stab (lash speed $lashSpeed)") {
            for (anchorX in floatArrayOf(5f, 8f, 11f)) for (stabY in floatArrayOf(4f, 5f, 6f)) {
                val frames = runLash(
                    direction = 1f,
                    megamanX = STAB_X + 0.5f,
                    anchorX = anchorX,
                    lashSpeed = lashSpeed,
                    stabY = stabY,
                    megamanY = 1.75f
                )
                val reach = frames.indexOfFirst { it.tip.x >= STAB_X + 1.5f && abs(it.tip.y - stabY) < 0.5f }
                withClue("anchor $anchorX, stab $stabY") {
                    reach * STEP shouldBeGreaterThanOrEqual reaction + 0.2f
                }
            }
        }
    }
})
