package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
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

/** Puts Mega Man's feet at [feetY] (tiles), his center at [x] (tiles), standing. */
private fun WilyFinalBossRig.standMegaman(x: Float, feetY: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feetY * T)
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = true
    )
}

/**
 * One lash of the claw that stuck in the floor: the farthest sweep at the stab height, the frames at that height, the
 * tip's height over the stab at the lash's last frame.
 */
private class LashRecord(
    val farthestSweep: Float,
    val lowFrames: Int,
    val finalRise: Float,
    val stabHeight: Float,
    val lowestTip: Float,
    val reachTime: Float,
    val nearestRise: Float
)

/** Mega Man's center x (tiles) in [recordLash]. */
private const val LASH_MEGAMAN_X = 3f

/**
 * A dodge must start before the tip is this far (tiles) past the stab toward the sweep, at shin height (within
 * [SHIN_BAND] of the stab's height). The snake's windup backs up its straight body, which can lean toward the sweep,
 * high over the floor, so a tip past the stab only counts at shin height.
 */
private const val DODGE_REACH = 1.5f
private const val LASH_BAND = 1f
private const val SHIN_BAND = 1.5f

/**
 * The rise counts once the tip has swept this far (tiles) from the stab at its height: the snake's windup backs up high
 * over the stab, near Mega Man, before the sweep, and is not the rise.
 */
private const val SWEPT_DISTANCE = 1f

/**
 * Runs phase 2 with Mega Man standing on the floor at x 3 until a claw sticks in the floor, then follows that claw
 * until it is idle again. The lash frames are the frames after the stick in which the claw still moves out.
 */
private fun recordLash(rig: WilyFinalBossRig): LashRecord {
    rig.standMegaman(
        x = LASH_MEGAMAN_X,
        feetY = 1f
    )
    var claw: WilyCapsuleTentacle? = null
    rig.ticksUntil(120f) {
        claw = rig.claws().firstOrNull { it.stuckInFloor }
        claw != null
    } shouldBe true
    val stab = claw!!.getTarget(Vector2())!!.scl(1f / T)
    rig.ticksUntil(2f) { claw!!.lashing } shouldBe true
    var lowestTip = Float.MAX_VALUE
    val tips = ArrayList<Vector2>()
    var nearestRise = Float.MAX_VALUE
    var swept = false
    var farthestSweep = 0f
    var lowFrames = 0
    var finalRise = 0f
    rig.ticksUntil(4f) {
        if (claw!!.getTentacleState() != TentacleState.LUNGING) return@ticksUntil true
        val tip = claw!!.getTarget(Vector2())!!.scl(1f / T)
        lowestTip = minOf(lowestTip, tip.y)
        tips.add(tip)
        if (swept && tip.y > stab.y + LASH_BAND) nearestRise = minOf(nearestRise, abs(tip.x - LASH_MEGAMAN_X))
        if (abs(tip.y - stab.y) < LASH_BAND) {
            if (abs(tip.x - stab.x) > SWEPT_DISTANCE) swept = true
            lowFrames++
            farthestSweep = maxOf(farthestSweep, abs(tip.x - stab.x))
        }
        finalRise = tip.y - stab.y
        false
    }
    val direction = if (tips.last().x > stab.x) 1f else -1f
    val reachFrame = tips.indexOfFirst {
        direction * (it.x - stab.x) >= DODGE_REACH && abs(it.y - stab.y) < SHIN_BAND
    }
    val reachTime = if (reachFrame < 0) Float.NaN else (reachFrame + 1) * STEP
    return LashRecord(
        farthestSweep = farthestSweep,
        lowFrames = lowFrames,
        finalRise = finalRise,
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
            val lashSpeed = if (hardMode) Phase2ConstVals.CLAW_LASH_SPEED_HARD else Phase2ConstVals.CLAW_LASH_SPEED
            it("strikes the claws of a lunge and a pin at $expected tiles per second, and brings them home at most twice as fast as a lash (hard=$hardMode)") {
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
                fastestReturn shouldBeLessThan 2f * lashSpeed + 0.1f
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
                lash.lowFrames shouldBeGreaterThan 8
                lash.farthestSweep shouldBeGreaterThan 4f
                lash.finalRise shouldBeGreaterThan 1.5f
            }

            val reaction = if (hardMode) 0.3f else 0.4f
            it("gives Mega Man $reaction s to react to the windup cue, sweeps at shin height and rises clear of him (hard=$hardMode)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                val lash = recordLash(rig)
                withClue("seconds from the cue until the tip is $DODGE_REACH tiles past the stab") {
                    lash.reachTime shouldBeGreaterThanOrEqual reaction + 0.2f - 1.5f * STEP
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
            rig.standMegaman(
                x = 3f,
                feetY = 1f
            )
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
            Phase2ConstVals.HOP_LEAN_DURATION shouldBe 0.15f
            Phase2ConstVals.HOP_DURATION shouldBe 0.5f
            Phase2ConstVals.HOP_DURATION_HARD shouldBe 0.35f
            Phase2ConstVals.SETTLE_DURATION shouldBe 0.15f
            Phase2ConstVals.SETTLE_DURATION_HARD shouldBe 0.05f
            Phase2ConstVals.PREPARE_DURATION shouldBe 1.1f
            Phase2ConstVals.PREPARE_DURATION_HARD shouldBe 0.85f
            Phase2ConstVals.CLAW_PREPARE_DURATION shouldBe 1f
            Phase2ConstVals.CLAW_PREPARE_DURATION_HARD shouldBe 0.8f
            Phase2ConstVals.AIM_LOCK_TIME shouldBe 0.5f
            Phase2ConstVals.AIM_LOCK_TIME_HARD shouldBe 0.4f
            Phase2ConstVals.PIN_FOLLOW_DELAY shouldBe 0.4f
            Phase2ConstVals.GLOAT_DURATION shouldBe 0.7f
            Phase2ConstVals.GLOAT_DURATION_HARD shouldBe 0.5f
            WilyCapsuleTentacle.STICK_DURATION shouldBe 1f
            Phase2ConstVals.DIVE_GRIP_DURATION shouldBe 0.25f
            Phase2ConstVals.DIVE_HOLD_DURATION shouldBe 0.75f
            WilyCapsuleHealthStage.PROBE.restDuration(hardMode = false) shouldBe 1f
            WilyCapsuleHealthStage.PROBE.restDuration(hardMode = true) shouldBe 0.6f
            for (stage in listOf(WilyCapsuleHealthStage.BRAWL, WilyCapsuleHealthStage.FRENZY)) {
                stage.restDuration(hardMode = false) shouldBe 0.75f
                stage.restDuration(hardMode = true) shouldBe 0.4f
            }
        }
    }
})
