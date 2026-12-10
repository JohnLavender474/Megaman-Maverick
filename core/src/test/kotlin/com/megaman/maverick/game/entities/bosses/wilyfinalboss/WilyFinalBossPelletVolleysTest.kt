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
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val PELLET_SPEED_PX = Phase1ConstVals.PELLET_SPEED * ConstVals.PPM
private const val FIRE_MARK = 0.15f
private const val TIME_TOLERANCE = 3.5f * STEP
private const val SPREAD_1 = "spread 1"
private const val SPREAD_2 = "spread 2"
private const val AIMED = "aimed"

private class FiredVolley(val tick: Int, val mouth: Vector2, val trajectories: List<Vector2>)

private class VolleyCase(val mode: DifficultyMode, val delay: Float, val order: List<String>)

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

private fun FiredVolley.isAimedAt(player: Vector2): Boolean {
    val offsets = Phase1ConstVals.PELLET_AIMED_AT_PLAYER.angleOffsetsDeg
    if (trajectories.size != offsets.size) return false
    for (i in 0 until offsets.size) {
        val expected = Vector2(player).sub(mouth).nor().scl(PELLET_SPEED_PX).rotateDeg(offsets[i])
        if (!trajectories[i].near(expected)) return false
    }
    return true
}

private fun FiredVolley.pattern(player: Vector2) = when {
    isSpread(Phase1ConstVals.PELLET_SPREAD_1.directions) -> SPREAD_1
    isSpread(Phase1ConstVals.PELLET_SPREAD_2.directions) -> SPREAD_2
    isAimedAt(player) -> AIMED
    else -> "unknown: $trajectories"
}

class WilyFinalBossPelletVolleysTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun playerCenter() = rig.players[0].body.getCenter(Vector2())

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
        VolleyCase(DifficultyMode.NORMAL, delay = 0.75f, order = listOf(SPREAD_1, SPREAD_2)),
        VolleyCase(DifficultyMode.HARD, delay = 0.5f, order = listOf(SPREAD_1, SPREAD_2, AIMED))
    )

    cases.forEach { case ->
        describe("${case.mode}") {
            it("fires the first volley ${case.delay} s + $FIRE_MARK s after the beams turn on, " +
                "then one each ${case.delay} s + ${Phase1ConstVals.PELLET_VOLLEY_DUR} s (the mouth-open time)") {
                val onTick = startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                val volleys = rig.firedVolleys()
                volleys.size shouldBeGreaterThan 3
                withClue("first volley") {
                    secondsBetween(onTick, volleys[0].tick) shouldBe (case.delay + FIRE_MARK plusOrMinus TIME_TOLERANCE)
                }
                for (i in 1 until volleys.size) withClue("volley ${i + 1}") {
                    secondsBetween(volleys[i - 1].tick, volleys[i].tick) shouldBe
                        (case.delay + Phase1ConstVals.PELLET_VOLLEY_DUR plusOrMinus TIME_TOLERANCE)
                }
            }

            it("fires the patterns in the order ${case.order}, over and over") {
                startFirstLazorAttack(case.mode)
                rig.untilLazorsOff() shouldBe true
                val patterns = rig.firedVolleys().map { it.pattern(playerCenter()) }
                patterns.size shouldBeGreaterThan case.order.size
                patterns shouldBe List(patterns.size) { case.order[it % case.order.size] }
            }

            it("starts a new lazor attack after a respawn with the first pattern and the first delay") {
                startFirstLazorAttack(case.mode)
                withClue("the interrupted attack fires one volley") {
                    rig.ticksUntil(3f) { rig.pelletSpawns.size > 0 } shouldBe true
                }
                rig.firedVolleys().map { it.pattern(playerCenter()) } shouldBe listOf(SPREAD_1)
                rig.levelReset()
                rig.respawnBoss()
                withClue("the next lazor attack starts") { rig.untilLazorsOn() shouldBe true }
                val onTick = rig.tickIndex - 1
                rig.firedVolleys().size shouldBe 1
                rig.ticksUntil(3f) { rig.firedVolleys().size > 1 } shouldBe true
                val first = rig.firedVolleys()[1]
                first.pattern(playerCenter()) shouldBe SPREAD_1
                secondsBetween(onTick, first.tick) shouldBe (case.delay + FIRE_MARK plusOrMinus TIME_TOLERANCE)
            }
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
