package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleScissor
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

/** Puts Mega Man's feet at [feetY] (tiles), his center at [x] (tiles), standing. */
private fun WilyFinalBossRig.standMegaman(x: Float, feetY: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feetY * T)
    body.setBodySense(BodySense.FEET_ON_GROUND, true)
}

/** The parts of [claw] that hurt, from the anchor to the tip: its joints in spawn order, then its scissor. */
private fun WilyFinalBossRig.partsOf(claw: WilyCapsuleTentacle): List<MegaGameEntity> {
    val parts = clawHitParts()
    val joints = parts.filter { it is WilyCapsuleTentacleJoint && it.owner === claw }
    val scissor = parts.filter { it is WilyCapsuleTentacleScissor && it.owner === claw }
    return joints + scissor
}

/** The bounding box (tiles) of all damager shapes of [part]. */
private fun damagerBox(part: MegaGameEntity): GameRectangle {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    val scratch = GameRectangle()
    for (damager in (part as IBodyEntity).body.fixtures[FixtureType.DAMAGER]!!) {
        val box = damager.getShape().getBoundingRectangle(scratch)
        minX = minOf(minX, box.getX())
        minY = minOf(minY, box.getY())
        maxX = maxOf(maxX, box.getMaxX())
        maxY = maxOf(maxY, box.getMaxY())
    }
    return GameRectangle(minX / T, minY / T, (maxX - minX) / T, (maxY - minY) / T)
}

/** The clear distance (tiles) between two boxes: 0 when they touch. */
private fun clearance(a: GameRectangle, b: GameRectangle): Float {
    val dx = maxOf(0f, maxOf(a.getX() - b.getMaxX(), b.getX() - a.getMaxX()))
    val dy = maxOf(0f, maxOf(a.getY() - b.getMaxY(), b.getY() - a.getMaxY()))
    return sqrt(dx * dx + dy * dy)
}

/**
 * One lash of the claw that stuck in the floor: the farthest sweep at the stab height, the frames at that height, the
 * tip's height over the stab at the lash's last frame, and the narrowest gap of the body.
 */
private class LashRecord(
    val farthestSweep: Float,
    val lowFrames: Int,
    val finalRise: Float,
    val narrowestGap: Float,
    val frames: Int,
    val stabHeight: Float,
    val lowestTip: Float,
    val reachTime: Float,
    val nearestRise: Float
)

/** Mega Man's center x (tiles) in [recordLash]. */
private const val LASH_MEGAMAN_X = 3f

/**
 * A joint this close (tiles) to the anchor sits on it: a lashing claw shorter than its spaced layout tucks its joints
 * into the anchor, so no gap opens between such a joint and the anchor side.
 */
private const val ON_ANCHOR = 0.05f

/** A dodge must start before the tip is this far (tiles) past the stab toward the sweep. */
private const val DODGE_REACH = 1.5f

/**
 * Runs phase 2 with Mega Man standing on the floor at x 3 until a claw sticks in the floor, then follows that claw
 * until it is idle again. The lash frames are the frames after the stick in which the claw still moves out.
 */
private fun recordLash(rig: WilyFinalBossRig): LashRecord {
    rig.standMegaman(x = LASH_MEGAMAN_X, feetY = 1f)
    var claw: WilyCapsuleTentacle? = null
    rig.ticksUntil(120f) {
        claw = rig.claws().firstOrNull { it.stuckInFloor }
        claw != null
    } shouldBe true
    val stab = claw!!.getTarget(Vector2())!!.scl(1f / T)
    rig.ticksUntil(2f) { claw!!.lashing } shouldBe true
    var lowestTip = Float.MAX_VALUE
    val tipXs = ArrayList<Float>()
    var nearestRise = Float.MAX_VALUE
    var farthestSweep = 0f
    var lowFrames = 0
    var finalRise = 0f
    var narrowestGap = Float.MAX_VALUE
    var frames = 0
    rig.ticksUntil(4f) {
        if (claw!!.getTentacleState() != TentacleState.LUNGING) return@ticksUntil true
        frames++
        val tip = claw!!.getTarget(Vector2())!!.scl(1f / T)
        lowestTip = minOf(lowestTip, tip.y)
        tipXs.add(tip.x)
        if (tip.y > stab.y + 0.25f) nearestRise = minOf(nearestRise, abs(tip.x - LASH_MEGAMAN_X))
        if (abs(tip.y - stab.y) < 0.25f) {
            lowFrames++
            farthestSweep = maxOf(farthestSweep, abs(tip.x - stab.x))
        }
        finalRise = tip.y - stab.y
        val parts = rig.partsOf(claw!!)
        val anchor = claw!!.getAnchor(Vector2())!!
        for (i in 2 until parts.size) {
            if ((parts[i - 1] as IBodyEntity).body.getCenter(Vector2()).dst(anchor) < ON_ANCHOR * T) continue
            narrowestGap = minOf(narrowestGap, clearance(damagerBox(parts[i - 1]), damagerBox(parts[i])))
        }
        false
    }
    val direction = if (tipXs.last() > stab.x) 1f else -1f
    val reachFrame = tipXs.indexOfFirst { direction * (it - stab.x) >= DODGE_REACH }
    val reachTime = if (reachFrame < 0) Float.NaN else (reachFrame + 1) * STEP
    return LashRecord(
        farthestSweep = farthestSweep,
        lowFrames = lowFrames,
        finalRise = finalRise,
        narrowestGap = narrowestGap,
        frames = frames,
        stabHeight = stab.y - 1f,
        lowestTip = lowestTip - stab.y,
        reachTime = reachTime,
        nearestRise = nearestRise
    )
}

class WilyFinalBossPhase2WhipTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    describe("strike speed") {
        for (hardMode in listOf(false, true)) {
            val expected = if (hardMode) 13f else 11f
            it("strikes the claws of a lunge and a pin at $expected tiles per second, and returns them at 18 (hard=$hardMode, the stab, not its lash)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                val claws = rig.claws()
                val last = Array(2) { Vector2() }
                val lastState = arrayOfNulls<TentacleState>(2)
                var fastestStrike = 0f
                var fastestReturn = 0f
                rig.ticksUntil(60f) {
                    val clawAttack = rig.phase2State == "LUNGE" || rig.phase2State == "PIN"
                    for (i in 0..1) {
                        val tip = claws[i].getTarget(Vector2())!!
                        val state = claws[i].getTentacleState()
                        if (clawAttack && state == lastState[i]) {
                            val moved = tip.dst(last[i]) / T / STEP
                            if (state == TentacleState.LUNGING && !claws[i].lashing) fastestStrike = maxOf(fastestStrike, moved)
                            if (state == TentacleState.RETURNING) fastestReturn = maxOf(fastestReturn, moved)
                        }
                        lastState[i] = state
                        last[i].set(tip)
                    }
                    false
                }
                fastestStrike shouldBe (expected plusOrMinus 0.05f)
                fastestReturn shouldBeGreaterThanOrEqual 18f - 0.05f
            }
        }
    }

    describe("lash") {
        for (hardMode in listOf(false, true)) {
            it("lashes the claw that stuck: its tip sweeps sideways at the stab height, then rises before it returns (hard=$hardMode)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                val lash = recordLash(rig)
                lash.lowFrames shouldBeGreaterThan 20
                lash.farthestSweep shouldBeGreaterThan 4f
                lash.finalRise shouldBeGreaterThan 3f
            }

            it("keeps every gap between two parts of a lashing claw off the anchor wider than Mega Man is tall (hard=$hardMode)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                val lash = recordLash(rig)
                lash.frames shouldBeGreaterThan 20
                withClue("narrowest gap in tiles") { lash.narrowestGap shouldBeGreaterThanOrEqual MEGAMAN_BODY_HEIGHT }
            }

            val reaction = if (hardMode) 0.3f else 0.4f
            it("gives Mega Man $reaction s to react to the windup cue, sweeps at shin height and rises clear of him (hard=$hardMode)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                val lash = recordLash(rig)
                withClue("seconds from the cue until the tip is $DODGE_REACH tiles past the stab") {
                    lash.reachTime shouldBeGreaterThanOrEqual reaction + 0.2f
                }
                withClue("stab height over the floor") { lash.stabHeight shouldBeLessThan 0.76f }
                withClue("lowest tip under the stab") { lash.lowestTip shouldBeGreaterThan -0.01f }
                withClue("nearest rise to Mega Man") { lash.nearestRise shouldBeGreaterThanOrEqual 2f - 0.01f }
            }
        }

        it("calls off a lash when Mega Man is hit: the claw returns at once") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegaman(x = 3f, feetY = 1f)
            var claw: WilyCapsuleTentacle? = null
            rig.ticksUntil(120f) {
                claw = rig.claws().firstOrNull { it.stuckInFloor }
                claw != null
            } shouldBe true
            rig.ticksUntil(2f) { !claw!!.stuckInFloor } shouldBe true
            rig.ticks(0.2f)
            claw!!.getTentacleState() shouldBe TentacleState.LUNGING
            rig.players[0].startDamage()
            rig.tick()
            claw!!.getTentacleState() shouldBe TentacleState.RETURNING
        }
    }

    describe("delays between attacks") {
        it("keeps the hops, settles, tells, aim locks, pin follow, rests, gloats, the stick time and the dive's grip and hold") {
            Phase2ConstVals.HOP_LEAN_DURATION shouldBe 0.2f
            Phase2ConstVals.HOP_DURATION shouldBe 0.75f
            Phase2ConstVals.HOP_DURATION_HARD shouldBe 0.55f
            Phase2ConstVals.SETTLE_DURATION shouldBe 0.5f
            Phase2ConstVals.SETTLE_DURATION_HARD shouldBe 0.25f
            Phase2ConstVals.PREPARE_DURATION shouldBe 1.5f
            Phase2ConstVals.CLAW_PREPARE_DURATION shouldBe 1.4f
            Phase2ConstVals.AIM_LOCK_TIME shouldBe 0.5f
            Phase2ConstVals.PIN_FOLLOW_DELAY shouldBe 0.4f
            Phase2ConstVals.GLOAT_DURATION shouldBe 1f
            Phase2ConstVals.GLOAT_DURATION_HARD shouldBe 0.75f
            WilyCapsuleTentacle.STICK_DURATION shouldBe 1f
            Phase2ConstVals.DIVE_GRIP_DURATION shouldBe 0.25f
            Phase2ConstVals.DIVE_HOLD_DURATION shouldBe 0.75f
            WilyCapsuleHealthStage.PROBE.restDuration(hardMode = false) shouldBe 2f
            WilyCapsuleHealthStage.PROBE.restDuration(hardMode = true) shouldBe 1.25f
            for (stage in listOf(WilyCapsuleHealthStage.BRAWL, WilyCapsuleHealthStage.FRENZY)) {
                stage.restDuration(hardMode = false) shouldBe 1.5f
                stage.restDuration(hardMode = true) shouldBe 0.75f
            }
        }
    }
})
