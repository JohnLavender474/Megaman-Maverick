package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals
import com.megaman.maverick.game.entities.hazards.WilyDeathPlaneLazor
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import kotlin.math.abs

private const val NES_PX = ConstVals.GAME_PX_PER_NES_PX
private const val BOB_MAX = WilyShipMotion.BOB_AMPLITUDE_NES_PX * NES_PX
private const val PX_TOLERANCE = 0.01f
private const val HOVER_KEY = "phase_1/hover"
private const val TILT_KEY = "phase_1/tilt"
private const val VOLLEY_MOUTH_KEY = "phase_1/volley_mouth"
private val SWING_KEYS = setOf(HOVER_KEY, VOLLEY_MOUTH_KEY)

private fun Float.isWholeNesPx() = abs(this / NES_PX - Math.round(this / NES_PX)) < 0.001f

/** What the test reads after one tick: the drawn offset of the ship sprite and the body center. */
private class TickRead(
    val tick: Int,
    val drawnOffsetY: Float,
    val bodyCenter: Vector2,
    val animKey: String?
)

class WilyFinalBossShipMotionTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun tickAndRead(): TickRead {
        rig.tick()
        val offset = rig.drawnShipOffsetY()
        return TickRead(
            tick = rig.tickIndex - 1,
            drawnOffsetY = offset,
            bodyCenter = rig.boss.body.getCenter(Vector2()),
            animKey = rig.animKey
        )
    }

    fun spawnAndLand() {
        rig.landPlayers()
        rig.spawnBoss()
    }

    describe("hover bob") {
        it("draws the ship bobbing in whole NES px while hovering, and holds it still while frozen") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == HOVER_KEY } shouldBe true }
            val hovering = List(24) { tickAndRead() }
            hovering.forEach { read ->
                withClue("hover offset ${read.drawnOffsetY} at tick ${read.tick}") {
                    read.animKey shouldBe HOVER_KEY
                    read.drawnOffsetY.isWholeNesPx() shouldBe true
                    abs(read.drawnOffsetY) shouldBeLessThanOrEqual BOB_MAX + PX_TOLERANCE
                }
            }
            withClue("the ship bobs") { hovering.map { it.drawnOffsetY }.toSet().size shouldBeGreaterThanOrEqual 2 }

            val beforeFreeze = hovering.last().drawnOffsetY
            rig.boss.frozen = true
            val frozen = List(30) { tickAndRead() }
            frozen.forEach { read ->
                withClue("frozen offset at tick ${read.tick}") {
                    read.animKey!! shouldEndWith "_frozen"
                    read.drawnOffsetY shouldBe (beforeFreeze plusOrMinus PX_TOLERANCE)
                }
            }
        }
    }

    describe("in the boss health fill") {
        it("bobs the drawn ship and flickers the flames while the boss is held") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == HOVER_KEY } shouldBe true }
            rig.bossHeld = true
            val offsets = mutableSetOf<Float>()
            val flameFrames = mutableSetOf<Int?>()
            repeat(90) {
                val read = tickAndRead()
                withClue("the logic holds the hover at tick ${read.tick}") { rig.phase1State shouldBe "HOVER" }
                offsets.add(read.drawnOffsetY)
                flameFrames.add(rig.leftFlameFrame)
            }
            withClue("the ship bobs: $offsets") { offsets.size shouldBeGreaterThanOrEqual 2 }
            withClue("the flames flicker: $flameFrames") { flameFrames.filterNotNull().toSet().size shouldBe 2 }
        }

        it("holds the bob still while the held boss is frozen") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == HOVER_KEY } shouldBe true }
            rig.ticks(0.5f)
            rig.bossHeld = true
            rig.boss.frozen = true
            val before = tickAndRead().drawnOffsetY
            repeat(90) {
                val read = tickAndRead()
                withClue("frozen offset at tick ${read.tick}") { read.drawnOffsetY shouldBe (before plusOrMinus PX_TOLERANCE) }
            }
        }
    }

    describe("lazor attack") {
        // The ship has no recoil since play-test round 4 (owner): a volley does not move the drawn ship.
        it("spawns each pellet at the drawn mouth, and the drawn ship keeps its bob at each volley") {
            spawnAndLand()
            withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
            val reads = mutableListOf<TickRead>()
            while (rig.lazorsOn && reads.size < 60 * 20) reads.add(tickAndRead())
            val byTick = reads.associateBy { it.tick }

            val volleyTicks = rig.pelletSpawns.map { it.tick }.distinct()
            volleyTicks.size shouldBeGreaterThan 2
            rig.pelletSpawns.forEach { spawn ->
                val read = byTick[spawn.tick]!!
                withClue("pellet at tick ${spawn.tick}") {
                    spawn.position.y shouldBe
                        (read.bodyCenter.y - 1.75f * ConstVals.PPM + read.drawnOffsetY plusOrMinus PX_TOLERANCE)
                }
            }
            volleyTicks.forEach { tick ->
                val at = byTick[tick]!!
                withClue("no recoil at the volley at tick $tick") {
                    at.drawnOffsetY.isWholeNesPx() shouldBe true
                    abs(at.drawnOffsetY) shouldBeLessThanOrEqual BOB_MAX + PX_TOLERANCE
                }
            }
        }

        // The ship does not bob during the lazor attack (bobsIn), so the drawn offset is 0 here.
        it("keeps the beam tops on the drawn ship") {
            spawnAndLand()
            withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
            withClue("a volley fires") { rig.ticksUntil(5f) { rig.pelletSpawns.size > 0 } shouldBe true }
            val read = tickAndRead()
            val lazors = rig.spawned.filterIsInstance<WilyDeathPlaneLazor>().filter { it.existenceState.liveNow }
            lazors.size shouldBe 2
            lazors.forEach { lazor ->
                lazor.body.getMaxY() shouldBe
                    (read.bodyCenter.y - 2f * ConstVals.PPM + read.drawnOffsetY plusOrMinus PX_TOLERANCE)
            }
        }

        it("never banks during the swing: the key is hover or volley_mouth, and volley_mouth at each volley") {
            spawnAndLand()
            withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
            val keys = mutableListOf<String?>()
            while (rig.lazorsOn) {
                val read = tickAndRead()
                keys.add(read.animKey)
                withClue("key at tick ${read.tick}") { (read.animKey in SWING_KEYS) shouldBe true }
                val volley = rig.pelletSpawns.any { it.tick == read.tick }
                if (volley) withClue("volley at tick ${read.tick}") { read.animKey shouldBe VOLLEY_MOUTH_KEY }
            }
            withClue("the swing never draws $TILT_KEY") { keys.contains(TILT_KEY) shouldBe false }
            keys.count { it == HOVER_KEY } shouldBeGreaterThan 0
            keys.count { it == VOLLEY_MOUTH_KEY } shouldBeGreaterThan 0
        }
    }

    describe("missiles") {
        it("spawn at the drawn missile holes while the ship bobs, up or down alike") {
            spawnAndLand()
            val reads = mutableMapOf<Int, TickRead>()
            fun offRestVolley() = rig.missileSpawns.any { spawn ->
                val read = reads[spawn.tick]
                read != null && read.drawnOffsetY != 0f
            }

            var elapsed = 0f
            while (elapsed < 240f && !offRestVolley()) {
                val read = tickAndRead()
                reads[read.tick] = read
                elapsed += STEP
            }
            withClue("a missile volley while the drawn ship is off its rest place") { offRestVolley() shouldBe true }

            rig.missileSpawns.forEach { spawn ->
                val read = reads[spawn.tick]!!
                val holeY = spawn.position.y - read.drawnOffsetY - read.bodyCenter.y
                withClue("missile at tick ${spawn.tick}, hole y $holeY") {
                    holeY shouldBe (Phase1ConstVals.MISSILE_SPAWN_OFFSET_Y * ConstVals.PPM plusOrMinus PX_TOLERANCE)
                }
            }
        }
    }
})
