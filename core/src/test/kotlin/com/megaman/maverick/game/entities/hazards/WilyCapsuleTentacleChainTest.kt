package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleChain.BodyMode
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val T = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val POINTS = WilyCapsuleTentacle.SEGMENT_COUNT + 1

/** The point at [index] in tiles. */
private fun WilyCapsuleTentacleChain.tiles(index: Int) = point(
    index = index,
    out = Vector2()
).scl(1f / T)

private fun WilyCapsuleTentacleChain.step(anchor: Vector2, head: Vector2, mode: BodyMode) =
    update(
        delta = STEP,
        anchor = anchor,
        head = head,
        mode = mode
    )

/** How far (tiles) [point] is from the segment [a] to [b]. */
private fun segmentDistance(point: Vector2, a: Vector2, b: Vector2): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lengthSquared = abx * abx + aby * aby
    val t = if (lengthSquared < 1e-9f) 0f
    else (((point.x - a.x) * abx + (point.y - a.y) * aby) / lengthSquared).coerceIn(0f, 1f)
    return point.dst(a.x + abx * t, a.y + aby * t)
}

/** How far (tiles) [point] is from the polyline [line] (tiles). */
private fun polylineDistance(point: Vector2, line: List<Vector2>): Float {
    if (line.size == 1) return point.dst(line[0])
    var best = Float.MAX_VALUE
    for (i in 1 until line.size) best = minOf(best, segmentDistance(
        point = point,
        a = line[i - 1],
        b = line[i]
    ))
    return best
}

/** The stored body (tiles), from the head to the anchor, sampled every 0.05 tiles. */
private fun WilyCapsuleTentacleChain.storedBody(): List<Vector2> {
    val samples = ArrayList<Vector2>()
    var distance = 0f
    while (distance < bodyLength) {
        samples.add(pointAlongBody(
            distance = distance,
            out = Vector2()
        ).scl(1f / T))
        distance += 0.05f * T
    }
    samples.add(pointAlongBody(
        distance = bodyLength,
        out = Vector2()
    ).scl(1f / T))
    return samples
}

/** The farthest (tiles) a free joint is from the stored body. */
private fun WilyCapsuleTentacleChain.farthestOffBody(): Float {
    val body = storedBody()
    var farthest = 0f
    for (i in 1 until POINTS - 1) farthest = maxOf(farthest, polylineDistance(
        point = tiles(i),
        line = body
    ))
    return farthest
}

/** The farthest (tiles) a free joint is from the anchor-to-head line. */
private fun WilyCapsuleTentacleChain.farthestOffLine(): Float {
    var farthest = 0f
    for (i in 1 until POINTS - 1) farthest = maxOf(farthest, segmentDistance(
        point = tiles(i),
        a = tiles(0),
        b = tiles(POINTS - 1)
    ))
    return farthest
}

private fun WilyCapsuleTentacleChain.links() = (1 until POINTS).map { tiles(it).dst(tiles(it - 1)) }

/** Moves [head] (game px) toward [to] (tiles) at [speed] (tiles per second), stepping [chain] each frame. */
private fun WilyCapsuleTentacleChain.drive(
    anchor: Vector2,
    head: Vector2,
    to: Vector2,
    speed: Float,
    mode: BodyMode,
    each: () -> Unit = {}
) {
    val goal = Vector2(to).scl(T)
    while (!head.epsilonEquals(goal, 0.01f)) {
        val step = speed * T * STEP
        if (head.dst(goal) <= step) head.set(goal) else head.add(Vector2(goal).sub(head).nor().scl(step))
        step(
            anchor = anchor,
            head = head,
            mode = mode
        )
        each()
    }
}

/**
 * A head path: 3 tiles down from (0, -1), a quarter turn of 1.5 tiles, then 3 tiles right; the anchor at the origin,
 * so the body stays under its longest. Returns the path's points (tiles), 0.1 tiles apart.
 */
private fun elbowPath(): List<Vector2> {
    val path = ArrayList<Vector2>()
    var y = -1f
    while (y > -4f) {
        path.add(Vector2(0f, y))
        y -= 0.1f
    }
    for (k in 0..24) {
        val angle = MathUtils.PI + MathUtils.HALF_PI * k / 24f
        path.add(Vector2(1.5f + 1.5f * MathUtils.cos(angle), -4f + 1.5f * MathUtils.sin(angle)))
    }
    var x = 1.6f
    while (x <= 4.5f) {
        path.add(Vector2(x, -5.5f))
        x += 0.1f
    }
    return path
}

class WilyCapsuleTentacleChainTest : DescribeSpec({

    it("has the anchor joint, 3 joints and the claw (owner, 2026-12-20), the anchor and the claw at the body's ends") {
        POINTS shouldBe 5
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val head = Vector2(2f * T, -3f * T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        chain.drive(
            anchor = anchor,
            head = head,
            to = Vector2(4f, -5f),
            speed = 8f,
            mode = BodyMode.TRAVEL
        ) {
            chain.point(
                index = 0,
                out = Vector2()
            ) shouldBe anchor
            chain.point(
                index = POINTS - 1,
                out = Vector2()
            ) shouldBe head
        }
    }

    it("pins the snake's numbers: slither 0.35 tiles (0.25 idle), 5 tiles a wave, 1.6 s, a body of at most 10 tiles") {
        WilyCapsuleTentacleChain.WAVE_AMPLITUDE shouldBe 0.35f
        WilyCapsuleTentacleChain.WAVE_AMPLITUDE_IDLE shouldBe 0.25f
        WilyCapsuleTentacleChain.WAVE_LENGTH shouldBe 5f
        WilyCapsuleTentacleChain.WAVE_PERIOD shouldBe 1.6f
        WilyCapsuleTentacleChain.MAX_LENGTH shouldBe 10f
        WilyCapsuleTentacleChain.STRAIGHTEN_TIME shouldBe 0.15f
        WilyCapsuleTentacleChain.MELT_TIME shouldBe 0.45f
    }

    it("lays the body on the head's trail: around an elbow, each joint is within the slither of the head's path") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val path = elbowPath()
        val head = Vector2(path[0]).scl(T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        val trail = arrayListOf(Vector2(0f, 0f), Vector2(path[0]))
        var farthest = 0f
        var farthestOffLine = 0f
        for (point in path.drop(1)) {
            chain.drive(
                anchor = anchor,
                head = head,
                to = point,
                speed = 8f,
                mode = BodyMode.TRAVEL
            ) {
                trail.add(Vector2(head).scl(1f / T))
                for (i in 1 until POINTS - 1) farthest = maxOf(farthest, polylineDistance(
                    point = chain.tiles(i),
                    line = trail
                ))
                farthestOffLine = maxOf(farthestOffLine, chain.farthestOffLine())
            }
        }
        withClue("farthest joint off the head's path (tiles)") {
            farthest shouldBeLessThan WilyCapsuleTentacleChain.WAVE_AMPLITUDE + 0.01f
        }
        withClue("the elbow bends the body off the anchor-to-head line (tiles)") { farthestOffLine shouldBeGreaterThan 1f }
    }

    for (mode in listOf(BodyMode.CARRIED, BodyMode.TRAVEL, BodyMode.HELD, BodyMode.RETURN)) {
        it("keeps every joint within the slither of the stored body, and slithers: $mode") {
            val chain = WilyCapsuleTentacleChain(POINTS)
            val anchor = Vector2(0f, 0f)
            val path = elbowPath()
            val head = Vector2(path[0]).scl(T)
            chain.reset(
                anchor = anchor,
                head = head
            )
            for (point in path.drop(1)) chain.drive(
                anchor = anchor,
                head = head,
                to = point,
                speed = 8f,
                mode = BodyMode.TRAVEL
            )
            val amplitude = if (mode == BodyMode.CARRIED) WilyCapsuleTentacleChain.WAVE_AMPLITUDE_IDLE
            else WilyCapsuleTentacleChain.WAVE_AMPLITUDE
            var farthest = 0f
            var time = 0f
            while (time < 3f) {
                when (mode) {
                    BodyMode.CARRIED -> anchor.add(T * STEP, 0f).also { head.add(T * STEP, 0f) }
                    BodyMode.HELD -> anchor.add(T * STEP, 0f)
                    else -> Unit
                }
                if (mode == BodyMode.RETURN || mode == BodyMode.TRAVEL)
                    head.add(Vector2(anchor).sub(head).nor().scl(2f * T * STEP))
                chain.step(
                    anchor = anchor,
                    head = head,
                    mode = mode
                )
                if (time > WilyCapsuleTentacleChain.WAVE_EASE_TIME) farthest = maxOf(farthest, chain.farthestOffBody())
                time += STEP
            }
            withClue("farthest joint off the stored body (tiles)") { farthest shouldBeLessThan amplitude + 0.005f }
            withClue("the slither moves the joints off the stored body (tiles)") { farthest shouldBeGreaterThan 0.05f }
        }
    }

    it("snaps the body straight for a strike in 0.15 s, the joints evenly spaced on the line, then melts back in 0.45 s") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val path = elbowPath()
        val head = Vector2(path[0]).scl(T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        for (point in path.drop(1)) chain.drive(
            anchor = anchor,
            head = head,
            to = point,
            speed = 8f,
            mode = BodyMode.TRAVEL
        )
        chain.farthestOffLine() shouldBeGreaterThan 1f
        chain.straightGoal = 1f
        repeat(9) {
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.STRIKE
            )
        }
        chain.farthestOffLine() shouldBeLessThan 0.001f
        chain.drive(
            anchor = anchor,
            head = head,
            to = Vector2(8f, -2f),
            speed = 12f,
            mode = BodyMode.STRIKE
        ) {
            chain.farthestOffLine() shouldBeLessThan 0.001f
            val links = chain.links()
            for (link in links) link shouldBe (links.average().toFloat() plusOrMinus 0.001f)
        }
        var meltFarthest = 0f
        var time = 0f
        while (time < 1f) {
            head.add(0f, -2f * T * STEP)
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.TRAVEL
            )
            time += STEP
            if (time < 0.05f) chain.farthestOffLine() shouldBeLessThan 0.05f
            if (time > WilyCapsuleTentacleChain.MELT_TIME) meltFarthest = maxOf(meltFarthest, chain.farthestOffLine())
        }
        withClue("the slither is back after the melt (tiles)") { meltFarthest shouldBeGreaterThan 0.1f }
    }

    it("backs along its own body: a head that moves back on its body trims it and stays on it") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val path = elbowPath()
        val head = Vector2(path[0]).scl(T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        for (point in path.drop(1)) chain.drive(
            anchor = anchor,
            head = head,
            to = point,
            speed = 8f,
            mode = BodyMode.TRAVEL
        )
        val before = chain.storedBody()
        val lengthBefore = chain.bodyLength
        repeat(30) {
            chain.pointAlongBody(
                distance = 0.2f * T,
                out = head
            )
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.TRAVEL
            )
            polylineDistance(
                point = Vector2(head).scl(1f / T),
                line = before
            ) shouldBeLessThan 0.02f
        }
        (lengthBefore - chain.bodyLength) / T shouldBe (6f plusOrMinus 0.3f)
    }

    it("puts no hairpin at a head that backs off its body: a foot lifted straight up after the hull moved aside") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(9.5f * T, 4f * T)
        val head = Vector2(6.5f * T, 4.5f * T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        chain.drive(
            anchor = anchor,
            head = head,
            to = Vector2(6.5f, 2f),
            speed = 16f,
            mode = BodyMode.TRAVEL
        )
        repeat(90) {
            anchor.x -= 1.5f * T / 90f
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.HELD
            )
        }
        chain.drive(
            anchor = anchor,
            head = head,
            to = Vector2(6.5f, 4.5f),
            speed = 16f,
            mode = BodyMode.TRAVEL
        ) {
            val links = chain.links()
            withClue("links $links, head ${chain.tiles(POINTS - 1)}") {
                links.max() / links.min() shouldBeLessThan 1.5f
                for (i in 1 until POINTS - 1) chain.tiles(i).y shouldBeGreaterThan head.y / T - 2.6f
            }
        }
    }

    it("bends a hanging body between its ends: an anchor and a head that move together carry the body along") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val head = Vector2(1f * T, -2f * T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        repeat(120) {
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.CARRIED
            )
        }
        repeat(30) {
            val before = (0 until POINTS).map { chain.tiles(it) }
            anchor.add(0.1f * T, 0.05f * T)
            head.add(0.1f * T, 0.05f * T)
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.CARRIED
            )
            for (i in 0 until POINTS) withClue("point $i") {
                abs(chain.tiles(i).x - before[i].x - 0.1f) shouldBeLessThan 0.03f
                abs(chain.tiles(i).y - before[i].y - 0.05f) shouldBeLessThan 0.03f
            }
        }
    }

    it("feeds out at most about 10 tiles, and takes the body back in when the head comes back near the anchor") {
        val chain = WilyCapsuleTentacleChain(POINTS)
        val anchor = Vector2(0f, 0f)
        val head = Vector2(0f, -1f * T)
        chain.reset(
            anchor = anchor,
            head = head
        )
        for (point in listOf(Vector2(0f, -6f), Vector2(6f, -6f), Vector2(6f, 0f), Vector2(9f, 3f))) {
            chain.drive(
                anchor = anchor,
                head = head,
                to = point,
                speed = 10f,
                mode = BodyMode.TRAVEL
            ) {
                chain.bodyLength / T shouldBeLessThan WilyCapsuleTentacleChain.MAX_LENGTH + 0.2f
            }
        }
        chain.drive(
            anchor = anchor,
            head = head,
            to = Vector2(1.5f, 1f),
            speed = 10f,
            mode = BodyMode.TRAVEL
        )
        repeat(60) {
            chain.step(
                anchor = anchor,
                head = head,
                mode = BodyMode.TRAVEL
            )
        }
        val chord = head.len() / T
        chain.bodyLength / T shouldBeLessThan
            WilyCapsuleTentacleChain.REEL_RATIO * chord + WilyCapsuleTentacleChain.REEL_SLACK + 0.01f
    }
})
