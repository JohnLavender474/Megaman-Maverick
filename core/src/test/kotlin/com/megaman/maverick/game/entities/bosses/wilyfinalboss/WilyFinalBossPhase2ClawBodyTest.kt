package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleReachPath
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sin

/** The platform keep-out spaces (tiles) of phase 2: `WilyCapsuleStations.platformSpace` with the claw margin. */
private val KEEP_OUT = listOf(floatArrayOf(1f, 6.5f, 5f, 9f), floatArrayOf(11f, 6.5f, 15f, 9f))

/**
 * The tightest turn that the turn test accepts (tiles): [WilyCapsuleTentacleReachPath.TURN_RADIUS] less what circles
 * through frame-sampled points lose on a path of exactly that radius.
 */
private const val TURN_BOUND = WilyCapsuleTentacleReachPath.TURN_RADIUS - 0.15f

/**
 * The fastest idle head from its anchor (tiles per second) that the lunge test accepts: the idle follow's speed cap
 * (10) and a little; a push out of a keep-out space at its edge does not count.
 */
private const val IDLE_MAX_SPEED = 10.5f

/** The fastest idle head in the room (tiles per second): [IDLE_MAX_SPEED] and the hull that carries it in a hop. */
private const val IDLE_MAX_SPEED_CARRIED = 24f

/** The longest time (seconds) that an idle head on its way to a side stays at the bottom of a rider's space. */
private const val MAX_TIME_UNDER_RIDER = 0.6f

/** The move of [claw] in phase 2 [state]. */
private fun moveOf(state: String, claw: WilyCapsuleTentacle) = when {
    claw.stuckInFloor -> "stick"
    claw.lashing -> "lash"
    claw.getTentacleState() == TentacleState.RETURNING -> "return"
    claw.holding -> if (state == "WALK") "walk" else "dive"
    (state == "LUNGE" || state == "PIN") && !claw.isIdle() -> "stab"
    state == "PREPARE" -> "tell"
    else -> "idle"
}

private fun WilyFinalBossRig.standMegamanOnFloor(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = true
    )
}

/** The joints of [claw], in chain order from the anchor. */
private fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filter { it is WilyCapsuleTentacleJoint && it.owner === claw }.map { it as WilyCapsuleTentacleJoint }

/** The drawn points of [claw] (tiles): its joints from the anchor, then its scissor. */
private fun WilyFinalBossRig.pointsOf(claw: WilyCapsuleTentacle): List<Vector2> =
    jointsOf(claw).map { it.body.getCenter(Vector2()).scl(1f / T) } +
        scissors().first { it.owner === claw }.body.getCenter(Vector2()).scl(1f / T)

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

/** How far (tiles) [point] is from the segment [a] to [b]. */
private fun segmentDistance(point: Vector2, a: Vector2, b: Vector2): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lengthSquared = abx * abx + aby * aby
    val t = if (lengthSquared < 1e-9f) 0f
    else (((point.x - a.x) * abx + (point.y - a.y) * aby) / lengthSquared).coerceIn(0f, 1f)
    return point.dst(a.x + abx * t, a.y + aby * t)
}

private fun circumradius(a: Vector2, b: Vector2, c: Vector2): Float {
    val cross = abs((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x))
    return if (cross < 1e-7f) Float.MAX_VALUE else a.dst(b) * b.dst(c) * c.dst(a) / (2f * cross)
}

private fun nearKeepOut(point: Vector2, margin: Float) = KEEP_OUT.any {
    point.x > it[0] - margin && point.x < it[2] + margin && point.y > it[1] - margin && point.y < it[3] + margin
}

/**
 * The tightest turns (tiles) of one claw's head path, per move: circles through points 0.25 tiles apart while the head
 * moves at least 2 tiles per second, split where the move changes, the head stops or turns back (a reversal). Tells
 * count in the anchor's frame, so the hull's own moves do not count.
 */
private class TurnRecorder {
    private val run = ArrayList<Vector2>()
    private var runMove = ""
    private val last = Vector2()
    private var hasLast = false
    val tightest = HashMap<String, Float>()

    fun add(move: String, point: Vector2) {
        val speed = if (hasLast) point.dst(last) / STEP else 0f
        last.set(point)
        hasLast = true
        if (move != runMove || speed < 2f) {
            run.clear()
            runMove = move
        }
        if (speed < 2f) return
        if (run.isEmpty() || run.last().dst(point) >= 0.25f) run.add(Vector2(point))
        if (run.size < 3) return
        val a = run[run.size - 3]
        val b = run[run.size - 2]
        val c = run[run.size - 1]
        if (Vector2(b).sub(a).dot(Vector2(c).sub(b)) < 0f) {
            run.clear()
            run.add(Vector2(point))
            return
        }
        tightest[move] = minOf(tightest[move] ?: Float.MAX_VALUE, circumradius(
            a = a,
            b = b,
            c = c
        ))
    }

    fun breakRun() {
        run.clear()
        hasLast = false
    }
}

class WilyFinalBossPhase2ClawBodyTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    it("draws each arm as the anchor joint, 3 joints and the claw (owner, 2026-12-20), each joint at its body") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var frames = 0
        rig.ticksUntil(30f) {
            frames++
            for (claw in rig.claws()) {
                claw.getComponent(SpritesComponent::class).shouldBeNull()
                rig.jointsOf(claw).size shouldBe WilyCapsuleTentacle.SEGMENT_COUNT
                rig.scissors().count { it.owner === claw } shouldBe 1
                for (joint in rig.jointsOf(claw)) {
                    val component = joint.getComponent(SpritesComponent::class)!!
                    component.preProcess(0f)
                    val sprite = component.sprites[WilyCapsuleTentacleJoint.TAG]
                    val center = joint.body.getCenter(Vector2())
                    abs(sprite.x + sprite.width / 2f - center.x) shouldBeLessThan 0.001f
                    abs(sprite.y + sprite.height / 2f - center.y) shouldBeLessThan 0.001f
                }
            }
            false
        }
        frames shouldBeGreaterThan 1000
    }

    for ((megamanX, hardMode) in listOf(3f to false, 13f to true)) {
        it("spaces the joints evenly in every move, has the body straight as a stab bites, backs out of a held move along its body (Mega Man at $megamanX, hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            repeat(10) { rig.hitWithBullet() }
            rig.standMegamanOnFloor(x = megamanX)
            val linkRatio = HashMap<String, Float>()
            val lastMoves = HashMap<WilyCapsuleTentacle, String>()
            val returnsFrom = HashMap<WilyCapsuleTentacle, String>()
            var bites = 0
            var biteOffLine = 0f
            var returnOffBody = 0f
            var returnFrames = 0
            val lastPoints = HashMap<WilyCapsuleTentacle, List<Vector2>>()
            rig.ticksUntil(120f) {
                for (claw in rig.claws()) {
                    val move = moveOf(
                        state = rig.phase2State,
                        claw = claw
                    )
                    val points = rig.pointsOf(claw)
                    val links = (1 until points.size).map { points[it].dst(points[it - 1]) }
                    if (points.first().dst(points.last()) >= 1.5f && move != "walk")
                        linkRatio[move] = maxOf(linkRatio[move] ?: 0f, links.max() / links.min())
                    if (move == "stick" && lastMoves[claw] == "stab") {
                        bites++
                        val body = lastPoints[claw]!!
                        for (i in 1 until body.size - 1)
                            biteOffLine = maxOf(biteOffLine, segmentDistance(
                                point = body[i],
                                a = body.first(),
                                b = body.last()
                            ))
                    }
                    if (move != "return") returnsFrom[claw] = if (rig.phase2State == "SLINGSHOT") "slingshot" else move
                    lastMoves[claw] = move
                    val previous = lastPoints[claw]
                    if (move == "return" && previous != null && returnsFrom[claw] in listOf("walk", "dive")) {
                        returnFrames++
                        val tip = points.last()
                        returnOffBody = maxOf(
                            returnOffBody,
                            (1 until previous.size).minOf {
                                segmentDistance(
                                    point = tip,
                                    a = previous[it - 1],
                                    b = previous[it]
                                )
                            }
                        )
                    }
                    lastPoints[claw] = points
                }
                false
            }
            withClue("moves seen: ${linkRatio.keys}") {
                linkRatio.keys.containsAll(listOf("idle", "stab", "lash", "dive", "return", "stick")) shouldBe true
            }
            for ((move, ratio) in linkRatio) withClue("$move: longest link over the shortest") {
                ratio shouldBeLessThan if (move == "stab" || move == "dive") 1.7f else 1.25f
            }
            bites shouldBeGreaterThan 0
            withClue("farthest joint off the straight body as a stab bites (tiles)") { biteOffLine shouldBeLessThan 0.01f }
            returnFrames shouldBeGreaterThan 20
            withClue("farthest return tip off the last frame's body (tiles)") { returnOffBody shouldBeLessThan 0.12f }
        }
    }

    for ((megamanX, hardMode) in listOf(3f to false, 13f to true, 8f to false)) {
        it("turns the claw's head no tighter than 1.5 tiles on its held moves and tells: dive reach, tells away from the platforms (Mega Man at $megamanX, hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            repeat(10) { rig.hitWithBullet() }
            rig.standMegamanOnFloor(x = megamanX)
            val recorders = HashMap<WilyCapsuleTentacle, TurnRecorder>()
            rig.ticksUntil(120f) {
                for (claw in rig.claws()) {
                    val recorder = recorders.getOrPut(claw) { TurnRecorder() }
                    val move = moveOf(
                        state = rig.phase2State,
                        claw = claw
                    )
                    val tip = tipOf(claw)
                    when {
                        move == "idle" || move == "stab" || move == "stick" || move == "lash" ||
                            move == "return" || move == "walk" -> recorder.breakRun()
                        move == "tell" -> if (nearKeepOut(
                            point = tip,
                            margin = 1f
                        )) recorder.breakRun()
                        else recorder.add(
                            move = move,
                            point = tip.sub(claw.getAnchor(Vector2())!!.scl(1f / T))
                        )

                        else -> recorder.add(
                            move = move,
                            point = tip
                        )
                    }
                }
                false
            }
            val tightest = HashMap<String, Float>()
            for (recorder in recorders.values) for ((move, turn) in recorder.tightest)
                tightest[move] = minOf(tightest[move] ?: Float.MAX_VALUE, turn)
            withClue("moves seen: ${tightest.keys}") { tightest.keys.containsAll(listOf("dive", "tell")) shouldBe true }
            for ((move, turn) in tightest) withClue("$move: tightest turn (tiles)") { turn shouldBeGreaterThan TURN_BOUND }
        }
    }

    it("keeps the idle head out of the platforms' keep-out spaces at all times, and never lunges") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 5f)
        var idleFrames = 0
        var fastest = 0f
        val last = HashMap<WilyCapsuleTentacle, Vector2>()
        rig.ticksUntil(90f) {
            for (claw in rig.claws()) {
                val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
                val tip = tipOf(claw)
                val offset = Vector2(tip).sub(anchor)
                val idle = moveOf(
                    state = rig.phase2State,
                    claw = claw
                ) == "idle" && rig.phase2State !in listOf("CHARGE", "SLINGSHOT")
                if (idle) {
                    idleFrames++
                    withClue("${rig.phase2State}: idle tip $tip in a keep-out space") {
                        nearKeepOut(
                            point = tip,
                            margin = -0.01f
                        ) shouldBe false
                    }
                    val previous = last[claw]
                    if (previous != null) fastest = maxOf(fastest, offset.dst(previous) / STEP)
                    if (nearKeepOut(
                        point = tip,
                        margin = 0.05f
                    )) last.remove(claw) else last[claw] = offset
                } else last.remove(claw)
            }
            false
        }
        idleFrames shouldBeGreaterThan 3000
        withClue("fastest idle head from its anchor, off the keep-out edges (tiles per second)") {
            fastest shouldBeLessThan IDLE_MAX_SPEED
        }
    }

    describe("an idle claw next to a Mega Man on a platform") {
        for ((seed, side) in listOf(18L to 0, 1L to 0, 8L to 1, 4L to 1))
            it("slides around his space and never jumps across it (seed $seed, ${if (side == 0) "left" else "right"} platform)") {
                rig = WilyFinalBossRig(
                    hardMode = true,
                    seed = seed
                )
                rig.toPhase2()
                rig.landPlayers()
                rig.players[0].body.setCenter(
                    x = (if (side == 0) 3f else 13f) * T,
                    y = 7.75f * T
                )
                var idleFrames = 0
                val last = HashMap<WilyCapsuleTentacle, Vector2>()
                rig.ticksUntil(70f) {
                    for (claw in rig.claws()) {
                        if (!claw.isIdle() || rig.phase2State == "SLINGSHOT" || rig.phase2State == "CHARGE") {
                            last.remove(claw)
                            continue
                        }
                        idleFrames++
                        val tip = tipOf(claw)
                        withClue("${rig.phase2State} at ${rig.tickIndex}: idle tip $tip, before ${last[claw]}") {
                            nearKeepOut(
                                point = tip,
                                margin = -0.01f
                            ) shouldBe false
                            last[claw]?.let { tip.dst(it) / STEP shouldBeLessThan IDLE_MAX_SPEED_CARRIED }
                        }
                        last[claw] = tip
                    }
                    false
                }
                idleFrames shouldBeGreaterThan 2000
            }

        it("does not stay under his platform when its pose is above him") {
            rig = WilyFinalBossRig(
                hardMode = true,
                seed = 19L
            )
            rig.toPhase2()
            rig.landPlayers()
            val under = HashMap<WilyCapsuleTentacle, Int>()
            var longest = 0
            var tick = 0
            rig.ticksUntil(60f) {
                val hop = 2.5f * abs(sin(++tick * STEP * 3.5f))
                rig.players[0].body.setCenter(
                    x = 3f * T,
                    y = (7.75f + hop) * T
                )
                for (claw in rig.claws()) {
                    val tip = tipOf(claw)
                    val atBottom = claw.isIdle() && claw.keepsOut && KEEP_OUT.any {
                        tip.x > it[0] && tip.x < it[2] && abs(tip.y - it[1]) < 0.01f
                    }
                    under[claw] = if (atBottom) (under[claw] ?: 0) + 1 else 0
                    longest = maxOf(longest, under[claw]!!)
                }
                false
            }
            longest shouldBeGreaterThan 0
            longest * STEP shouldBeLessThan MAX_TIME_UNDER_RIDER
        }
    }
})
