package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.megaman.components.getMegamanSpritePriority
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

/** The farthest (tiles) that a dash center or a tip place may be from the other path. */
private const val PATH_TOLERANCE = 0.6f

/** After a lash, the link floor's bow lets go of the body over this time (seconds); the bound skips it. */
private const val LASH_SETTLE_TIME = 0.25f

private fun WilyFinalBossRig.standMegamanOnFloor(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(BodySense.FEET_ON_GROUND, true)
}

/** The joints of [claw], in chain order from the anchor. */
private fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filter { it is WilyCapsuleTentacleJoint && it.owner === claw }.map { it as WilyCapsuleTentacleJoint }

/** Runs [joint]'s sprite pre-process and returns the joint sprite. */
private fun spriteOf(joint: WilyCapsuleTentacleJoint): GameSprite {
    val component = joint.getComponent(SpritesComponent::class)!!
    component.preProcess(0f)
    return component.sprites[WilyCapsuleTentacleJoint.TAG]
}

/** The joint sprite's center minus the joint body's center, in x (game px). */
private fun shiverOf(joint: WilyCapsuleTentacleJoint): Float {
    val sprite = spriteOf(joint)
    return sprite.x + sprite.width / 2f - joint.body.getCenter(Vector2()).x
}

/** Runs [claw]'s sprite pre-process and returns the shown dashes of its tip path line. */
private fun dashesOf(claw: WilyCapsuleTentacle): List<GameSprite> {
    val component = claw.getComponent(SpritesComponent::class)!!
    component.preProcess(0f)
    val shown = ArrayList<GameSprite>()
    val values = component.sprites.values()
    while (values.hasNext()) {
        val sprite = values.next()
        if (!sprite.hidden) shown.add(sprite)
    }
    return shown
}

/** The centers (tiles) of [claw]'s shown dashes. */
private fun dashCentersOf(claw: WilyCapsuleTentacle) =
    dashesOf(claw).map { Vector2((it.x + it.width / 2f) / T, (it.y + it.height / 2f) / T) }

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

/** How far (tiles) [point] is from the segment from [a] to [b]. */
private fun segmentDistance(point: Vector2, a: Vector2, b: Vector2): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lengthSquared = dx * dx + dy * dy
    if (lengthSquared < 0.000001f) return point.dst(a)
    val ratio = (((point.x - a.x) * dx + (point.y - a.y) * dy) / lengthSquared).coerceIn(0f, 1f)
    return point.dst(a.x + ratio * dx, a.y + ratio * dy)
}

/** How far (tiles) [point] is from the polyline through [path]. */
private fun pathDistance(point: Vector2, path: List<Vector2>): Float {
    if (path.size == 1) return point.dst(path[0])
    var nearest = Float.MAX_VALUE
    for (i in 1 until path.size) nearest = minOf(nearest, segmentDistance(point, path[i - 1], path[i]))
    return nearest
}

/** How far (tiles) [point] is from the line through [from] and [to]. */
private fun lineDistance(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 0.0001f) return point.dst(from)
    return abs((point.x - from.x) * dy - (point.y - from.y) * dx) / length
}

/**
 * Checks that the line that [claw] showed ([dashes], tiles) is the path its tip then took ([tipPath], tiles): each dash
 * lies on the tip's path, and each place of the tip lies on the dashes.
 */
private fun shouldFollow(dashes: List<Vector2>, tipPath: List<Vector2>, clue: String) {
    withClue("$clue: ${dashes.size} dashes, ${tipPath.size} tip places") {
        dashes.size shouldBeGreaterThan 3
        tipPath.size shouldBeGreaterThan 3
        for (dash in dashes) withClue("dash $dash") { pathDistance(dash, tipPath) shouldBeLessThan PATH_TOLERANCE }
        for (tip in tipPath) withClue("tip $tip") { dashes.minOf { it.dst(tip) } shouldBeLessThan PATH_TOLERANCE }
    }
}

/**
 * Runs phase 2 until a tell of one of [cards] ends, with Mega Man standing still; [actingClaws] picks the claws that
 * the card moves at the tell's last frame. Returns per acting claw its dashes at that frame and its tip's places from
 * its move's start until it returns, or until [moveEnds] says the move is over.
 */
private fun recordTellAndMove(
    rig: WilyFinalBossRig,
    cards: Set<String>,
    actingClaws: () -> List<WilyCapsuleTentacle>,
    moveEnds: (WilyCapsuleTentacle) -> Boolean = { it.getTentacleState() == TentacleState.RETURNING }
): List<Pair<List<Vector2>, List<Vector2>>> {
    var tellDashes: List<Pair<WilyCapsuleTentacle, List<Vector2>>> = emptyList()
    rig.ticksUntil(120f) {
        if (rig.phase2State == "PREPARE") tellDashes = actingClaws().map { it to dashCentersOf(it) }
        rig.phase2State in cards
    } shouldBe true
    val tipPaths = tellDashes.map { ArrayList<Vector2>() }
    val started = BooleanArray(tellDashes.size)
    val ended = BooleanArray(tellDashes.size)
    rig.ticksUntil(6f) {
        for ((i, pair) in tellDashes.withIndex()) {
            val claw = pair.first
            if (!claw.isIdle()) started[i] = true
            if (started[i] && moveEnds(claw)) ended[i] = true
            if (started[i] && !ended[i]) tipPaths[i].add(tipOf(claw))
        }
        ended.all { it }
    }
    return tellDashes.mapIndexed { i, pair -> pair.second to tipPaths[i] }
}

class WilyFinalBossPhase2WritheTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    for (hardMode in listOf(false, true)) {
        it("shivers the claw that a lunge or a pin moves at the start of its tell, and shows its tip path (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanOnFloor(x = 3f)
            var clawTells = 0
            var lastState = rig.phase2State
            rig.ticksUntil(90f) {
                val state = rig.phase2State
                if (state == "PREPARE" && lastState != "PREPARE") {
                    rig.tick()
                    val claws = rig.claws()
                    val shivering = claws.filter { claw -> rig.jointsOf(claw).any { shiverOf(it) != 0f } }
                    rig.ticksUntil(2f) { rig.phase2State != "PREPARE" }
                    val attack = rig.phase2State
                    if (attack == "LUNGE" || attack == "PIN") {
                        clawTells++
                        withClue("tell of $attack") {
                            shivering.size shouldBeGreaterThan 0
                            for (claw in shivering) dashesOf(claw).size shouldBeGreaterThan 0
                        }
                    }
                }
                lastState = rig.phase2State
                clawTells >= 3
            } shouldBe true
        }
    }

    it("draws no ghosts: each joint shows only its own sprite") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        rig.ticksUntil(20f) {
            for (claw in rig.claws()) for (joint in rig.jointsOf(claw)) {
                val sprites = joint.getComponent(SpritesComponent::class)!!.sprites
                sprites.size shouldBe 1
                sprites.containsKey(WilyCapsuleTentacleJoint.TAG) shouldBe true
            }
            false
        }
    }

    it("shows the tip path only in a tell and while the claw strikes or holds, never in a hang or a return") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var hangChecks = 0
        var tellShows = 0
        var moveShows = 0
        var lastState = rig.phase2State
        rig.ticksUntil(40f) {
            val inTell = rig.phase2State == "PREPARE" || lastState == "PREPARE"
            for (claw in rig.claws()) {
                val shown = dashesOf(claw).isNotEmpty()
                val state = claw.getTentacleState()
                withClue("${rig.phase2State}, claw $state") {
                    when {
                        state == TentacleState.RETURNING -> shown shouldBe false
                        state == TentacleState.IDLE && !inTell -> {
                            hangChecks++
                            shown shouldBe false
                        }

                        state == TentacleState.IDLE && shown -> tellShows++
                        shown -> moveShows++
                    }
                }
            }
            lastState = rig.phase2State
            false
        }
        hangChecks shouldBeGreaterThan 600
        tellShows shouldBeGreaterThan 30
        moveShows shouldBeGreaterThan 30
    }

    describe("the tip path follows the tip") {
        it("of a lunge and a pin: the stab to the locked aim, then the lash") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanOnFloor(x = 3f)
            val moves = recordTellAndMove(
                rig = rig,
                cards = setOf("LUNGE", "PIN"),
                actingClaws = { rig.claws().filter { claw -> dashesOf(claw).isNotEmpty() } }
            )
            moves.size shouldBe 1
            shouldFollow(
                dashes = moves[0].first,
                tipPath = moves[0].second,
                clue = "stab and lash"
            )
        }

        it("of a dive: each claw's stab beside the aim") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanOnFloor(x = 3f)
            val moves = recordTellAndMove(
                rig = rig,
                cards = setOf("DIVE"),
                actingClaws = { rig.claws() },
                moveEnds = { it.getTentacleState() != TentacleState.LUNGING }
            )
            moves.size shouldBe 2
            for ((dashes, tipPath) in moves) shouldFollow(
                dashes = dashes,
                tipPath = tipPath,
                clue = "dive"
            )
        }

        it("of a walk step: up, over to the hang, and down to the stamp") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            repeat(10) { rig.hitWithBullet() shouldBe true }
            rig.standMegamanOnFloor(x = 3f)
            var stepper: WilyCapsuleTentacle? = null
            rig.ticksUntil(150f) {
                if (rig.phase2State == "WALK") rig.releaseShots()
                stepper = rig.claws().firstOrNull {
                    rig.phase2State == "WALK" && it.holding && !it.planted && dashesOf(it).size > 3 &&
                        rig.claws().all { claw -> claw === it || claw.planted }
                }
                stepper != null
            } shouldBe true
            val claw = stepper!!
            val dashes = dashCentersOf(claw)
            val tipPath = ArrayList<Vector2>()
            rig.ticksUntil(6f) {
                tipPath.add(tipOf(claw))
                claw.planted
            } shouldBe true
            shouldFollow(
                dashes = dashes,
                tipPath = tipPath,
                clue = "walk step"
            )
        }
    }

    it("keeps the joints near the line from the anchor to the tip outside a lash and its settle (2.14 tiles before)") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var farthest = 0f
        val sinceLash = FloatArray(2) { Float.MAX_VALUE }
        rig.ticksUntil(60f) {
            for ((i, claw) in rig.claws().withIndex()) {
                sinceLash[i] = if (claw.lashing) 0f else sinceLash[i] + STEP
                if (sinceLash[i] < LASH_SETTLE_TIME) continue
                val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
                val tip = tipOf(claw)
                for (joint in rig.jointsOf(claw).drop(1))
                    farthest = maxOf(farthest, lineDistance(joint.body.getCenter(Vector2()).scl(1f / T), anchor, tip))
            }
            false
        }
        farthest shouldBeLessThan 1f
    }

    it("draws the tip path under Mega Man") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
        val dash = rig.claws()[0].getComponent(SpritesComponent::class)!!.sprites.values().next()
        dash.priority.compareTo(getMegamanSpritePriority(DrawingPriority())) shouldBeLessThan 0
    }
})
