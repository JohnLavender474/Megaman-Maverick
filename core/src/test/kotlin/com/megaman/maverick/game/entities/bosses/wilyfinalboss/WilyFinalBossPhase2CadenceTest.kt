package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan

/**
 * Each run's length (seconds): 90 s held only 4 or 5 volleys, so one volley's draw moved the rate by 0.67 a minute and
 * the claw shape's random draws decided the volley check (`077j` snake claw).
 */
private const val RUN_SECONDS = 180f
private val MEGAMAN_XS = listOf(3f, 8f, 13f)
private val ATTACKS = setOf("LUNGE", "PIN", "DIVE", "CHARGE", "SLINGSHOT", "WALK")

/**
 * The mean gap (seconds) from an attack's end to the next attack's start, tell included, of `9a3e03a45` (before the
 * orb-spot hop and the equal hard tells), from 3 Mega Man places, 90 s each.
 */
private val OLD_MEAN_GAP = mapOf(
    (WilyCapsuleHealthStage.PROBE to false) to 7.01f,
    (WilyCapsuleHealthStage.PROBE to true) to 5.15f,
    (WilyCapsuleHealthStage.BRAWL to false) to 5.63f,
    (WilyCapsuleHealthStage.BRAWL to true) to 3.92f,
    (WilyCapsuleHealthStage.FRENZY to false) to 5.42f,
    (WilyCapsuleHealthStage.FRENZY to true) to 4.08f
)

/** Hard mode's mean gap is at least this much (seconds) shorter than normal's: from the hops, settles and rests. */
private const val HARD_GAP_SAVING = 0.6f

/** A volley hover's capsule holds still at its orb spot at most this long (seconds) before the volley flies. */
private const val SPOT_STILL_MAX = 0.65f

/**
 * The volleys a minute stay at least this many: the clock runs in the tells too, so the shorter hovers keep about the
 * rate of `b686f4dfc` (3.5 normal, 3.9 hard). The slower slingshot (owner, 2026-12-21) took the hard frenzy from 3 to
 * 2.8, as the clock holds in an attack, and the longer attacks of the final tuning to 2.2.
 */
private const val MIN_VOLLEYS_PER_MINUTE = 2.2f

private class CadenceRun(val gaps: List<Float>, val spotStills: List<Float>, val seconds: Float)

private fun hitsTo(stage: WilyCapsuleHealthStage) = 30 - when (stage) {
    WilyCapsuleHealthStage.PROBE -> 30
    WilyCapsuleHealthStage.BRAWL -> 20
    WilyCapsuleHealthStage.FRENZY -> 10
}

/**
 * Runs phase 2 in [stage] against a passive Mega Man standing on the floor at each of [MEGAMAN_XS] (the rig has no
 * contacts, so no hits and no gloats), with the orbs flying, and reads each gap between attacks and, for each volley,
 * how long the hull held still before it.
 */
private fun runCadence(stage: WilyCapsuleHealthStage, hardMode: Boolean): CadenceRun {
    val gaps = ArrayList<Float>()
    val spotStills = ArrayList<Float>()
    for (megamanX in MEGAMAN_XS) {
        val rig = WilyFinalBossRig(
            hardMode = hardMode,
            stepsCannonOrbs = true
        )
        try {
            rig.toPhase2()
            rig.landPlayers()
            repeat(hitsTo(stage)) { rig.hitWithBullet() }
            val body = rig.players[0].body
            body.setX(megamanX * T - body.getWidth() / 2f)
            body.setY(T)
            body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = true
            )
            val lastCenter = rig.boss.body.getCenter(Vector2())
            val center = Vector2()
            var stillTicks = 0
            var logged = rig.spawnLog.size
            var elapsed = 0f
            while (elapsed < RUN_SECONDS) {
                rig.tick()
                elapsed += STEP
                var volley = false
                for (i in logged until rig.spawnLog.size) if (rig.spawnLog[i] is WilyCapsuleOrb) volley = true
                logged = rig.spawnLog.size
                if (volley) spotStills.add(stillTicks * STEP)
                rig.boss.body.getCenter(center)
                stillTicks = if (center.epsilonEquals(lastCenter, 0.01f)) stillTicks + 1 else 0
                lastCenter.set(center)
            }
            var attackEnd = -1
            for (change in rig.phase2Changes) {
                if (change.from in ATTACKS) attackEnd = change.tick
                if (change.to in ATTACKS && attackEnd >= 0) gaps.add((change.tick - attackEnd) * STEP)
            }
        } finally {
            rig.dispose()
        }
    }
    return CadenceRun(
        gaps = gaps,
        spotStills = spotStills,
        seconds = RUN_SECONDS * MEGAMAN_XS.size
    )
}

class WilyFinalBossPhase2CadenceTest : DescribeSpec({

    val runs = HashMap<Pair<WilyCapsuleHealthStage, Boolean>, CadenceRun>()
    fun run(stage: WilyCapsuleHealthStage, hardMode: Boolean) =
        runs.getOrPut(stage to hardMode) {
            runCadence(
                stage = stage,
                hardMode = hardMode
            )
        }

    for (stage in WilyCapsuleHealthStage.entries) describe("the ${stage.name.lowercase()}") {
        for (hardMode in listOf(false, true)) {
            it("keeps the mean gap between attacks at or under the old cadence (hard=$hardMode)") {
                val gaps = run(
                    stage = stage,
                    hardMode = hardMode
                ).gaps
                gaps.size shouldBeGreaterThan 8
                withClue("mean gap of ${gaps.size} gaps") {
                    gaps.average().toFloat() shouldBeLessThanOrEqual OLD_MEAN_GAP[stage to hardMode]!!
                }
            }

            it("holds still at the orb spot only for the end of the charge-up, and keeps the volley rate (hard=$hardMode)") {
                val cadence = run(
                    stage = stage,
                    hardMode = hardMode
                )
                val stills = cadence.spotStills
                for (still in stills) withClue("still before a volley, of $stills") {
                    still shouldBeLessThan SPOT_STILL_MAX
                }
                withClue("volleys a minute") {
                    stills.size * 60f / cadence.seconds shouldBeGreaterThanOrEqual MIN_VOLLEYS_PER_MINUTE
                }
            }
        }

        it("keeps hard mode's gaps clearly shorter than normal's") {
            val normal = run(
                stage = stage,
                hardMode = false
            ).gaps.average().toFloat()
            val hard = run(
                stage = stage,
                hardMode = true
            ).gaps.average().toFloat()
            withClue("normal $normal s, hard $hard s") { normal - hard shouldBeGreaterThan HARD_GAP_SAVING }
        }
    }
})
