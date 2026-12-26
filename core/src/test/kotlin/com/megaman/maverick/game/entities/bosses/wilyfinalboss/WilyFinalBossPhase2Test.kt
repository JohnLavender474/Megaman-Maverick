package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleScissor
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private const val TICK_TOLERANCE = 3
private const val RUN_SECONDS = 150f
private const val RELEASE_EVERY = 60

private val ROOM = GameRectangle(
    x = 0f,
    y = 0f,
    width = 16f * T,
    height = 14f * T
)

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

/** One tick of a phase 2 run, read after the tick. */
private class Phase2Sample(val tick: Int, val state: String, val animKey: String?)

/** What one long run of phase 2 left: copies of the rig's logs, read after the rig is gone. */
private class Phase2Run(
    val changes: List<Phase2Change>,
    val samples: List<Phase2Sample>,
    val sounds: List<Any>,
    val startTick: Int,
    val volleyTicks: List<Int>
) {
    /** Each card the pattern dealt, in order: the attack after a PREPARE, or REST. */
    val cards: List<String>
        get() = changes.filter { it.from == "PREPARE" || it.to == "REST" }.map { it.to }
}

private fun runPhase2(hardMode: Boolean): Phase2Run {
    val rig = WilyFinalBossRig(hardMode = hardMode)
    try {
        rig.toPhase2()
        rig.landPlayers()
        val startTick = rig.tickIndex
        val samples = ArrayList<Phase2Sample>()
        val volleyTicks = ArrayList<Int>()
        var logged = rig.spawnLog.size
        var elapsed = 0f
        var count = 0
        while (elapsed < RUN_SECONDS) {
            rig.tick()
            samples.add(Phase2Sample(
                tick = rig.tickIndex - 1,
                state = rig.phase2State,
                animKey = rig.animKey
            ))
            for (i in logged until rig.spawnLog.size) if (rig.spawnLog[i] is WilyCapsuleOrb) {
                if (volleyTicks.lastOrNull() != rig.tickIndex - 1) volleyTicks.add(rig.tickIndex - 1)
            }
            logged = rig.spawnLog.size
            if (++count % RELEASE_EVERY == 0) rig.releaseShots()
            elapsed += STEP
        }
        return Phase2Run(
            changes = rig.phase2Changes.toList(),
            samples = samples,
            sounds = rig.soundRequests(),
            startTick = startTick,
            volleyTicks = volleyTicks
        )
    } finally {
        rig.dispose()
    }
}

private fun isAtStation(center: Vector2): Boolean {
    for (station in 0 until WilyCapsuleStations.COUNT) {
        val position = WilyCapsuleStations.position(
            station = station,
            room = ROOM,
            out = Vector2()
        )
        if (abs(center.x - position.x) < 0.01f &&
            abs(center.y - position.y) <= WilyCapsuleHullMotion.BOB_AMPLITUDE + 0.01f
        ) return true
    }
    return false
}

class WilyFinalBossPhase2Test : DescribeSpec({

    val normal by lazy { runPhase2(hardMode = false) }
    val hard by lazy { runPhase2(hardMode = true) }

    describe("attack pattern") {
        it("deals every attack, LUNGE too, and the rest card") {
            for (run in listOf(normal, hard)) {
                run.cards shouldContainAll listOf("LUNGE", "PIN", "DIVE", "CHARGE", "SLINGSHOT", "REST")
            }
        }

        it("deals only the probe's cards at full health: no walk, no collapse, no chained attacks") {
            for (run in listOf(normal, hard)) {
                run.cards shouldNotContain "WALK"
                run.cards shouldNotContain "COLLAPSE"
                for (change in run.changes) if (change.to == "PREPARE") withClue("PREPARE at ${change.tick}") {
                    change.from shouldBe "HOVER"
                }
            }
        }

        it("follows the probe's round: a claw attack, a body attack, a rest; the claws alternate a lunge and a pin") {
            val round = WilyCapsuleHealthStage.PROBE.round
            for (run in listOf(normal, hard)) {
                val cards = run.cards
                val claws = ArrayList<String>()
                for (i in cards.indices) withClue("card $i of $cards") {
                    val slot = when (cards[i]) {
                        "LUNGE", "PIN" -> WilyCapsuleSlot.CLAW
                        "REST" -> WilyCapsuleSlot.CLOSE
                        else -> WilyCapsuleSlot.BODY
                    }
                    slot shouldBe round[i % round.size]
                    if (slot == WilyCapsuleSlot.CLAW) claws.add(cards[i])
                }
                claws.first() shouldBe "LUNGE"
                for (i in 1 until claws.size) claws[i] shouldNotBe claws[i - 1]
            }
        }

        it("goes back to a hover after each attack and each rest") {
            for (run in listOf(normal, hard)) for (change in run.changes) {
                if (change.from != "HOVER" && change.from != "PREPARE") withClue("${change.from} at ${change.tick}") {
                    change.to shouldBe "HOVER"
                }
            }
        }
    }

    describe("station hops") {
        it("starts each tell and each rest from a station") {
            for (run in listOf(normal, hard)) for (change in run.changes) {
                if (change.from != "HOVER") continue
                withClue("${change.to} at ${change.tick}, hull at ${change.bossCenter}") {
                    isAtStation(change.bossCenter) shouldBe true
                }
            }
        }

        it("hovers for a lean, a hop and a settle, shorter in hard mode, past a volley hover's volley") {
            fun hoverTicks(run: Phase2Run): List<Int> {
                val starts = run.changes.filter { it.to == "HOVER" }.map { it.tick }
                return starts.mapNotNull { start ->
                    run.changes.firstOrNull { it.from == "HOVER" && it.tick > start }?.let { end ->
                        val volley = run.volleyTicks.lastOrNull { it in start until end.tick }
                        end.tick - (volley ?: start)
                    }
                }
            }
            normal.volleyTicks.isEmpty() shouldBe false
            val normalTicks = ticksOf(
                Phase2ConstVals.HOP_LEAN_DURATION + Phase2ConstVals.HOP_DURATION + Phase2ConstVals.SETTLE_DURATION
            )
            val hardTicks = ticksOf(
                Phase2ConstVals.HOP_LEAN_DURATION + Phase2ConstVals.HOP_DURATION_HARD +
                    Phase2ConstVals.SETTLE_DURATION_HARD
            )
            hardTicks shouldBeInRange (1 until normalTicks)
            for (ticks in hoverTicks(normal)) ticks shouldBeInRange normalTicks - TICK_TOLERANCE..normalTicks + TICK_TOLERANCE
            for (ticks in hoverTicks(hard)) ticks shouldBeInRange hardTicks - TICK_TOLERANCE..hardTicks + TICK_TOLERANCE
        }

        it("rests for the rest duration, shorter in hard mode") {
            fun restTicks(run: Phase2Run) = run.changes.filter { it.from == "REST" }.map { end ->
                end.tick - run.changes.last { it.to == "REST" && it.tick < end.tick }.tick
            }
            val normalTicks = ticksOf(WilyCapsuleHealthStage.PROBE.restDuration(hardMode = false))
            val hardTicks = ticksOf(WilyCapsuleHealthStage.PROBE.restDuration(hardMode = true))
            hardTicks shouldBeInRange (1 until normalTicks)
            restTicks(normal).isEmpty() shouldBe false
            for (ticks in restTicks(normal)) ticks shouldBeInRange normalTicks - TICK_TOLERANCE..normalTicks + TICK_TOLERANCE
            for (ticks in restTicks(hard)) ticks shouldBeInRange hardTicks - TICK_TOLERANCE..hardTicks + TICK_TOLERANCE
        }
    }

    describe("tells") {
        it("shows the face of the coming attack during its tell, and plays its sound") {
            for (run in listOf(normal, hard)) for (change in run.changes) {
                if (change.from != "PREPARE") continue
                val card = WilyCapsuleCard.valueOf(change.to)
                val sample = run.samples.last { it.tick < change.tick - 1 }
                withClue("${change.to} at ${change.tick}") {
                    sample.state shouldBe "PREPARE"
                    sample.animKey shouldBe "phase_2/${WilyCapsuleTells.face(card)}"
                    run.sounds shouldContain WilyCapsuleTells.sound(card)!!
                }
            }
        }

        it("raises both claws before a dive") {
            for (run in listOf(normal, hard)) for (change in run.changes) {
                if (change.from != "PREPARE" || change.to != "DIVE") continue
                withClue("dive at ${change.tick}") {
                    change.leftTip.y - change.leftAnchor.y shouldBeGreaterThan T
                    change.rightTip.y - change.rightAnchor.y shouldBeGreaterThan T
                }
            }
        }

        it("pulls back the claw on Mega Man's side before a lunge or a pin; the other one hangs") {
            for (run in listOf(normal, hard)) for (change in run.changes) {
                if (change.from != "PREPARE" || (change.to != "LUNGE" && change.to != "PIN")) continue
                withClue("${change.to} at ${change.tick}") {
                    change.leftTip.y - change.leftAnchor.y shouldBeGreaterThan -0.25f * T
                    change.rightTip.y - change.rightAnchor.y shouldBeLessThan -0.25f * T
                }
            }
        }

        it("plays the hop sound at each hop") {
            normal.sounds shouldContain SoundAsset.CAPSULE_HOP_SOUND
        }
    }

    describe("stuck claw") {
        lateinit var rig: WilyFinalBossRig

        beforeEach {
            rig = WilyFinalBossRig(seed = 2L)
            rig.toPhase2()
            rig.landPlayers()
        }

        afterEach { rig.dispose() }

        fun untilStuck(): WilyCapsuleTentacle {
            var stuck: WilyCapsuleTentacle? = null
            rig.ticksUntil(120f) {
                stuck = rig.claws().firstOrNull { it.stuckInFloor }
                stuck != null
            } shouldBe true
            return stuck!!
        }

        it("sticks a claw that stabs the floor next to a grounded Mega Man for the stick time") {
            val claw = untilStuck()
            val floorY = rig.players[0].body.getY()
            claw.getTarget(Vector2())!!.y shouldBeLessThan floorY + T
            val stuckTicks = (0 until 240).takeWhile {
                rig.tick()
                claw.stuckInFloor
            }.count() + 1
            stuckTicks shouldBeInRange ticksOf(WilyCapsuleTentacle.STICK_DURATION) - TICK_TOLERANCE..
                ticksOf(WilyCapsuleTentacle.STICK_DURATION) + TICK_TOLERANCE
        }

        it("clangs in the floor and pulls the hull down toward the claw, then lets it rise again") {
            val claw = untilStuck()
            rig.tick()
            rig.soundRequests() shouldContain SoundAsset.CAPSULE_CLAW_STICK_SOUND
            val stuckY = rig.boss.body.getCenter(Vector2()).y
            rig.ticks(0.4f)
            stuckY - rig.boss.body.getCenter(Vector2()).y shouldBeGreaterThan 1.5f * T
            rig.ticksUntil(2f) { !claw.stuckInFloor } shouldBe true
            rig.ticksUntil(0.5f) { rig.phase2State !in listOf("PIN", "LUNGE") }
            abs(stuckY - rig.boss.body.getCenter(Vector2()).y) shouldBeLessThanOrEqual
                WilyCapsuleHullMotion.BOB_AMPLITUDE * 2f + 0.01f
        }

        it("shows dust at the impact and sparks while stuck") {
            val claw = untilStuck()
            val scissor = rig.scissors().first { it.owner === claw }
            fun shown(key: String): Boolean {
                val sprites = scissor.getComponent(SpritesComponent::class)!!
                sprites.preProcess(0f)
                return !sprites.sprites[key].hidden
            }
            shown(WilyCapsuleTentacleScissor.DUST) shouldBe true
            shown(WilyCapsuleTentacleScissor.SPARK) shouldBe true
            rig.ticks(0.5f)
            shown(WilyCapsuleTentacleScissor.DUST) shouldBe false
            shown(WilyCapsuleTentacleScissor.SPARK) shouldBe true
            rig.ticks(WilyCapsuleTentacle.STICK_DURATION)
            shown(WilyCapsuleTentacleScissor.SPARK) shouldBe false
        }

        it("frees a stuck claw at once when Mega Man is hit") {
            val claw = untilStuck()
            rig.players[0].startDamage()
            rig.tick()
            claw.stuckInFloor shouldBe false
        }

        it("does not stick a claw when Mega Man is in the air") {
            rig.players.forEach {
                it.body.setBodySense(
                    bodySense = BodySense.FEET_ON_GROUND,
                    value = false
                )
            }
            rig.ticksUntil(60f) { rig.claws().any { it.stuckInFloor } } shouldBe false
        }
    }

    describe("gloat") {
        lateinit var rig: WilyFinalBossRig

        beforeEach {
            rig = WilyFinalBossRig()
            rig.toPhase2()
        }

        afterEach { rig.dispose() }

        it("stops the capsule and laughs for the gloat time after Mega Man is hit, then goes on") {
            val hoverStart = rig.tickIndex
            rig.ticks(0.1f)
            rig.phase2State shouldBe "HOVER"
            rig.players[0].startDamage()
            rig.tick()
            val held = rig.boss.body.getCenter(Vector2())
            repeat(ticksOf(Phase2ConstVals.GLOAT_DURATION) - 2) {
                rig.tick()
                withClue("tick $it") {
                    rig.boss.body.getCenter(Vector2()) shouldBe held
                    rig.animKey shouldBe "phase_2/laugh"
                    rig.phase2State shouldBe "HOVER"
                }
            }
            rig.ticksUntil(10f) { rig.phase2State != "HOVER" } shouldBe true
            val hoverTicks = rig.tickIndex - hoverStart
            val expected = ticksOf(
                Phase2ConstVals.HOP_LEAN_DURATION + Phase2ConstVals.HOP_DURATION + Phase2ConstVals.SETTLE_DURATION +
                    Phase2ConstVals.GLOAT_DURATION
            )
            hoverTicks shouldBeInRange expected - TICK_TOLERANCE..expected + TICK_TOLERANCE
        }

        it("gloats shorter in hard mode") {
            Phase2ConstVals.GLOAT_DURATION_HARD shouldBeLessThan Phase2ConstVals.GLOAT_DURATION
            Phase2ConstVals.GLOAT_DURATION_HARD shouldBeGreaterThan 0f
        }
    }
})
