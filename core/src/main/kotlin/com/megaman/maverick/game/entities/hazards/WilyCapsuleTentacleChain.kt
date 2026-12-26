package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * The body of one Wily capsule claw as a snake (owner, 2026-12-20: `temp/.../snake-reference/model.md`), in game px.
 * The head (the claw) leads; the body is the trail that the head drew, stored as [DENSE] points from the head to the
 * anchor, with no wave in it. The owner sets the anchor and the head each frame; [point] gives the drawn points from
 * the anchor (index 0) to the head (the last index), evenly spaced along the drawn body.
 *
 * Each frame:
 * - in [BodyMode.CARRIED], [BodyMode.HELD], [BodyMode.STRIKE] and [BodyMode.RECOIL] the head lays no trail (a strike
 *   and its recoil turn back on themselves, and a trail would fold and kink there): the body bends between
 *   its ends: each point moves by the head's move and the anchor's move, weighted by its place along the body; else
 *   the anchor's move carries the body, weighted from 0 at the head to 1 at the anchor (the head is set in the room);
 * - the head grows the trail at its front; a head that moves backward (against the body's direction half a tile to a
 *   tile behind it) cuts the body at its point nearest the head, past the length of the move, instead, so the arm
 *   backs along its body with no fold; one that backs more than [BACK_RADIUS] off its body (a lifted foot that rises
 *   the way it came down, after the hull moved the body aside) also pulls the body straight fast
 *   ([BACK_OFF_RELAX_TIME]), so it puts no hairpin at the head;
 * - the anchor feeds out length up to [MAX_LENGTH]; past that, the oldest part goes and the cut end is pulled onto the
 *   anchor, weighted from 0 at the head to 1 at the anchor, so the body tightens toward the capsule;
 * - the anchor takes length back in, at up to [REEL_SPEED], while the body is longer than [REEL_RATIO] times the
 *   anchor-to-head distance plus [REEL_SLACK]: a head that comes back near the anchor (a walking foot) draws its body
 *   into the capsule, so the body never folds up between them;
 * - a body whose head hangs or holds still relaxes toward the straight anchor-to-head line ([RELAX_TIME]), and so
 *   does a body whose head is near the anchor ([NEAR_LENGTH]);
 * - [BodyMode.STRIKE] (a stab) blends the body toward the straight line by [straightGoal], in
 *   [STRAIGHTEN_TIME] at the fastest; a body that got fully straight resets the trail. After it the slither
 *   melts back in over [MELT_TIME];
 * - in [BodyMode.RECOIL] the middle of the body also lags the head's sideways move on a loose spring ([SWAY_RATE],
 *   [SWAY_DAMPING]), so it swings past when the head slows.
 *
 * The slither is a wave that travels from the head to the anchor, added only to the drawn body: zero at the head
 * (the claw stays on its path) and at the anchor, and never more than the amplitude off the stored body, because
 * each sample moves at most the amplitude along its normal. The sway of a recoil adds to it, up to [SWAY_MAX].
 */
class WilyCapsuleTentacleChain(val pointCount: Int) {

    companion object {
        /** Samples of the stored body, from the head (0) to the anchor (the last). */
        const val DENSE = 64

        /** The longest body (tiles): the anchor feeds out no more (the tail pin can add a little). */
        const val MAX_LENGTH = 10f

        /**
         * The body reels in past this length: [REEL_RATIO] times the anchor-to-head distance plus [REEL_SLACK] (tiles).
         */
        const val REEL_RATIO = 1.5f
        const val REEL_SLACK = 0.5f

        /** Tiles per second that the anchor takes the body back in. */
        const val REEL_SPEED = 12f

        /**
         * A head nearer the anchor than this (tiles) pulls the body toward the straight line each frame, fully at the
         * anchor: a walking foot that passes by the anchor never ties the short body in a knot.
         */
        const val NEAR_LENGTH = 1.5f

        /**
         * A held move backs along the body to a target within this distance (tiles) of it; a head that backs more
         * than this off its body pulls the body straight ([BACK_OFF_RELAX_TIME]).
         */
        const val BACK_RADIUS = 0.35f

        /** The slither's amplitude (tiles) while the arm travels or holds, and while it hangs idle. */
        const val WAVE_AMPLITUDE = 0.35f
        const val WAVE_AMPLITUDE_IDLE = 0.25f

        /** The same for a recoil: the wave of a snake that draws back. */
        const val WAVE_AMPLITUDE_RECOIL = 0.5f

        /** Tiles of body per wave, and seconds for a wave to pass a point: it runs about 3 tiles per second. */
        const val WAVE_LENGTH = 5f
        const val WAVE_PERIOD = 1.6f

        /** Seconds to ease the amplitude between idle and travel. */
        const val WAVE_EASE_TIME = 0.3f

        /** The time constant (seconds) of the relax toward the straight line, for a body that hangs or holds. */
        const val RELAX_TIME = 0.8f

        /** The same for a returning body: it straightens fast, so the head can turn home with no fold. */
        const val RETURN_RELAX_TIME = 0.15f

        /** The same for a body whose head backs off it ([BACK_RADIUS]). */
        const val BACK_OFF_RELAX_TIME = 0.05f

        /** The same for a recoiling body: it keeps the bends of its strike for a moment. */
        const val RECOIL_RELAX_TIME = 0.35f

        /** A recoil's sway: seconds of the head's sideways move that the middle lags, at most [SWAY_MAX] tiles. */
        const val SWAY_LAG = 0.12f
        const val SWAY_MAX = 1.1f

        /** The sway's spring: radians per second, and the damping ratio (under 1: it swings past). */
        const val SWAY_RATE = 9f
        const val SWAY_DAMPING = 0.35f

        /** Seconds for the body to snap straight in a strike, and to melt back into the slither after it. */
        const val STRAIGHTEN_TIME = 0.15f
        const val MELT_TIME = 0.45f

        /** The normal of a sample comes from the samples this many steps before and after it. */
        private const val NORMAL_REACH = 3
    }

    /** How the body moves this frame; the owner picks it from the claw's move. */
    enum class BodyMode {
        /** The head hangs from the anchor (idle): the body bends between its moving ends; idle slither; relax. */
        CARRIED,

        /** The head travels in the room: the body follows its trail with the slither. */
        TRAVEL,

        /** The head holds still in the room (a plant, a hold): the body bends between its ends and relaxes. */
        HELD,

        /** The head returns: as [TRAVEL], and the body straightens fast ([RETURN_RELAX_TIME]). */
        RETURN,

        /** The head draws back from a strike: the body bends, waves wide and sways behind the head. */
        RECOIL,

        /** A strike that stretches out: the body bends between its ends and straightens by [straightGoal]. */
        STRIKE
    }

    private val points = Array<Vector2>(pointCount)
    private val body = Array<Vector2>(DENSE)
    private val work = Array<Vector2>(DENSE + 2)
    private val drawn = Array<Vector2>(DENSE)
    private val lengths = FloatArray(DENSE + 2)
    private var workSize = 0
    private val lastAnchor = Vector2()
    private val lastHead = Vector2()
    private val scratch = Vector2()
    private var time = 0f
    private var waveScale = WAVE_AMPLITUDE_IDLE / WAVE_AMPLITUDE
    private var straightness = 0f
    private var backsOff = false
    private var sway = 0f
    private var swayVelocity = 0f

    /** How straight a [BodyMode.STRIKE] wants the body, from 0 (its trail with the slither) to 1 (a line). */
    var straightGoal = 0f

    /** The length of the stored body (game px), along it. */
    var bodyLength = 0f
        private set

    init {
        for (i in 0 until pointCount) points.add(Vector2())
        for (i in 0 until DENSE) {
            body.add(Vector2())
            drawn.add(Vector2())
        }
        for (i in 0 until DENSE + 2) work.add(Vector2())
    }

    fun point(index: Int, out: Vector2): Vector2 = out.set(points[index])

    /** Puts the body straight from [anchor] to [head], with the idle slither and no strike. */
    fun reset(anchor: Vector2, head: Vector2) {
        time = 0f
        waveScale = WAVE_AMPLITUDE_IDLE / WAVE_AMPLITUDE
        straightness = 0f
        straightGoal = 0f
        sway = 0f
        swayVelocity = 0f
        lastAnchor.set(anchor)
        lastHead.set(head)
        for (i in 0 until DENSE) body[i].set(head).lerp(anchor, i.toFloat() / (DENSE - 1))
        bodyLength = head.dst(anchor)
        render(
            anchor = anchor,
            head = head
        )
    }

    /** The point [distance] (game px) along the stored body from the head, toward the anchor. */
    fun pointAlongBody(distance: Float, out: Vector2): Vector2 = pointAt(
        pts = body,
        size = DENSE,
        distance = distance,
        out = out
    )

    /** The unit direction the head moves in when it moves forward: from the body half a tile behind it to the head. */
    fun headHeading(out: Vector2): Vector2 {
        pointAlongBody(
            distance = 0.5f * ConstVals.PPM,
            out = out
        )
        out.set(body[0].x - out.x, body[0].y - out.y)
        val length = out.len()
        return if (length < 0.001f) out.set(0f, -1f) else out.scl(1f / length)
    }

    /**
     * The distance (game px) along the stored body from the head to its point nearest [target], when that point is
     * within [BACK_RADIUS] of [target] and short of the anchor by [anchorGap] (game px); else -1.
     */
    fun backingDistanceTo(target: Vector2, anchorGap: Float): Float {
        var best = BACK_RADIUS * ConstVals.PPM
        var bestDistance = -1f
        var along = 0f
        for (i in 0 until DENSE - 1) {
            val a = body[i]
            val b = body[i + 1]
            val segment = a.dst(b)
            if (along + segment > bodyLength - anchorGap) break
            val t = projection(
                point = target,
                a = a,
                b = b
            )
            scratch.set(a).lerp(b, t)
            val d = scratch.dst(target)
            if (d < best) {
                best = d
                bestDistance = along + segment * t
            }
            along += segment
        }
        return bestDistance
    }

    fun update(delta: Float, anchor: Vector2, head: Vector2, mode: BodyMode) {
        time = (time + delta) % WAVE_PERIOD
        updateSway(
            delta = delta,
            anchor = anchor,
            head = head,
            headDrivesSway = mode == BodyMode.RECOIL
        )
        carry(
            anchor = anchor,
            head = head,
            bodyBends = mode != BodyMode.TRAVEL && mode != BodyMode.RETURN
        )
        growTrail(
            anchor = anchor,
            head = head
        )
        fitLength(
            delta = delta,
            anchor = anchor,
            head = head
        )
        val relaxTime = when {
            mode == BodyMode.RECOIL -> RECOIL_RELAX_TIME
            backsOff -> BACK_OFF_RELAX_TIME
            mode == BodyMode.RETURN -> RETURN_RELAX_TIME
            mode == BodyMode.CARRIED || mode == BodyMode.HELD -> RELAX_TIME
            else -> 0f
        }
        if (relaxTime > 0f) relax(
            anchor = anchor,
            head = head,
            ratio = 1f - exp(-delta / relaxTime)
        )
        val near = 1f - head.dst(anchor) / (NEAR_LENGTH * ConstVals.PPM)
        if (near > 0f) relax(
            anchor = anchor,
            head = head,
            ratio = near
        )
        val wantStraight = if (mode == BodyMode.STRIKE) straightGoal else 0f
        straightness += (wantStraight - straightness).coerceIn(-delta / MELT_TIME, delta / STRAIGHTEN_TIME)
        if (straightness >= 0.999f) relax(
            anchor = anchor,
            head = head,
            ratio = 1f
        )
        val wantScale = when (mode) {
            BodyMode.CARRIED -> WAVE_AMPLITUDE_IDLE / WAVE_AMPLITUDE
            BodyMode.RECOIL -> WAVE_AMPLITUDE_RECOIL / WAVE_AMPLITUDE
            else -> 1f
        }
        val step = delta / WAVE_EASE_TIME
        waveScale += (wantScale - waveScale).coerceIn(-step, step)
        bodyLength = polylineLength(
            pts = body,
            size = DENSE
        )
        render(
            anchor = anchor,
            head = head
        )
    }

    private fun updateSway(delta: Float, anchor: Vector2, head: Vector2, headDrivesSway: Boolean) {
        if (delta <= 0f) return
        val length = head.dst(anchor)
        var goal = 0f
        if (headDrivesSway && length > 0.001f) {
            val sideSpeed = ((head.y - lastHead.y) * (head.x - anchor.x) - (head.x - lastHead.x) * (head.y - anchor.y)) /
                (length * delta)
            goal = (-sideSpeed * SWAY_LAG).coerceIn(-SWAY_MAX * ConstVals.PPM, SWAY_MAX * ConstVals.PPM)
        }
        swayVelocity += (SWAY_RATE * SWAY_RATE * (goal - sway) - 2f * SWAY_DAMPING * SWAY_RATE * swayVelocity) * delta
        sway += swayVelocity * delta
    }

    private fun carry(anchor: Vector2, head: Vector2, bodyBends: Boolean) {
        val anchorX = anchor.x - lastAnchor.x
        val anchorY = anchor.y - lastAnchor.y
        val headX = if (bodyBends) head.x - lastHead.x else 0f
        val headY = if (bodyBends) head.y - lastHead.y else 0f
        lastAnchor.set(anchor)
        lastHead.set(head)
        if (anchorX == 0f && anchorY == 0f && headX == 0f && headY == 0f) return
        for (i in 0 until DENSE) {
            val along = i.toFloat() / (DENSE - 1)
            val weight = if (bodyBends) along else Interpolation.smooth.apply(along)
            body[i].add(headX + (anchorX - headX) * weight, headY + (anchorY - headY) * weight)
        }
    }

    /** The head grows the trail at its front, or trims the part it backs over. */
    private fun growTrail(anchor: Vector2, head: Vector2) {
        pointAlongBody(
            distance = 0.5f * ConstVals.PPM,
            out = scratch
        )
        val nearX = scratch.x
        val nearY = scratch.y
        pointAlongBody(
            distance = ConstVals.PPM.toFloat(),
            out = scratch
        )
        var cutIndex = -1
        var cutT = 0f
        var best = Float.MAX_VALUE
        if ((head.x - body[0].x) * (nearX - scratch.x) + (head.y - body[0].y) * (nearY - scratch.y) < 0f) {
            val skip = head.dst(body[0])
            var along = 0f
            for (i in 0 until DENSE - 1) {
                along += body[i].dst(body[i + 1])
                if (along <= skip) continue
                val t = projection(
                    point = head,
                    a = body[i],
                    b = body[i + 1]
                )
                val d = scratch.set(body[i]).lerp(body[i + 1], t).dst(head)
                if (d < best) {
                    best = d
                    cutIndex = i
                    cutT = t
                }
            }
        }
        backsOff = cutIndex >= 0 && best > BACK_RADIUS * ConstVals.PPM
        workSize = 0
        work[workSize++].set(head)
        val start: Int
        if (cutIndex >= 0) {
            scratch.set(body[cutIndex]).lerp(body[cutIndex + 1], cutT)
            if (!scratch.epsilonEquals(head, 0.01f)) work[workSize++].set(scratch)
            start = cutIndex + 1
        } else start = if (body[0].epsilonEquals(head, 0.01f)) 1 else 0
        for (i in start until DENSE) work[workSize++].set(body[i])
        work[workSize - 1].set(anchor)
    }

    /** Resamples the trail onto the body, up to [MAX_LENGTH] and reeled in, and pulls a cut end onto the anchor. */
    private fun fitLength(delta: Float, anchor: Vector2, head: Vector2) {
        val total = polylineLength(
            pts = work,
            size = workSize
        )
        val chord = head.dst(anchor)
        val reelFrom = REEL_RATIO * chord + REEL_SLACK * ConstVals.PPM
        var target = minOf(total, MAX_LENGTH * ConstVals.PPM)
        if (target > reelFrom) target = maxOf(reelFrom, target - REEL_SPEED * ConstVals.PPM * delta)
        target = maxOf(target, chord)
        resample(
            from = work,
            fromSize = workSize,
            upTo = target,
            to = body
        )
        pinTail(anchor)
        if (polylineLength(
            pts = body,
            size = DENSE
        ) > target + 0.01f * ConstVals.PPM) {
            copyBodyToWork()
            resample(
                from = work,
                fromSize = DENSE,
                upTo = target,
                to = body
            )
            pinTail(anchor)
        }
        copyBodyToWork()
        resample(
            from = work,
            fromSize = DENSE,
            upTo = Float.MAX_VALUE,
            to = body
        )
    }

    /** Pulls the body's end onto [anchor], weighted from 0 at the head to 1 at the anchor; the pull adds some length. */
    private fun pinTail(anchor: Vector2) {
        val errX = anchor.x - body[DENSE - 1].x
        val errY = anchor.y - body[DENSE - 1].y
        for (i in 0 until DENSE) {
            val weight = Interpolation.smooth.apply(i.toFloat() / (DENSE - 1))
            body[i].add(errX * weight, errY * weight)
        }
    }

    /** Eases the body toward the straight line from the head to the anchor by [ratio] (1: onto it). */
    private fun relax(anchor: Vector2, head: Vector2, ratio: Float) {
        for (i in 0 until DENSE) {
            val along = i.toFloat() / (DENSE - 1)
            val lineX = head.x + (anchor.x - head.x) * along
            val lineY = head.y + (anchor.y - head.y) * along
            body[i].x += (lineX - body[i].x) * ratio
            body[i].y += (lineY - body[i].y) * ratio
        }
        copyBodyToWork()
        resample(
            from = work,
            fromSize = DENSE,
            upTo = Float.MAX_VALUE,
            to = body
        )
    }

    /** The drawn body (the stored one, the slither, the strike's blend) and the evenly spaced points on it. */
    private fun render(anchor: Vector2, head: Vector2) {
        val length = polylineLength(
            pts = body,
            size = DENSE
        )
        val straight = Interpolation.smooth.apply(straightness)
        val amplitude = WAVE_AMPLITUDE * ConstVals.PPM * waveScale * (1f - straight)
        val wavePhase = MathUtils.PI2 * time / WAVE_PERIOD
        val chord = maxOf(head.dst(anchor), 0.001f)
        val swayX = -(head.y - anchor.y) / chord * sway
        val swayY = (head.x - anchor.x) / chord * sway
        for (i in 0 until DENSE) {
            val along = i.toFloat() / (DENSE - 1)
            val before = body[maxOf(0, i - NORMAL_REACH)]
            val after = body[minOf(DENSE - 1, i + NORMAL_REACH)]
            var tx = before.x - after.x
            var ty = before.y - after.y
            val tl = sqrt(tx * tx + ty * ty)
            if (tl > 0.0001f) {
                tx /= tl
                ty /= tl
            } else {
                tx = 0f
                ty = 1f
            }
            val arc = length * along / ConstVals.PPM
            val side = amplitude * MathUtils.sin(MathUtils.PI * along) *
                MathUtils.sin(MathUtils.PI2 * arc / WAVE_LENGTH - wavePhase)
            val lineX = head.x + (anchor.x - head.x) * along
            val lineY = head.y + (anchor.y - head.y) * along
            val swayShare = MathUtils.sin(MathUtils.PI * along)
            val x = body[i].x - ty * side + swayX * swayShare
            val y = body[i].y + tx * side + swayY * swayShare
            drawn[i].set(x + (lineX - x) * straight, y + (lineY - y) * straight)
        }
        drawn[0].set(head)
        drawn[DENSE - 1].set(anchor)
        val drawnLength = polylineLength(
            pts = drawn,
            size = DENSE
        )
        val last = pointCount - 1
        for (k in 0 until pointCount) {
            pointAt(
                pts = drawn,
                size = DENSE,
                distance = drawnLength * k / last,
                out = points[last - k]
            )
        }
        points[0].set(anchor)
        points[last].set(head)
    }

    private fun copyBodyToWork() {
        for (i in 0 until DENSE) work[i].set(body[i])
        workSize = DENSE
    }

    /** Fills [to] with [DENSE] points evenly spaced along [from] up to [upTo] (game px) from its first point. */
    private fun resample(from: Array<Vector2>, fromSize: Int, upTo: Float, to: Array<Vector2>) {
        lengths[0] = 0f
        for (i in 1 until fromSize) lengths[i] = lengths[i - 1] + from[i].dst(from[i - 1])
        val total = minOf(upTo, lengths[fromSize - 1])
        var segment = 1
        for (k in 0 until DENSE) {
            val distance = total * k / (DENSE - 1)
            while (segment < fromSize - 1 && lengths[segment] < distance) segment++
            val span = lengths[segment] - lengths[segment - 1]
            val t = if (span <= 0.0001f) 0f else ((distance - lengths[segment - 1]) / span).coerceIn(0f, 1f)
            scratch.set(from[segment - 1]).lerp(from[segment], t)
            to[k].set(scratch)
        }
    }

    private fun pointAt(pts: Array<Vector2>, size: Int, distance: Float, out: Vector2): Vector2 {
        var remaining = maxOf(0f, distance)
        for (i in 0 until size - 1) {
            val segment = pts[i].dst(pts[i + 1])
            if (remaining <= segment) {
                val t = if (segment <= 0.0001f) 0f else remaining / segment
                return out.set(pts[i]).lerp(pts[i + 1], t)
            }
            remaining -= segment
        }
        return out.set(pts[size - 1])
    }

    private fun polylineLength(pts: Array<Vector2>, size: Int): Float {
        var total = 0f
        for (i in 1 until size) total += pts[i].dst(pts[i - 1])
        return total
    }

    private fun projection(point: Vector2, a: Vector2, b: Vector2): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lengthSquared = abx * abx + aby * aby
        if (lengthSquared < 0.0001f) return 0f
        return (((point.x - a.x) * abx + (point.y - a.y) * aby) / lengthSquared).coerceIn(0f, 1f)
    }
}
