package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/** The length of each run (seconds): long enough that one volley more or less does not decide the volley rate. */
private const val RUN_SECONDS = 180f
private val MEGAMAN_XS = listOf(3f, 8f, 13f)
private val ATTACKS = setOf("LUNGE", "PIN", "DIVE", "CHARGE", "SLINGSHOT", "WALK")

/** The longest mean gap (seconds) from an attack's end to the next attack's start, tell included. */
private val MAX_MEAN_GAP = mapOf(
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

/** The least volleys a minute, the hard frenzy included: the cannon clock holds in each attack. */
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
            repeat(hitsTo(stage)) { rig.hitWithBullet() shouldBe true }
            rig.standMegaman(megamanX)
            val lastCenter = rig.boss.body.getCenter(Vector2())
            val center = Vector2()
            var stillTicks = 0
            var logged = rig.spawnLog.size
            var elapsed = 0f
            while (elapsed < RUN_SECONDS) {
                rig.tick()
                elapsed += STEP
                var volleySpawned = false
                for (i in logged until rig.spawnLog.size) if (rig.spawnLog[i] is WilyCapsuleOrb) volleySpawned = true
                logged = rig.spawnLog.size
                if (volleySpawned) spotStills.add(stillTicks * STEP)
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
            it("keeps the mean gap between attacks at or under its limit (hard=$hardMode)") {
                val gaps = run(
                    stage = stage,
                    hardMode = hardMode
                ).gaps
                gaps.size shouldBeGreaterThan 8
                withClue("mean gap of ${gaps.size} gaps") {
                    gaps.average().toFloat() shouldBeLessThanOrEqual MAX_MEAN_GAP[stage to hardMode]!!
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
