package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val STEAM_LEFT = "steam_left"
private const val STEAM_RIGHT = "steam_right"

class ReactorMonkeyPhase2Test : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    afterEach { rig.dispose() }

    fun steamShows() = !rig.sprite(STEAM_LEFT).hidden && !rig.sprite(STEAM_RIGHT).hidden

    describe("the Mad Beat") {
        beforeEach {
            rig = ReactorMonkeyRig()
            rig.startFight()
        }

        it("waits for the throw in progress, and no new ball spawns in the pose") {
            rig.random.ints.addLast(2)
            rig.random.fractions.addLast(1f)
            rig.nextThrowStart() shouldBe "tell_fake"
            repeat(15) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.boss.healthPhase shouldBe 2
            rig.tick()
            rig.baseKey shouldBe "tell_fake"
            rig.ticksUntil(2f) { rig.baseKey != "tell_fake" } shouldBe true
            rig.baseKey shouldBe "throw"
            val keys = mutableSetOf<String?>()
            rig.ticksUntil(2f, each = { keys.add(rig.baseKey) }) { rig.baseKey == "chest_beat" } shouldBe true
            (keys - setOf("throw", "stand")) shouldBe emptySet()
            rig.ballSpawns().size shouldBe 1
            rig.ticksUntil(3f) { rig.animKey == "mad_stand" } shouldBe true
            rig.ballSpawns().size shouldBe 1
        }

        it("plays chest_beat with CHEST_BEAT_PASSES passes (1.82 s) and 2 shakes per pass, then the mad strips") {
            repeat(15) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.ticksUntil(1f) { rig.baseKey == "chest_beat" } shouldBe true
            val shakesBefore = rig.eventsOf(EventType.SHAKE_CAM)
            val pose = rig.secondsWhile(4f) { rig.baseKey == "chest_beat" }
            pose shouldBe (1.82f plusOrMinus 2f * STEP)
            (rig.eventsOf(EventType.SHAKE_CAM) - shakesBefore) shouldBe 2 * 3
            rig.baseKey shouldBe "stand"
            rig.animKey!!.startsWith("mad_") shouldBe true
        }

        it("can be hurt in the pose") {
            repeat(15) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.ticksUntil(1f) { rig.baseKey == "chest_beat" } shouldBe true
            rig.ticks(0.6f)
            rig.baseKey shouldBe "chest_beat"
            val bullet = rig.bullet()
            rig.boss.canBeDamagedBy(bullet) shouldBe true
            val health = rig.boss.getCurrentHealth()
            rig.boss.takeDamageFrom(bullet) shouldBe true
            rig.boss.getCurrentHealth() shouldBe health - 2
        }

        it("shows the steam jet at the last beat cell, then a jet and a puff each 0.8 s, at the ear points") {
            repeat(15) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.ticksUntil(1f) { rig.baseKey == "chest_beat" } shouldBe true
            rig.ticks(1.6f)
            steamShows() shouldBe false
            rig.ticksUntil(1f) { steamShows() } shouldBe true
            rig.baseKey shouldBe "chest_beat"
            rig.sprite(STEAM_LEFT).width shouldBe (1f * T plusOrMinus 0.01f)
            rig.ticksUntil(1f) { rig.animKey == "mad_stand" } shouldBe true
            rig.ticks(0.2f)
            steamShows() shouldBe true
            rig.sprite(STEAM_LEFT).width shouldBe (2f * T plusOrMinus 0.01f)
            (rig.sprite(STEAM_LEFT).x < rig.sprite(STEAM_RIGHT).x) shouldBe true
            val hidden = rig.secondsWhile(1f) { steamShows() }
            (hidden > 0f) shouldBe true
            val gap = rig.secondsWhile(1f) { !steamShows() && rig.animKey == "mad_stand" }
            gap shouldBe (0.17f plusOrMinus 3f * STEP)
        }

        it("hides the steam in strips with no ear points") {
            rig.toPhase2()
            rig.random.ints.addLast(0)
            rig.random.ints.addLast(0)
            rig.nextThrowStart() shouldBe "tell_lob"
            rig.animKey shouldBe "mad_tell_lob"
            var steamOnInTell = false
            rig.secondsWhile(1f) {
                val inTell = rig.animKey == "mad_tell_lob"
                if (inTell) {
                    withClue("steam in ${rig.animKey}") { steamShows() shouldBe false }
                    val steam = rig.boss.getComponent(AnimationsComponent::class)!!.getAnimator(STEAM_LEFT) as Animator
                    if (steam.currentKey != null) steamOnInTell = true
                }
                inTell
            }
            withClue("the steam cycle runs in the tell, so the hide comes from the strip") { steamOnInTell shouldBe true }
        }

        it("hides the steam when he is defeated") {
            rig.toPhase2()
            rig.ticksUntil(1f) { steamShows() } shouldBe true
            rig.defeat()
            rig.tick()
            steamShows() shouldBe false
        }

        it("gives the mad ball only to balls spawned after the pose starts") {
            rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
            rig.untilStand()
            rig.toPhase2()
            rig.ticksUntil(4f) { rig.ballSpawns().size >= 2 } shouldBe true
            rig.ballSpawns()[0].props.get(ConstKeys.RED, Boolean::class) shouldBe false
            rig.ballSpawns()[1].props.get(ConstKeys.RED, Boolean::class) shouldBe true
        }
    }

    describe("the Two-Ball Juggle") {
        listOf(false to 2, true to 3).forEach { (hardMode, count) ->
            it("hard=$hardMode: $count balls drop 0.4 s apart and he throws them at LEAD, CURRENT, NEAR with no tell") {
                rig = ReactorMonkeyRig(hardMode = hardMode)
                rig.random.shuffleKeepsOrder = true
                rig.playerBody.physics.velocity.x = 2f * T
                rig.startFight(phase2 = true)
                val shuffles = rig.random.count(MonkeyRandom.Kind.SHUFFLE)
                rig.random.ints.addLast(1)
                rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
                val intsAtStart = rig.random.count(MonkeyRandom.Kind.INT)
                val targets = (0 until count).map { lobTarget(rig.untilRelease().velocity) }
                val spawns = rig.ballSpawns()
                spawns.size shouldBe count
                for (i in 1 until count) (spawns[i].time - spawns[i - 1].time) shouldBe (0.4f plusOrMinus 2f * STEP)
                val center = rig.playerBody.getCenter(Vector2())
                val lead = ReactorMonkeyTuning.of(hardMode, 2).leadTime
                targets[0].x shouldBe ((center.x + 2f * T * lead) plusOrMinus 0.01f * T)
                targets[1].x shouldBe (center.x plusOrMinus 0.01f * T)
                if (count == 3) {
                    val spread = rig.random.floatCalls(-1.5f, 1.5f).last().value
                    targets[2].x shouldBe ((center.x + spread * T) plusOrMinus 0.01f * T)
                }
                withClue("no throw-type pick and no aim shuffle in the juggle") {
                    rig.random.count(MonkeyRandom.Kind.INT) shouldBe intsAtStart
                    rig.random.count(MonkeyRandom.Kind.SHUFFLE) shouldBe shuffles
                }
            }
        }

        it("juggle throws use the full throw strip (no tell), and the next single throw keeps the deck and the aim cycle") {
            rig = ReactorMonkeyRig()
            rig.random.shuffleKeepsOrder = true
            rig.startFight(phase2 = true)
            rig.random.ints.addLast(1)
            val keys = mutableSetOf<String?>()
            rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
            rig.ticks(1.6f) { keys.add(rig.baseKey) }
            rig.ballSpawns().size shouldBe 2
            rig.liveBalls().none { it.hidden } shouldBe true
            (keys - setOf("throw", "stand")) shouldBe emptySet()
            keys.contains("throw") shouldBe true
            rig.random.ints.addLast(0)
            rig.random.ints.addLast(0)
            rig.nextThrowStart() shouldBe "tell_lob"
            val target = lobTarget(rig.untilRelease().velocity)
            withClue("the first single throw takes the first aim of the cycle (LEAD = CURRENT for a still player)") {
                target.x shouldBe (rig.playerBody.getCenter(Vector2()).x plusOrMinus 0.01f * T)
            }
            rig.random.floatCalls(-1.5f, 1.5f).size shouldBe 0
        }
    }

    describe("the move choice") {
        it("in phase 2 never gives the same move twice in a row") {
            rig = ReactorMonkeyRig()
            rig.startFight(phase2 = true)
            val moves = mutableListOf<Int>()
            var seen = 0
            repeat(8) {
                rig.ticksUntil(6f) { rig.ballSpawns().size > seen } shouldBe true
                val first = rig.ballSpawns()[seen].time
                rig.ticks(0.5f)
                val balls = rig.ballSpawns().count { it.time >= first }
                moves.add(balls)
                seen += balls
            }
            moves.zipWithNext().forEach { (a, b) -> withClue("$moves") { (a == b) shouldBe false } }
        }

        it("in phase 1 every move is a single throw") {
            rig = ReactorMonkeyRig()
            rig.startFight()
            repeat(6) {
                rig.nextThrowStart()
                rig.untilStand()
            }
            val times = rig.ballSpawns().map { it.time }
            times.size shouldBe 6
            times.zipWithNext().forEach { (a, b) -> ((b - a) > 1f) shouldBe true }
        }

        it("a juggle ball that leaves the engine before the catch does not stop the fight") {
            rig = ReactorMonkeyRig()
            rig.startFight(phase2 = true)
            rig.random.ints.addLast(1)
            rig.ticksUntil(4f) { rig.ballSpawns().size == 2 } shouldBe true
            val second = rig.ballSpawns()[1].entity as ReactorMonkeyBall
            second.destroy()
            rig.ticksUntil(4f) { rig.liveBalls().none { it.hidden } && rig.baseKey == "stand" } shouldBe true
            rig.ticksUntil(4f) { rig.ballSpawns().size == 3 } shouldBe true
            rig.nextThrowStart()
        }
    }
})
