package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.ReactorMonkey
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.receiver
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlin.math.sqrt

private const val CATCH_X = MONKEY_X
private const val CATCH_Y = FLOOR + 5f * T + 1.75f * T

internal class Release(val ball: ReactorMonkeyBall, val velocity: Vector2, val center: Vector2, val time: Float)

internal fun ReactorMonkeyRig.untilRelease(maxSeconds: Float = 6f): Release {
    val held = mutableSetOf<ReactorMonkeyBall>()
    var release: Release? = null
    withClue("a ball leaves his hand") {
        ticksUntil(maxSeconds, each = { liveBalls().filter { it.hidden }.forEach { held.add(it) } }) {
            val ball = held.firstOrNull { !it.hidden && it.existenceState.liveNow }
            if (ball != null) release = Release(
                ball, Vector2(ball.body.physics.velocity), ball.body.getCenter(Vector2()), time
            )
            release != null
        } shouldBe true
    }
    return release!!
}

internal fun lobTarget(velocity: Vector2) =
    Vector2(CATCH_X + velocity.x / 1.25f, CATCH_Y + (velocity.y - 6f * T))

class ReactorMonkeyThrowTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    afterEach { rig.dispose() }

    fun throwType(): String {
        val key = rig.nextThrowStart()
        rig.untilStand()
        return key
    }

    describe("the throw deck") {
        it("never gives the same throw type twice in a row, and gives all 3 types") {
            rig = ReactorMonkeyRig()
            rig.startFight()
            val types = (1..14).map { throwType() }
            types.zipWithNext().forEach { (a, b) -> withClue("$types") { (a == b) shouldBe false } }
            types.toSet() shouldBe setOf("tell_lob", "tell_skip", "tell_fake")
        }

        it("chooses Skip only when the player's bottom is at most 3 tiles above his bottom") {
            rig = ReactorMonkeyRig()
            rig.placePlayer(4f, bottomOverFloor = 3.25f)
            rig.startFight()
            val high = (1..10).map { throwType() }
            withClue("$high") { high.contains("tell_skip") shouldBe false }
            rig.random.calls.filter { it.kind == MonkeyRandom.Kind.INT }.forEach { (it.max <= 1f) shouldBe true }

            rig.placePlayer(4f, bottomOverFloor = 3f)
            val last = high.last()
            rig.random.ints.addLast(if (last == "tell_lob") 0 else 1)
            throwType() shouldBe "tell_skip"
        }
    }

    describe("the aims") {
        it("follow a shuffled cycle of LEAD, CURRENT and NEAR: each aim once in each 3 throws, and no WIDE") {
            rig = ReactorMonkeyRig()
            rig.random.shuffleKeepsOrder = true
            rig.playerBody.physics.velocity.x = 2f * T
            rig.startFight()
            rig.random.count(MonkeyRandom.Kind.SHUFFLE) shouldBe 1
            val playerCenter = rig.playerBody.getCenter(Vector2())
            val lead = ReactorMonkeyTuning.NORMAL.leadTime
            repeat(2) { cycle ->
                (if (cycle == 0) listOf(0, 1, 0) else listOf(1, 0, 1)).forEach { rig.random.ints.addLast(it) }
                val targets = (0 until 3).map {
                    val release = rig.untilRelease()
                    rig.untilStand()
                    lobTarget(release.velocity)
                }
                withClue("cycle $cycle LEAD") {
                    targets[0].x shouldBe ((playerCenter.x + 2f * T * lead) plusOrMinus 0.01f * T)
                }
                withClue("cycle $cycle CURRENT") { targets[1].x shouldBe (playerCenter.x plusOrMinus 0.01f * T) }
                rig.random.floatCalls(-1.5f, 1.5f).size shouldBe cycle + 1
                val spread = rig.random.floatCalls(-1.5f, 1.5f).last().value
                withClue("cycle $cycle NEAR") {
                    targets[2].x shouldBe ((playerCenter.x + spread * T) plusOrMinus 0.01f * T)
                }
            }
            rig.random.count(MonkeyRandom.Kind.SHUFFLE) shouldBe 2
        }

        it("aim every lob (Lob and Fake) at the player's center height") {
            rig = ReactorMonkeyRig()
            rig.placePlayer(4f, bottomOverFloor = 2f)
            rig.startFight()
            val playerCenterY = rig.playerBody.getCenter(Vector2()).y
            listOf(0, 1).forEach { rig.random.ints.addLast(it) }
            repeat(2) {
                val release = rig.untilRelease()
                rig.untilStand()
                lobTarget(release.velocity).y shouldBe (playerCenterY plusOrMinus 0.01f * T)
            }
        }
    }

    describe("the tells") {
        beforeEach {
            rig = ReactorMonkeyRig()
            rig.startFight()
        }

        it("a Lob shows tell_lob for 0.28 s, then throw from cell 1, and releases 0.1 s after the throw starts") {
            rig.random.ints.addLast(0)
            rig.nextThrowStart() shouldBe "tell_lob"
            val tell = rig.secondsWhile(1f) { rig.baseKey == "tell_lob" }
            tell shouldBe (0.28f plusOrMinus 2f * STEP)
            rig.baseKey shouldBe "throw"
            rig.animator().currentAnimation!!.getIndex() shouldBe 1
            val start = rig.time
            val release = rig.untilRelease()
            (release.time - start) shouldBe (0.1f plusOrMinus 2f * STEP)
        }

        it("a Skip shows tell_skip for 0.3 s, then skip_release, and releases 0.08 s into it at the art point") {
            rig.random.ints.addLast(1)
            rig.nextThrowStart() shouldBe "tell_skip"
            val tell = rig.secondsWhile(1f) { rig.baseKey == "tell_skip" }
            tell shouldBe (0.3f plusOrMinus 2f * STEP)
            rig.baseKey shouldBe "skip_release"
            val start = rig.time
            val release = rig.untilRelease()
            (release.time - start) shouldBe (0.08f plusOrMinus 2f * STEP)
            val pixel = 10f * T / 160f
            val left = MONKEY_X - 5f * T + 0.5f * T
            release.center.x shouldBe ((left + 34.5f * pixel) plusOrMinus 0.01f * T)
            release.center.y shouldBe ((FLOOR + 32.5f * pixel) plusOrMinus 0.01f * T)
            val skipRelease = rig.secondsWhile(1f) { rig.baseKey == "skip_release" }
            (skipRelease + (release.time - start)) shouldBe (0.22f plusOrMinus 3f * STEP)
        }

        it("a Fake holds tell_fake for a time in the row's range, then throws from cell 1") {
            rig.random.ints.addLast(2)
            rig.random.fractions.addLast(0.5f)
            rig.nextThrowStart() shouldBe "tell_fake"
            val row = ReactorMonkeyTuning.NORMAL
            rig.random.floatCalls(row.fakeHoldMin, row.fakeHoldMax).size shouldBe 1
            val hold = rig.secondsWhile(2f) { rig.baseKey == "tell_fake" }
            hold shouldBe (((row.fakeHoldMin + row.fakeHoldMax) / 2f) plusOrMinus 2f * STEP)
            rig.baseKey shouldBe "throw"
            rig.animator().currentAnimation!!.getIndex() shouldBe 1
        }
    }

    describe("the ball") {
        it("drops in from 8 tiles over his head by default") {
            rig = ReactorMonkeyRig()
            rig.startFight()
            rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
            val spawn = rig.ballSpawns().first().props.get(ConstKeys.POSITION, Vector2::class)!!
            spawn.x shouldBe (MONKEY_X plusOrMinus 0.01f)
            spawn.y shouldBe ((FLOOR + 5f * T + 8f * T) plusOrMinus 0.01f)
        }

        it("drops in from ball_spawn_y over his head") {
            rig = ReactorMonkeyRig()
            val props = rig.spawnProps()
            props.put(ReactorMonkey.BALL_SPAWN_Y_KEY, 6f)
            rig.startFight(props = props)
            rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
            val spawn = rig.ballSpawns().first().props.get(ConstKeys.POSITION, Vector2::class)!!
            spawn.y shouldBe ((FLOOR + 5f * T + 6f * T) plusOrMinus 0.01f)
        }

        listOf(false, true).forEach { phase2 ->
            it("phase 2=$phase2: a Skip hits the floor 2 tiles ahead of his front edge, hops 1.5 tiles to the aim x, " +
                "and explodes at the row's bounce limit") {
                rig = ReactorMonkeyRig()
                rig.random.shuffleKeepsOrder = true
                rig.startFight(phase2 = phase2)
                if (phase2) rig.random.ints.addLast(0)
                rig.random.ints.addLast(1)
                rig.nextThrowStart() shouldBe "tell_skip"
                val release = rig.untilRelease()
                val ball = release.ball
                val floorX = MONKEY_X - 1.75f * T - 2f * T
                rig.ticks(0.3f)
                ball.body.getCenter(Vector2()).x shouldBe (floorX plusOrMinus 0.1f * T)
                ball.body.getY() shouldBe (FLOOR plusOrMinus 0.1f * T)

                val feet = ball.body.fixtures[FixtureType.FEET].first() as Fixture
                val hit = feet.receiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN)!!
                val block = mockk<Block>(relaxed = true)
                hit(block, STEP)
                val gravity = 22.5f * T
                val hopSpeedY = sqrt(2f * gravity * 1.5f * T)
                val hopTime = 2f * hopSpeedY / gravity
                val aimX = rig.playerBody.getCenter(Vector2()).x
                val hopSpeedX = ((floorX - aimX) / hopTime).coerceIn(3f * T, 8f * T)
                ball.body.physics.velocity.y shouldBe (hopSpeedY plusOrMinus 0.01f)
                ball.body.physics.velocity.x shouldBe (-hopSpeedX plusOrMinus 0.01f)
                (hopSpeedY * hopSpeedY / (2f * gravity)) shouldBe (1.5f * T plusOrMinus 0.01f)

                val limit = if (phase2) ReactorMonkeyTuning.NORMAL_PHASE_2.skipBounces
                else ReactorMonkeyTuning.NORMAL.skipBounces
                limit shouldBe if (phase2) 5 else 4
                repeat(limit - 2) { hit(block, STEP) }
                rig.sounds(SoundAsset.EXPLOSION_2_SOUND, ball) shouldBe 0
                hit(block, STEP)
                rig.sounds(SoundAsset.EXPLOSION_2_SOUND, ball) shouldBe 1
            }
        }
    }
})
