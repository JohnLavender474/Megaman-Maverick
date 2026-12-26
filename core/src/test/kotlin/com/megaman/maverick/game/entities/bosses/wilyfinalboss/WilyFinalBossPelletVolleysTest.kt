package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyPlasmaPellet
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private const val PELLET_SPEED_PX = WilyPlasmaPellet.SPEED * ConstVals.PPM
private const val TICK_TOLERANCE = 2
private const val VOLLEY_MOUTH = "phase_1/volley_mouth"
private const val LEAD_TICKS = 36

/** One tick of the lazor attack, read after the tick: the glow frame (-1 hidden), its center and the ship key. */
private class GlowRead(val tick: Int, val frame: Int, val center: Vector2, val key: String?)

private class FiredVolley(val tick: Int, val mouth: Vector2, val trajectories: List<Vector2>)

private class VolleyCase(val mode: DifficultyMode, val volleys: Array<WilyLazorVolley>)

private fun WilyFinalBossRig.firedVolleys(): List<FiredVolley> = pelletSpawns
    .groupBy { it.tick }
    .map { (tick, spawns) ->
        FiredVolley(
            tick = tick,
            mouth = spawns.first().position,
            trajectories = spawns.map { it.trajectory }
        )
    }

private fun Vector2.near(other: Vector2) = abs(x - other.x) < 0.01f && abs(y - other.y) < 0.01f

private fun FiredVolley.isSpread(directions: Array<Vector2>): Boolean {
    if (trajectories.size != directions.size) return false
    for (i in 0 until directions.size)
        if (!trajectories[i].near(Vector2(directions[i]).scl(PELLET_SPEED_PX))) return false
    return true
}

private fun FiredVolley.isOf(volley: WilyLazorVolley) =
    isSpread((volley.pattern as WilyPlasmaVolleyPattern.Spread).directions)

/** The first tick of the attack, counted from the one that turns the beams on, whose sway has reached [degrees]. */
private fun swayTick(degrees: Float) =
    MathUtils.ceil(degrees * MathUtils.degreesToRadians / (Phase1ConstVals.LAZOR_ANGULAR_SPEEDS[0] * STEP)) - 1

class WilyFinalBossPelletVolleysTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    /** Spawns Wily in [mode] and ticks until his first lazor attack turns the beams on; returns that tick. */
    fun startFirstLazorAttack(mode: DifficultyMode): Int {
        rig.services.gameState.setDifficultyMode(mode)
        rig.landPlayers()
        rig.spawnBoss()
        withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
        return rig.tickIndex - 1
    }

    val cases = listOf(
        VolleyCase(
            mode = DifficultyMode.NORMAL,
            volleys = Phase1ConstVals.LAZOR_VOLLEYS
        ),
        VolleyCase(
            mode = DifficultyMode.HARD,
            volleys = Phase1ConstVals.LAZOR_VOLLEYS_HARD
        )
    )

    cases.forEach { case ->
        describe("${case.mode}") {
            it("fires each volley of the attack once, in order, as the sway reaches its angle") {
                val onTick = startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                val fired = rig.firedVolleys()
                fired.size shouldBe case.volleys.size
                fired.forEachIndexed { i, volley ->
                    withClue("volley ${i + 1}") {
                        volley.isOf(case.volleys[i]) shouldBe true
                        val expected = swayTick(case.volleys[i].swayDegrees)
                        (volley.tick - onTick) shouldBeInRange (expected - TICK_TOLERANCE)..(expected + TICK_TOLERANCE)
                    }
                }
            }

            it("glows in the mouth and opens the jaw ${WilyVolleyWarmUp.SHIP_LEAD} s before each volley, with the shot " +
                "frame as it fires, and glows nowhere else") {
                startFirstLazorAttack(case.mode)
                val reads = mutableMapOf<Int, GlowRead>()
                while (rig.lazorsOn) {
                    rig.tick()
                    val frame = rig.mouthGlowFrame()
                    reads[rig.tickIndex - 1] = GlowRead(
                        tick = rig.tickIndex - 1,
                        frame = frame,
                        center = rig.mouthGlowCenter(),
                        key = rig.animKey
                    )
                }
                val volleys = rig.firedVolleys()
                volleys.size shouldBeGreaterThan 3
                volleys.forEach { volley ->
                    withClue("volley at tick ${volley.tick}") {
                        val shot = reads[volley.tick]!!
                        shot.frame shouldBe WilyVolleyWarmUp.SHOT_FRAME
                        shot.center.near(volley.mouth) shouldBe true
                        shot.key shouldBe VOLLEY_MOUTH
                        var start = volley.tick
                        while (reads[start - 1]?.let { it.frame >= 0 } == true) start--
                        (volley.tick - start) shouldBeInRange (LEAD_TICKS - 1)..(LEAD_TICKS + 1)
                        reads[start]!!.frame shouldBe 0
                        reads[start]!!.key shouldBe VOLLEY_MOUTH
                        reads[start - 1]!!.key shouldNotBe VOLLEY_MOUTH
                    }
                }
                val stray = reads.values.filter { read ->
                    read.frame >= 0 && volleys.none { read.tick in (it.tick - LEAD_TICKS - 1)..(it.tick + 6) }
                }
                withClue("glow away from a volley") { stray.map { it.tick } shouldBe emptyList() }
            }

            it("starts a new lazor attack after a respawn at the first volley and the first angle") {
                startFirstLazorAttack(case.mode)
                withClue("the interrupted attack fires one volley") {
                    rig.ticksUntil(3f) { rig.pelletSpawns.size > 0 } shouldBe true
                }
                rig.levelReset()
                rig.respawnBoss()
                withClue("the next lazor attack starts") { rig.untilLazorsOn() shouldBe true }
                val onTick = rig.tickIndex - 1
                rig.firedVolleys().size shouldBe 1
                rig.ticksUntil(3f) { rig.firedVolleys().size > 1 } shouldBe true
                val first = rig.firedVolleys()[1]
                first.isOf(case.volleys[0]) shouldBe true
                val expected = swayTick(case.volleys[0].swayDegrees)
                (first.tick - onTick) shouldBeInRange (expected - TICK_TOLERANCE)..(expected + TICK_TOLERANCE)
            }
        }
    }

    describe("the mouth glow") {
        it("hides while the boss is frozen in a warm-up") {
            startFirstLazorAttack(DifficultyMode.NORMAL)
            withClue("a warm-up starts") { rig.ticksUntil(3f) { rig.mouthGlowFrame() >= 0 } shouldBe true }
            rig.boss.frozen = true
            rig.tick()
            rig.mouthGlowFrame() shouldBe -1
        }
    }

    describe("outside the lazor attack") {
        it("fires no volley before the beams turn on, nor after they turn off") {
            startFirstLazorAttack(DifficultyMode.NORMAL)
            withClue("before the beams turn on, the start pause included") { rig.pelletSpawns.size shouldBe 0 }
            rig.untilLazorsOff() shouldBe true
            val fired = rig.pelletSpawns.size
            fired shouldBeGreaterThan 0
            rig.ticksUntil(10f) { rig.lazorsOn }
            withClue("after the beams turn off") { rig.pelletSpawns.size shouldBe fired }
        }
    }
})
