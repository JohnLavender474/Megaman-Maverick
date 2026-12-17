package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private const val PELLET_SPEED_PX = Phase1ConstVals.PELLET_SPEED * ConstVals.PPM
private const val FIRE_MARK = 0.15f
private const val TIME_TOLERANCE = 3.5f * STEP
private const val SPREAD_1 = "spread 1"
private const val SPREAD_2 = "spread 2"
private const val VOLLEY_MOUTH = "phase_1/volley_mouth"
private const val LEAD_TICKS = 24

/** One tick of the lazor attack, read after the tick: the glow frame (-1 hidden), its center and the ship key. */
private class GlowRead(val tick: Int, val frame: Int, val center: Vector2, val key: String?)

private class FiredVolley(val tick: Int, val mouth: Vector2, val trajectories: List<Vector2>)

private class VolleyCase(val mode: DifficultyMode, val delay: Float, val volleyTicks: List<Int>)

private val ORDER = listOf(SPREAD_1, SPREAD_2)

private fun WilyFinalBossRig.firedVolleys(): List<FiredVolley> = pelletSpawns
    .groupBy { it.tick }
    .map { (tick, spawns) -> FiredVolley(tick, spawns.first().position, spawns.map { it.trajectory }) }

private fun Vector2.near(other: Vector2) = abs(x - other.x) < 0.01f && abs(y - other.y) < 0.01f

private fun FiredVolley.isSpread(directions: Array<Vector2>): Boolean {
    if (trajectories.size != directions.size) return false
    for (i in 0 until directions.size)
        if (!trajectories[i].near(Vector2(directions[i]).scl(PELLET_SPEED_PX))) return false
    return true
}

private fun FiredVolley.pattern() = when {
    isSpread(Phase1ConstVals.PELLET_SPREAD_1.directions) -> SPREAD_1
    isSpread(Phase1ConstVals.PELLET_SPREAD_2.directions) -> SPREAD_2
    else -> "unknown: $trajectories"
}

class WilyFinalBossPelletVolleysTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun mouthOpen() = rig.animKey!!.contains(VOLLEY_MOUTH)

    fun secondsBetween(fromTick: Int, toTick: Int) = (toTick - fromTick) * STEP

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
            delay = 0.75f,
            volleyTicks = listOf(53, 128, 278, 353, 503, 578, 728, 803)
        ),
        VolleyCase(
            mode = DifficultyMode.HARD,
            delay = 0.5f,
            volleyTicks = listOf(37, 96, 214, 273, 391, 450, 568, 627, 745, 804)
        )
    )

    cases.forEach { case ->
        describe("${case.mode}") {
            it("fires the first volley ${case.delay} s + $FIRE_MARK s after the beams turn on, " +
                "then one per slot of ${case.delay} s + ${Phase1ConstVals.PELLET_VOLLEY_DUR} s, with a rest slot " +
                "after each $SPREAD_2") {
                val onTick = startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                val volleys = rig.firedVolleys()
                volleys.size shouldBeGreaterThan 3
                withClue("first volley") {
                    secondsBetween(onTick, volleys[0].tick) shouldBe (case.delay + FIRE_MARK plusOrMinus TIME_TOLERANCE)
                }
                for (i in 1 until volleys.size) withClue("volley ${i + 1}") {
                    val slots = if (volleys[i - 1].pattern() == SPREAD_2) 2 else 1
                    secondsBetween(volleys[i - 1].tick, volleys[i].tick) shouldBe
                        (slots * (case.delay + Phase1ConstVals.PELLET_VOLLEY_DUR) plusOrMinus slots * TIME_TOLERANCE)
                }
            }

            it("fires each volley of the first lazor attack on the tick it had before the mouth glow") {
                val onTick = startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                rig.firedVolleys().map { it.tick - onTick } shouldBe case.volleyTicks
            }

            it("glows in the mouth and opens the jaw ${WilyVolleyWarmUp.LEAD} s before each volley, with the shot " +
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
                // the attack can end in a warm-up: that glow starts after the last volley and goes with the beams
                val cut = stray.filter { it.tick > volleys.last().tick }.sortedBy { it.tick }
                withClue("glow away from a volley, the rest slots included") {
                    (stray - cut.toSet()).map { it.tick } shouldBe emptyList()
                }
                if (cut.isNotEmpty()) withClue("the warm-up that the end of the attack cuts off") {
                    cut.first().frame shouldBe 0
                    (cut.last().tick - cut.first().tick) shouldBe cut.size - 1
                    cut.last().tick shouldBeInRange (reads.keys.max() - 3)..(reads.keys.max() - 1)
                }
            }

            it("fires the patterns in the order $ORDER, over and over") {
                startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                val patterns = rig.firedVolleys().map { it.pattern() }
                patterns.size shouldBeGreaterThan ORDER.size
                patterns shouldBe List(patterns.size) { ORDER[it % ORDER.size] }
            }

            it("keeps the mouth closed through the rest slot") {
                startFirstLazorAttack(case.mode)
                withClue("both spreads fire") {
                    rig.ticksUntil(6f) { rig.firedVolleys().size == 2 } shouldBe true
                }
                withClue("the mouth of the second spread closes") {
                    rig.ticksUntil(2f) { !mouthOpen() } shouldBe true
                }
                var openedInRest = false
                // the rest slot and the next delay end where the warm-up of the next first spread opens the mouth
                val quiet = 2 * (case.delay + Phase1ConstVals.PELLET_VOLLEY_DUR) - WilyVolleyWarmUp.JAW_DUR - 4 * STEP
                repeat((quiet / STEP).toInt()) {
                    rig.tick()
                    openedInRest = openedInRest || mouthOpen()
                }
                openedInRest shouldBe false
                withClue("the next first spread opens it") {
                    rig.ticksUntil(1f) { mouthOpen() } shouldBe true
                }
            }

            it("starts a new lazor attack after a respawn with the first pattern and the first delay") {
                startFirstLazorAttack(case.mode)
                withClue("the interrupted attack fires one volley") {
                    rig.ticksUntil(3f) { rig.pelletSpawns.size > 0 } shouldBe true
                }
                rig.firedVolleys().map { it.pattern() } shouldBe listOf(SPREAD_1)
                rig.levelReset()
                rig.respawnBoss()
                withClue("the next lazor attack starts") { rig.untilLazorsOn() shouldBe true }
                val onTick = rig.tickIndex - 1
                rig.firedVolleys().size shouldBe 1
                rig.ticksUntil(3f) { rig.firedVolleys().size > 1 } shouldBe true
                val first = rig.firedVolleys()[1]
                first.pattern() shouldBe SPREAD_1
                secondsBetween(onTick, first.tick) shouldBe (case.delay + FIRE_MARK plusOrMinus TIME_TOLERANCE)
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
