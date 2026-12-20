package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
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

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

/** How far (tiles) [point] is from the line through [from] and [to]. */
private fun lineDistance(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 0.0001f) return point.dst(from)
    return abs((point.x - from.x) * dy - (point.y - from.y) * dx) / length
}

/** The farthest (tiles) that a joint of [claw] past the anchor joint is from its anchor-to-tip line. */
private fun WilyFinalBossRig.farthestJointOffLine(claw: WilyCapsuleTentacle): Float {
    val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
    val tip = tipOf(claw)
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
                farthest = maxOf(farthest, rig.farthestJointOffLine(claw))
            }
            false
        }
        farthest shouldBeLessThan 1f
    }
})
