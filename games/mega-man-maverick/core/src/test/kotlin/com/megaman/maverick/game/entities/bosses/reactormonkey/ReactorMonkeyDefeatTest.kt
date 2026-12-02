package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.maverick.game.engine.entities.EntityExistenceState
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.decorations.ReactorMonkeyDebris
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.items.Item
import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.state.MegaHeartTank
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ReactorMonkeyDefeatTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    afterEach { rig.dispose() }

    describe("the death") {
        it("explodes every live ball: thrown, held and falling in") {
            rig = ReactorMonkeyRig(hardMode = true)
            rig.startFight(phase2 = true)
            rig.random.ints.addLast(1)
            rig.ticksUntil(4f) { rig.ballSpawns().isNotEmpty() } shouldBe true
            rig.untilRelease()
            rig.ticksUntil(2f) { rig.liveBalls().any { it.hidden } } shouldBe true
            val balls = rig.liveBalls()
            balls.size shouldBe 3
            rig.defeat()
            balls.forEach { ball ->
                withClue("ball $ball") {
                    rig.sounds(SoundAsset.EXPLOSION_2_SOUND, ball) shouldBe 1
                    ball.hidden shouldBe false
                }
            }
            rig.ticks(0.45f)
            balls.forEach { it.existenceState shouldBe EntityExistenceState.UNSPAWNED }
        }

        it("plays dying for 0.64 s, then blow_apart for 1.02 s, hides the sprite, and ends 0.6 s later") {
            rig = ReactorMonkeyRig()
            rig.startFight()
            rig.defeat()
            rig.tick()
            rig.animKey shouldBe "dying"
            val dying = rig.secondsWhile(2f) {
                withClue("no blink and no fade in dying") {
                    rig.sprite().hidden shouldBe false
                    rig.sprite().color.a shouldBe 1f
                }
                rig.animKey == "dying"
            }
            dying shouldBe (0.64f plusOrMinus 2f * STEP)
            rig.animKey shouldBe "blow_apart"
            val blowApart = rig.secondsWhile(2f) { !rig.sprite().hidden }
            (dying + blowApart) shouldBe (1.66f plusOrMinus 3f * STEP)
            val start = rig.time - dying - blowApart
            rig.ticksUntil(2f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            (rig.time - start) shouldBe (2.26f plusOrMinus 3f * STEP)
            rig.spawnsOf<Explosion>().size shouldBe 0
        }

        it("starts the blast at blow_apart cell 5: a shake, the 2 sounds and 20 debris pieces, mirrored when he faces right") {
            listOf(false, true).forEach { facingRight ->
                rig = ReactorMonkeyRig()
                if (facingRight) rig.placePlayer(14f)
                rig.startFight()
                rig.defeat()
                val shakes = rig.eventsOf(EventType.SHAKE_CAM)
                val blast = rig.secondsWhile(3f) { rig.spawnsOf<ReactorMonkeyDebris>().isEmpty() }
                blast shouldBe ((0.64f + 0.48f) plusOrMinus 2f * STEP)
                rig.tick()
                rig.eventsOf(EventType.SHAKE_CAM) shouldBe shakes + 1
                rig.sounds(SoundAsset.EXPLOSION_2_SOUND) shouldBe 1
                rig.sounds(SoundAsset.QUAKE_SOUND) shouldBe 2
                val debris = rig.spawnsOf<ReactorMonkeyDebris>()
                debris.size shouldBe 20
                debris.map { it.props.get(ConstKeys.INDEX, Int::class) }.toSet() shouldBe (0 until 20).toSet()
                debris.forEach { it.props.get(ConstKeys.FLIP, Boolean::class) shouldBe facingRight }
                rig.dispose()
            }
            rig = ReactorMonkeyRig()
        }
    }

    describe("the end") {
        it("spawns the Heart Tank of the heart_tank prop at onDestroy when the save does not hold it") {
            rig = ReactorMonkeyRig()
            val props = rig.spawnProps()
            props.put("${ConstKeys.HEART}_${ConstKeys.TANK}", "e")
            rig.startFight(props = props)
            rig.defeat()
            rig.ticksUntil(3f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            val tanks = rig.spawnsOf<Item>().filter { (it.entity as Item).def === MaverickItems.HEART_TANK }
            tanks.size shouldBe 1
            tanks.first().props.get(ConstKeys.VALUE) shouldBe MegaHeartTank.E
        }

        it("spawns no Heart Tank when the save holds it") {
            rig = ReactorMonkeyRig()
            rig.services.gameState.addHeartTank(MegaHeartTank.E)
            val props = rig.spawnProps()
            props.put("${ConstKeys.HEART}_${ConstKeys.TANK}", "e")
            rig.startFight(props = props)
            rig.defeat()
            rig.ticksUntil(3f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.spawnsOf<Item>().size shouldBe 0
        }

        it("leaves no ball in the engine after onDestroy") {
            rig = ReactorMonkeyRig()
            rig.startFight()
            rig.untilRelease()
            rig.ticksUntil(4f) { rig.ballSpawns().size == 2 } shouldBe true
            rig.liveBalls().size shouldBe 2
            rig.boss.destroy()
            rig.tick()
            rig.tick()
            rig.boss.existenceState shouldBe EntityExistenceState.UNSPAWNED
            rig.spawned.filter { it is ReactorMonkeyBall && it.existenceState != EntityExistenceState.UNSPAWNED }
                .size shouldBe 0
        }
    }
})
