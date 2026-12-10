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
private const val OPEN_MOUTH_KEY = "phase_1/open_mouth"

private fun Float.isWholeNesPx() = abs(this / NES_PX - Math.round(this / NES_PX)) < 0.001f

/** What the test reads after one tick: the drawn offset of the ship sprite and the body center. */
private class TickRead(
    val tick: Int,
    val drawnOffsetY: Float,
    val bodyCenter: Vector2,
    val animKey: String?,
    val flipX: Boolean
)

class WilyFinalBossShipMotionTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun tickAndRead(): TickRead {
        rig.tick()
        val offset = rig.drawnShipOffsetY()
        return TickRead(
            rig.tickIndex - 1, offset, rig.boss.body.getCenter(Vector2()), rig.animKey, rig.shipSprite.isFlipX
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

    describe("lazor attack") {
        it("spawns each pellet at the drawn mouth, then recoils the drawn ship up") {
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
                val next = byTick[tick + 1] ?: return@forEach
                withClue("recoil after the volley at tick $tick") {
                    next.drawnOffsetY - at.drawnOffsetY shouldBe
                        (Phase1ConstVals.PELLET_RECOIL_NES_PX * NES_PX plusOrMinus PX_TOLERANCE)
                }
            }
        }

        it("keeps the beam tops on the drawn ship during a recoil") {
            spawnAndLand()
            withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
            withClue("a volley fires") { rig.ticksUntil(5f) { rig.pelletSpawns.size > 0 } shouldBe true }
            val read = tickAndRead()
            withClue("the drawn ship is up by the recoil") {
                read.drawnOffsetY shouldBe (Phase1ConstVals.PELLET_RECOIL_NES_PX * NES_PX plusOrMinus PX_TOLERANCE)
            }
            val lazors = rig.spawned.filterIsInstance<WilyDeathPlaneLazor>().filter { it.existenceState.liveNow }
            lazors.size shouldBe 2
            lazors.forEach { lazor ->
                lazor.body.getMaxY() shouldBe
                    (read.bodyCenter.y - 2f * ConstVals.PPM + read.drawnOffsetY plusOrMinus PX_TOLERANCE)
            }
        }

        it("banks with the tilt frame, flipped by the swing direction, when the swing is fast and the mouth closed") {
            spawnAndLand()
            withClue("the first lazor attack starts") { rig.untilLazorsOn() shouldBe true }
            var lastX = rig.boss.body.getCenter(Vector2()).x
            var tilts = 0
            var hovers = 0
            var openMouths = 0
            while (rig.lazorsOn) {
                val read = tickAndRead()
                val dx = read.bodyCenter.x - lastX
                lastX = read.bodyCenter.x
                val volley = rig.pelletSpawns.any { it.tick == read.tick }
                if (volley) withClue("mouth open wins at tick ${read.tick}") { read.animKey shouldBe OPEN_MOUTH_KEY }
                when (read.animKey) {
                    TILT_KEY -> {
                        tilts++
                        withClue("tilt at tick ${read.tick}, dx $dx") {
                            (abs(dx) > 0f) shouldBe true
                            read.flipX shouldBe (dx > 0f)
                        }
                    }

                    HOVER_KEY -> hovers++
                    OPEN_MOUTH_KEY -> openMouths++
                }
            }
            tilts shouldBeGreaterThan 0
            hovers shouldBeGreaterThan 0
            openMouths shouldBeGreaterThan 0
        }
    }

    describe("missiles") {
        it("spawn at the drawn missile holes while the ship bobs, and kick the ship away from the shot") {
            spawnAndLand()
            val reads = mutableMapOf<Int, TickRead>()
            fun offRestVolley() = rig.missileSpawns.any { spawn ->
                val read = reads[spawn.tick]
                read != null && read.drawnOffsetY != 0f && reads.containsKey(spawn.tick + 1)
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
                val firedDown = abs(holeY + 2f * ConstVals.PPM) < PX_TOLERANCE
                val firedUp = abs(holeY + 1.5f * ConstVals.PPM) < PX_TOLERANCE
                withClue("missile at tick ${spawn.tick}, hole y $holeY") { (firedDown || firedUp) shouldBe true }
                val next = reads[spawn.tick + 1] ?: return@forEach
                val kick = next.drawnOffsetY - read.drawnOffsetY
                withClue("kick $kick after the missile at tick ${spawn.tick}") {
                    (if (firedUp) kick < 0f else kick > 0f) shouldBe true
                }
            }
        }
    }
})
