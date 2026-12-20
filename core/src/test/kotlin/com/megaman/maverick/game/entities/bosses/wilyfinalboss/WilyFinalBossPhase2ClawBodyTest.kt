package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleChain
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * A hanging claw counts as still once its anchor and its tip have moved slower than [STILL_SPEED] (tiles per second)
 * for [STILL_TIME] (seconds); its joints may then be at most [HANG_LINE_BOUND] (tiles) off its line. The old hang
 * writhe put them up to about 0.08 tiles off.
 */
private const val STILL_SPEED = 0.4f
private const val STILL_TIME = 0.5f
private const val HANG_LINE_BOUND = 0.03f

/**
 * No joint moves faster than this (tiles per second): the chain's cap, just above the fastest tip of phase 2 (the
 * lash's peak in hard mode, 2 x 11). The springs and the link floor's bow flung joints at up to 208 before (round 4).
 */
private const val JOINT_SPEED_BOUND = WilyCapsuleTentacleChain.JOINT_MAX_SPEED + 0.01f

/**
 * Along the line from the anchor to the drawn tip, no link is longer or shorter than the mean link by more than this
 * (tiles). Before round 5 a lash put joint 1 on the anchor joint and the outer links at 3.5 tiles.
 */
private const val LINK_SPREAD_BOUND = 0.01f

/** The move of [claw] in phase 2 [state], for the bounds per attack. */
private fun attackOf(state: String, claw: WilyCapsuleTentacle) = when {
    claw.lashing -> "lash"
    (state == "LUNGE" || state == "PIN") && !claw.isIdle() -> "stab"
    state == "DIVE" -> "dive"
    state == "WALK" -> "walk"
    state == "CHARGE" -> "charge"
    state == "LOW_SWAY" -> "low sway"
    else -> "hang"
}

/** The move of [claw] for the spacing bound: the stick and the return on top of [attackOf]. */
private fun moveOf(state: String, claw: WilyCapsuleTentacle) = when {
    claw.stuckInFloor -> "stick"
    claw.getTentacleState() == TentacleState.RETURNING -> "return"
    else -> attackOf(state, claw)
}

private fun WilyFinalBossRig.standMegamanOnFloor(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(BodySense.FEET_ON_GROUND, true)
}

/** The joints of [claw], in chain order from the anchor. */
private fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filter { it is WilyCapsuleTentacleJoint && it.owner === claw }.map { it as WilyCapsuleTentacleJoint }

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

/** The drawn tip of [claw] (tiles): its scissor, which follows the tip at most `JOINT_MAX_SPEED`. */
private fun WilyFinalBossRig.drawnTipOf(claw: WilyCapsuleTentacle) =
    scissors().first { it.owner === claw }.body.getCenter(Vector2()).scl(1f / T)

/**
 * The largest difference (tiles) of a link of [claw] from its mean link, along the line from the anchor joint to the
 * drawn tip; 0 for a claw shorter than a tile.
 */
private fun WilyFinalBossRig.linkSpread(claw: WilyCapsuleTentacle): Float {
    val points = jointsOf(claw).map { it.body.getCenter(Vector2()).scl(1f / T) } + drawnTipOf(claw)
    val direction = Vector2(points.last()).sub(points.first())
    val length = direction.len()
    if (length < 1f) return 0f
    direction.scl(1f / length)
    val mean = length / (points.size - 1)
    var spread = 0f
    for (i in 1 until points.size) {
        val link = Vector2(points[i]).sub(points[i - 1]).dot(direction)
        spread = maxOf(spread, abs(link - mean))
    }
    return spread
}

/** How far (tiles) [point] is from the line through [from] and [to]. */
private fun lineDistance(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 0.0001f) return point.dst(from)
    return abs((point.x - from.x) * dy - (point.y - from.y) * dx) / length
}

/** The farthest (tiles) that a joint of [claw] past the anchor joint is from its line from the anchor to the drawn tip. */
private fun WilyFinalBossRig.farthestJointOffLine(claw: WilyCapsuleTentacle): Float {
    val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
    val tip = drawnTipOf(claw)
    var farthest = 0f
    for (joint in jointsOf(claw).drop(1))
        farthest = maxOf(farthest, lineDistance(joint.body.getCenter(Vector2()).scl(1f / T), anchor, tip))
    return farthest
}

class WilyFinalBossPhase2ClawBodyTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    it("draws no path line and no shiver: a claw has no sprites of its own, and each joint draws at its body") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var tellFrames = 0
        rig.ticksUntil(30f) {
            if (rig.phase2State == "PREPARE") tellFrames++
            for (claw in rig.claws()) {
                claw.getComponent(SpritesComponent::class).shouldBeNull()
                for (joint in rig.jointsOf(claw)) {
                    val component = joint.getComponent(SpritesComponent::class)!!
                    component.preProcess(0f)
                    component.sprites.size shouldBe 1
                    val sprite = component.sprites[WilyCapsuleTentacleJoint.TAG]
                    val center = joint.body.getCenter(Vector2())
                    withClue("${rig.phase2State}: joint sprite center off its body") {
                        abs(sprite.x + sprite.width / 2f - center.x) shouldBeLessThan 0.001f
                        abs(sprite.y + sprite.height / 2f - center.y) shouldBeLessThan 0.001f
                    }
                }
            }
            false
        }
        tellFrames shouldBeGreaterThan 60
    }

    it("keeps a hanging claw's joints on its anchor-to-tip line outside a dive: no writhe, only the tip drifts") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var stillFrames = 0
        var farthest = 0f
        val stillTime = FloatArray(2)
        val lastAnchor = Array(2) { Vector2() }
        val lastTip = Array(2) { Vector2() }
        rig.ticksUntil(90f) {
            for ((i, claw) in rig.claws().withIndex()) {
                val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
                val tip = tipOf(claw)
                val slow = anchor.dst(lastAnchor[i]) / STEP < STILL_SPEED && tip.dst(lastTip[i]) / STEP < STILL_SPEED
                val hangs = claw.isIdle() && rig.phase2State != "DIVE"
                stillTime[i] = if (hangs && slow) stillTime[i] + STEP else 0f
                lastAnchor[i].set(anchor)
                lastTip[i].set(tip)
                if (stillTime[i] < STILL_TIME) continue
                stillFrames++
                farthest = maxOf(farthest, rig.farthestJointOffLine(claw))
            }
            false
        }
        stillFrames shouldBeGreaterThan 100
        withClue("farthest joint off the line in tiles") { farthest shouldBeLessThan HANG_LINE_BOUND }
    }

    for ((megamanX, hardMode) in listOf(3f to false, 13f to true)) {
        it("keeps every joint within the slither of its anchor-to-tip line, and no faster than $JOINT_SPEED_BOUND tiles per second, in every attack (Mega Man at $megamanX, hard=$hardMode; 6.7 tiles and 208 before)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanOnFloor(x = megamanX)
            val reach = HashMap<String, Float>()
            val speed = HashMap<String, Float>()
            val last = HashMap<WilyCapsuleTentacleJoint, Vector2>()
            rig.ticksUntil(90f) {
                for (claw in rig.claws()) {
                    val move = attackOf(rig.phase2State, claw)
                    val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
                    val tip = rig.drawnTipOf(claw)
                    for (joint in rig.jointsOf(claw).drop(1)) {
                        val center = joint.body.getCenter(Vector2()).scl(1f / T)
                        reach[move] = maxOf(reach[move] ?: 0f, lineDistance(center, anchor, tip))
                        val previous = last[joint]
                        if (previous != null) speed[move] = maxOf(speed[move] ?: 0f, center.dst(previous) / STEP)
                        last[joint] = center
                    }
                }
                false
            }
            withClue("attacks seen: ${reach.keys}") { reach.keys.containsAll(listOf("lash", "stab", "dive")) shouldBe true }
            for ((move, farthest) in reach) withClue("$move: farthest joint off the line (tiles)") {
                farthest shouldBeLessThan WilyCapsuleTentacleChain.SLITHER_AMPLITUDE + 0.005f
            }
            for ((move, fastest) in speed) withClue("$move: fastest joint (tiles per second)") {
                fastest shouldBeLessThan JOINT_SPEED_BOUND
            }
        }
    }

    it("puts no whip crack on a stab or a lash: at the swing's start the joints are within the slither of the line") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var lashFrames = 0
        var farthest = 0f
        rig.ticksUntil(60f) {
            for (claw in rig.claws()) {
                if (!claw.lashing && rig.phase2State != "LUNGE" && rig.phase2State != "PIN") continue
                if (claw.lashing) lashFrames++
                farthest = maxOf(farthest, rig.farthestJointOffLine(claw))
            }
            lashFrames > 120
        }
        lashFrames shouldBeGreaterThan 60
        farthest shouldBeLessThan WilyCapsuleTentacleChain.SLITHER_AMPLITUDE + 0.005f
    }

    for ((megamanX, hardMode) in listOf(3f to false, 13f to true)) {
        it("spaces the joints evenly along the claw in every move: hang, stab, lash, dive, walk, return, stick (Mega Man at $megamanX, hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            repeat(10) { rig.hitWithBullet() }
            rig.standMegamanOnFloor(x = megamanX)
            val spread = HashMap<String, Float>()
            rig.ticksUntil(120f) {
                for (claw in rig.claws()) {
                    val move = moveOf(rig.phase2State, claw)
                    spread[move] = maxOf(spread[move] ?: 0f, rig.linkSpread(claw))
                }
                false
            }
            withClue("moves seen: ${spread.keys}") {
                spread.keys.containsAll(listOf("hang", "stab", "lash", "dive", "walk", "return", "stick")) shouldBe true
            }
            for ((move, worst) in spread) withClue("$move: widest link off the mean link (tiles)") {
                worst shouldBeLessThan LINK_SPREAD_BOUND
            }
        }
    }
})
