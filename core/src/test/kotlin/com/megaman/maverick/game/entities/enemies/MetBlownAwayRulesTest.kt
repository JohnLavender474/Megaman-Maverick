package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.weather.StormPhase
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith

private val ROCK = floatArrayOf(6f, 1f, 2f, 3f)
private val BLOWN_KEYS = setOf("BlownCry", "Blown", "SnowBlownCry", "SnowBlown")

class MetBlownAwayRulesTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun fullGustRoom(vararg solids: FloatArray) {
        room = EnemyStormRoom(solids = listOf(STORM_FLOOR, *solids))
        room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
    }

    fun met(x: Float, vararg extra: Pair<String, Any>) = room.rig.met(x, 1f, Met.RUNNING_ALLOWED to false, *extra)

    fun keysFor(met: Met, seconds: Float, check: (String) -> Unit = {}): List<String> {
        val keys = ArrayList<String>()
        val end = room.time + seconds
        while (room.time < end) {
            room.frame()
            check(met.key())
            keys.add(met.key())
        }
        return keys
    }

    fun shouldNotBeBlown(met: Met, seconds: Float) = keysFor(met, seconds) { key ->
        withClue("at x ${met.tiles().x}") { (key in BLOWN_KEYS) shouldBe false }
    }

    describe("the gust blows away a plain Met") {

        it("only at the full push: not in the telegraph and not in the ramp of the gust") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_TELEGRAPH_START - 0.1f)
            val met = met(10f)
            val telegraphKeys = HashSet<String>()
            room.framesUntil(2f) {
                telegraphKeys.add(met.key())
                room.zone.phase == StormPhase.GUST
            }
            telegraphKeys shouldNotContain "BlownCry"

            val gustStart = room.time
            room.framesUntil(1f) { met.key() == "BlownCry" }
            withClue("the push is full 0.3 s into the gust") { (room.time - gustStart) shouldBe (0.3f plusOrMinus 0.04f) }
        }

        it("that thaws in the gust, not while it is frozen") {
            fullGustRoom()
            val met = met(10f)
            met.frozen = true
            val frozenKeys = keysFor(met, 1.9f)
            frozenKeys.forEach { it shouldBe "frozen" }

            room.framesUntil(0.3f) { met.key() != "frozen" }
            room.framesUntil(0.2f) { met.key() == "BlownCry" }
        }

        it("once its stun ends, not while it is stunned") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_GUST_START - 0.1f, 14f, ConstKeys.GUST to 5f)
            val met = met(10f)
            room.frame()
            room.rig.stun(met, full = true)
            room.framesUntil(0.5f) { room.zone.phase == StormPhase.GUST }

            shouldNotBeBlown(met, 0.45f)
            met.key() shouldBe "Stunned"
            room.framesUntil(3f) { met.key() in BLOWN_KEYS }
        }
        it("that runs with run_only into the wind: its run slows to a halt, then it cries and lifts off") {
            room = EnemyStormRoom()
            val met = room.rig.met(10f, 1f, Met.RUN_ONLY to true, ConstKeys.RIGHT to true)
            room.framesUntil(1f) { met.key() == "Run" }
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)

            val speeds = ArrayList<Float>()
            room.framesUntil(2f) {
                val blown = met.key() == "BlownCry"
                if (!blown) {
                    withClue("frame ${speeds.size}") { met.key() shouldBe "Run" }
                    speeds.add(met.body.physics.velocity.x / MET_PPM)
                }
                blown
            }

            met.key() shouldBe "BlownCry"
            speeds.first() shouldBe (8f plusOrMinus 0.5f)
            for (i in 1 until speeds.size) withClue("frame $i") {
                (speeds[i - 1] - speeds[i]) shouldBeGreaterThan -0.001f
                (speeds[i - 1] - speeds[i]) shouldBeLessThan 16f * MET_DELTA + 0.001f
            }
            withClue("halted on the frame before the blow") { speeds.last() shouldBe 0f }
            withClue("the halt takes the time of the slowdown") {
                speeds.count { it > 0f } * MET_DELTA shouldBeGreaterThan 0.4f
            }
            room.framesUntil(1f) { met.key() == "Blown" }
            met.key() shouldBe "Blown"
            room.frame()
            room.rig.helmets().size shouldBe 1
        }

        it("pressed against a block on its downwind side") {
            fullGustRoom(ROCK)
            val met = met(8.5f)

            room.framesUntil(2f) { met.key() == "BlownCry" }
            met.key() shouldBe "BlownCry"
            met.body.getX() / MET_PPM shouldBe (8f plusOrMinus 0.05f)
        }
    }

    describe("the gust does not blow away") {

        it("a Met in the lee of a rock") {
            fullGustRoom(ROCK)
            val met = met(3.5f)
            val x = met.tiles().x

            shouldNotBeBlown(met, 2f)
            met.tiles().x shouldBe (x plusOrMinus 0.01f)
        }

        it("a Snow Met") {
            fullGustRoom()
            val met = met(10f, ConstKeys.TYPE to "Snow")

            shouldNotBeBlown(met, 2f).forEach { it shouldStartWith "Snow" }
            withClue("carried by the gust") { met.tiles().x shouldBeLessThan 5f }
        }
    }
})
