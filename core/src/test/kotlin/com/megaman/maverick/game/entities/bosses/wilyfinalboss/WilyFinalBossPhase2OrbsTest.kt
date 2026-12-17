package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val TICK_TOLERANCE = 2

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

private enum class OrbStage { SPAWNED, FLYING, PAUSED, LAUNCHED, POPPED, GONE }

/** One cannon orb of the run: the ticks of its arrival at its pause point and of its launch, and its pause states. */
private class TrackedOrb(val orb: BigAssMaverickRobotOrb, val spawnTick: Int) {
    var stage = OrbStage.SPAWNED
    var pausedTick = -1
    var launchedTick = -1
    val launchVelocity = Vector2()
    val aimAtLaunch = Vector2()
    val statesInPause = HashSet<String>()
}

private fun orbRig(hardMode: Boolean = false) = WilyFinalBossRig(
    hardMode = hardMode,
    stepsCannonOrbs = true,
    editSpawnProps = { it.put("low_sway_target_y", RectangleMapObject(7.5f * T, 3.5f * T, T, T)) }
)

private fun WilyFinalBossRig.standMegamanAt(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(BodySense.FEET_ON_GROUND, true)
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
        if (entity is BigAssMaverickRobotOrb && tracked.none { it.orb === entity })
            tracked.add(TrackedOrb(entity, tickIndex))
    }
    for (orbTrack in tracked) {
        val orb = orbTrack.orb
        if (orbTrack.stage == OrbStage.LAUNCHED || orbTrack.stage == OrbStage.POPPED || orbTrack.stage == OrbStage.GONE)
            continue
        if (orb.hit) {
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

/** The orbs of one volley: the two orbs spawned in the same tick. */
private fun volleys(tracked: List<TrackedOrb>) = tracked.groupBy { it.spawnTick }.values.filter { it.size == 2 }

class WilyFinalBossPhase2OrbsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    describe("cannon orbs") {
        for (hardMode in listOf(false, true)) {
            it("launch a volley a pause after both orbs arrive, whatever the capsule does (hard=$hardMode)") {
                rig = orbRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.standMegamanAt(8f)
                val tracked = ArrayList<TrackedOrb>()
                val runSeconds = 90f
                rig.trackOrbs(tracked, runSeconds)
                val endTick = rig.tickIndex
                val pauseTicks = ticksOf(Phase2ConstVals.ORB_PAUSE_DURATION)
                val launchSpeed = if (hardMode) Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED_HARD
                else Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED
                val volleys = volleys(tracked).filter { volley -> volley.all { it.stage != OrbStage.SPAWNED } }
                volleys.shouldNotBeEmpty()
                var pausedOutsideHoverAndRest = false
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
                    if (volley.any { orbTrack -> orbTrack.statesInPause.any { it != "HOVER" && it != "REST" } })
                        pausedOutsideHoverAndRest = true
                }
                withClue("no volley paused through a tell, an attack or a collapse") {
                    pausedOutsideHoverAndRest shouldBe true
                }
            }
        }

        it("launch while the capsule is frozen") {
            rig = orbRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanAt(8f)
            val tracked = ArrayList<TrackedOrb>()
            rig.trackOrbs(tracked, 60f) {
                volleys(tracked).any { volley -> volley.all { it.stage == OrbStage.PAUSED } }
            } shouldBe true
            rig.boss.frozen = true
            rig.boss.frozen shouldBe true
            val volley = volleys(tracked).first { volley -> volley.all { it.stage == OrbStage.PAUSED } }
            // The freeze lasts about the pause, so a pause on the capsule's clock would not end in this window
            rig.trackOrbs(tracked, Phase2ConstVals.ORB_PAUSE_DURATION + 0.1f) {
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
                rig.trackOrbs(tracked, 60f) {
                    volleys(tracked).any { volley -> volley.all { it.stage == stage } }
                } shouldBe true
                val volley = volleys(tracked).first { volley -> volley.all { it.stage == stage } }
                rig.killPhase()
                rig.trackOrbs(tracked, 0.1f)
                for (orbTrack in volley) withClue("orb of tick ${orbTrack.spawnTick}") {
                    orbTrack.stage shouldBe OrbStage.POPPED
                }
                rig.trackOrbs(tracked, 1f)
                for (orbTrack in volley) orbTrack.orb.existenceState.liveNow shouldBe false
            }
        }
    }
})
