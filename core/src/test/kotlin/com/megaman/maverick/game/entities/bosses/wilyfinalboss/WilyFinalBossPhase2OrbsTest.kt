package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb.WilyCapsuleOrbState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val TICK_TOLERANCE = 2

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

private enum class OrbStage { SPAWNED, FLYING, PAUSED, LAUNCHED, POPPED, GONE }

/** One cannon orb of the run: the ticks of its arrival at its pause point and of its launch, and its pause states. */
private class TrackedOrb(val orb: WilyCapsuleOrb, val spawnTick: Int) {
    var stage = OrbStage.SPAWNED
    var pausedTick = -1
    var launchedTick = -1
    val launchVelocity = Vector2()
    val aimAtLaunch = Vector2()
    val statesInPause = HashSet<String>()
}

private fun orbRig(hardMode: Boolean = false) = WilyFinalBossRig(
    hardMode = hardMode,
    stepsCannonOrbs = true
)

private fun WilyFinalBossRig.standMegamanAt(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = true
    )
}

/**
 * Ticks until [done] or [maxSeconds], and follows each cannon orb through its stages. A launched orb is destroyed
 * after its launch is read, so that a long run keeps few orbs.
 */
private fun WilyFinalBossRig.trackOrbs(
    tracked: MutableList<TrackedOrb>,
    maxSeconds: Float,
    done: () -> Boolean = { false }
): Boolean = ticksUntil(maxSeconds) {
    for (i in 0 until spawnLog.size) {
        val entity = spawnLog[i]
        if (entity is WilyCapsuleOrb && tracked.none { it.orb === entity })
            tracked.add(TrackedOrb(
                orb = entity,
                spawnTick = tickIndex
            ))
    }
    for (orbTrack in tracked) {
        val orb = orbTrack.orb
        if (orbTrack.stage == OrbStage.LAUNCHED || orbTrack.stage == OrbStage.POPPED || orbTrack.stage == OrbStage.GONE)
            continue
        if (orb.orbState == WilyCapsuleOrbState.EXPLODING) {
            orbTrack.stage = OrbStage.POPPED
            continue
        }
        if (!orb.existenceState.liveAfterUpdate) {
            orbTrack.stage = OrbStage.GONE
            continue
        }
        if (!orb.existenceState.liveNow) continue
        val moving = !orb.body.physics.velocity.isZero
        when (orbTrack.stage) {
            OrbStage.SPAWNED -> if (moving) orbTrack.stage = OrbStage.FLYING
            OrbStage.FLYING -> if (!moving) {
                orbTrack.stage = OrbStage.PAUSED
                orbTrack.pausedTick = tickIndex
            }

            OrbStage.PAUSED -> if (moving) {
                orbTrack.stage = OrbStage.LAUNCHED
                orbTrack.launchedTick = tickIndex
                orbTrack.launchVelocity.set(orb.body.physics.velocity)
                orbTrack.aimAtLaunch.set(players[0].body.getCenter(Vector2())).sub(orb.body.getCenter(Vector2()))
                services.engine.destroy(orb)
            } else orbTrack.statesInPause.add(phase2State)

            else -> {}
        }
    }
    done()
}

/** The orbs of one volley: the orbs spawned in the same tick, two or (hard mode, bottom barrel) three. */
private fun volleys(tracked: List<TrackedOrb>) = tracked.groupBy { it.spawnTick }.values.filter { it.size >= 2 }

class WilyFinalBossPhase2OrbsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    describe("cannon orbs") {
        for (hardMode in listOf(false, true)) {
            it("launch a volley a pause after all its orbs arrive (hard=$hardMode)") {
                rig = orbRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.standMegamanAt(8f)
                val tracked = ArrayList<TrackedOrb>()
                val runSeconds = 90f
                rig.trackOrbs(
                    tracked = tracked,
                    maxSeconds = runSeconds
                )
                val endTick = rig.tickIndex
                val pauseTicks = ticksOf(Phase2ConstVals.ORB_PAUSE_DURATION)
                val launchSpeed = if (hardMode) Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED_HARD
                else Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED
                val volleys = volleys(tracked).filter { volley -> volley.all { it.stage != OrbStage.SPAWNED } }
                volleys.shouldNotBeEmpty()
                for (volley in volleys) {
                    if (volley.any { it.stage == OrbStage.FLYING }) continue
                    val lastArrival = volley.maxOf { it.pausedTick }
                    if (lastArrival + pauseTicks + TICK_TOLERANCE >= endTick) continue
                    for (orbTrack in volley) withClue("volley of ${orbTrack.spawnTick}: ${orbTrack.statesInPause}") {
                        orbTrack.stage shouldBe OrbStage.LAUNCHED
                        orbTrack.launchedTick shouldBeInRange
                            lastArrival + pauseTicks - TICK_TOLERANCE..lastArrival + pauseTicks + TICK_TOLERANCE
                        orbTrack.launchVelocity.len() shouldBe (launchSpeed * T plusOrMinus 0.01f)
                        val angle = orbTrack.launchVelocity.angleDeg(orbTrack.aimAtLaunch)
                        minOf(angle, 360f - angle) shouldBe (0f plusOrMinus 2f)
                    }
                }
            }
        }

        for (hardMode in listOf(false, true)) {
            it("charge up the last 1.1 s before each volley, all of it in a hover or a rest (hard=$hardMode)") {
                rig = orbRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.standMegamanAt(8f)
                val chargeTicks = ArrayList<Int>()
                val spawnTicks = ArrayList<Int>()
                val stateAfterTick = HashMap<Int, String>()
                fun charges() = rig.soundRequests().count { it == SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND }
                fun orbSpawns() = rig.spawnLog.count { it is WilyCapsuleOrb }
                var chargesSoFar = charges()
                var orbSpawnsSoFar = orbSpawns()
                rig.ticksUntil(90f) {
                    val tick = rig.tickIndex - 1
                    stateAfterTick[tick] = rig.phase2State
                    if (charges() > chargesSoFar) chargeTicks.add(tick)
                    if (orbSpawns() > orbSpawnsSoFar) spawnTicks.add(tick)
                    chargesSoFar = charges()
                    orbSpawnsSoFar = orbSpawns()
                    false
                }
                val chargeTicksOfSound = ticksOf(WilyCapsuleCannons.CHARGE_UP_SOUND_DURATION)
                withClue("volleys at $spawnTicks") { spawnTicks.size shouldBeGreaterThan 4 }
                for (spawnTick in spawnTicks) withClue("volley of tick $spawnTick, charges $chargeTicks") {
                    val chargeTick = chargeTicks.last { it < spawnTick }
                    (spawnTick - chargeTick) shouldBeInRange
                        chargeTicksOfSound - TICK_TOLERANCE..chargeTicksOfSound + TICK_TOLERANCE
                    val states = (chargeTick until spawnTick - 1).mapNotNull { stateAfterTick[it] }.toSet()
                    withClue("states in the charge-up: $states") {
                        states.all { it == "HOVER" || it == "REST" } shouldBe true
                    }
                }
            }
        }

        for (hardMode in listOf(false, true)) for (megamanX in listOf(3f, 8f, 13f)) {
            it("fly each volley out of the holes of a capsule at an orb spot (hard=$hardMode, Mega Man at x $megamanX)") {
                rig = orbRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.standMegamanAt(megamanX)
                var logged = rig.spawnLog.size
                val volleyCenters = ArrayList<Vector2>()
                rig.ticksUntil(90f) {
                    var spawnedNow = false
                    for (i in logged until rig.spawnLog.size) if (rig.spawnLog[i] is WilyCapsuleOrb) spawnedNow = true
                    logged = rig.spawnLog.size
                    if (spawnedNow) volleyCenters.add(rig.boss.body.getCenter(Vector2()))
                    false
                }
                withClue("volleys from $volleyCenters") { volleyCenters.size shouldBeGreaterThan 3 }
                for (center in volleyCenters) withClue("volley from $center") {
                    ORB_SPOTS.any { center.dst(it.x * T, it.y * T) < 1.5f } shouldBe true
                }
            }
        }

        it("launch while the capsule is frozen") {
            rig = orbRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanAt(8f)
            val tracked = ArrayList<TrackedOrb>()
            rig.trackOrbs(
                tracked = tracked,
                maxSeconds = 60f
            ) {
                volleys(tracked).any { volley -> volley.all { it.stage == OrbStage.PAUSED } }
            } shouldBe true
            rig.boss.frozen = true
            rig.boss.frozen shouldBe true
            val volley = volleys(tracked).first { volley -> volley.all { it.stage == OrbStage.PAUSED } }
            // The freeze lasts about the pause, so a pause on the capsule's clock would not end in this window
            rig.trackOrbs(
                tracked = tracked,
                maxSeconds = Phase2ConstVals.ORB_PAUSE_DURATION + 0.1f
            ) {
                volley.all { it.stage == OrbStage.LAUNCHED }
            } shouldBe true
        }

        for (stage in listOf(OrbStage.FLYING, OrbStage.PAUSED)) {
            it("pop where they are when phase 2 ends before they launch (orbs ${stage.name.lowercase()})") {
                rig = orbRig()
                rig.toPhase2()
                rig.landPlayers()
                rig.standMegamanAt(8f)
                val tracked = ArrayList<TrackedOrb>()
                rig.trackOrbs(
                    tracked = tracked,
                    maxSeconds = 60f
                ) {
                    volleys(tracked).any { volley -> volley.all { it.stage == stage } }
                } shouldBe true
                val volley = volleys(tracked).first { volley -> volley.all { it.stage == stage } }
                rig.killPhase()
                rig.trackOrbs(
                    tracked = tracked,
                    maxSeconds = 0.1f
                )
                for (orbTrack in volley) withClue("orb of tick ${orbTrack.spawnTick}") {
                    orbTrack.stage shouldBe OrbStage.POPPED
                }
                rig.trackOrbs(
                    tracked = tracked,
                    maxSeconds = 1f
                )
                for (orbTrack in volley) orbTrack.orb.existenceState.liveNow shouldBe false
            }
        }
    }
})
