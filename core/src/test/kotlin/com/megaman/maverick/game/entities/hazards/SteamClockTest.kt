package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.state.BossComponent
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.state.MapObjectComponent
import com.megaman.maverick.game.entities.state.TagsComponent
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk

class SteamClockTest : DescribeSpec({

    lateinit var services: MegaServices
    lateinit var clock: SteamClock

    fun advanceTo(cycleTime: Float) {
        val delta = (cycleTime - clock.time + SteamClock.CYCLE_DUR) % SteamClock.CYCLE_DUR
        clock.update(delta)
    }

    beforeEach {
        services = testServices()
        clock = SteamClock.join(services)
    }

    describe("join and leave") {
        it("puts one clock in the session updatables and gives it back to each user") {
            SteamClock.join(services) shouldBeSameInstanceAs clock
            services.updatables.get(SteamClock.KEY) shouldBeSameInstanceAs clock
        }

        it("removes the clock when the last user leaves") {
            SteamClock.join(services)
            clock.leave()
            services.updatables.get(SteamClock.KEY) shouldBeSameInstanceAs clock
            clock.leave()
            services.updatables.containsKey(SteamClock.KEY) shouldBe false
        }

        it("starts again at the start time when a user joins an idle clock") {
            clock.update(1f)
            clock.leave()
            val next = SteamClock.join(services)
            next.time shouldBe SteamClock.START_TIME
        }

        it("does not restart the cycle when a second user joins") {
            clock.update(1f)
            val timeBefore = clock.time
            SteamClock.join(services)
            clock.time shouldBe timeBefore
        }

        it("throws on a leave without a join") {
            clock.leave()
            shouldThrow<IllegalStateException> { clock.leave() }
        }

        it("throws when another updatable holds the key") {
            val other = testServices()
            other.updatables.put(SteamClock.KEY, Updatable { })
            shouldThrow<IllegalStateException> { SteamClock.join(other) }
        }
    }

    describe("the cycle") {
        it("lasts 3.4 s, as the old PipePuff cycle: 1.5 s of rest and 3 puffs of 0.3 s, 0.5 s apart") {
            SteamClock.CYCLE_DUR shouldBe (3.4f plusOrMinus 0.0001f)
            SteamClock.PUFFS_START shouldBe (1.5f plusOrMinus 0.0001f)
        }

        it("gives the first puff 0.5 s after the first join") {
            clock.update(0.49f)
            clock.puffing shouldBe false
            clock.update(0.02f)
            clock.puffing shouldBe true
        }

        it("puffs 3 times and rests between the puffs") {
            val expected = listOf(
                1.4f to false, 1.6f to true, 2.0f to false, 2.4f to true,
                2.7f to false, 3.2f to true, 0.5f to false
            )
            for ((time, puffing) in expected) {
                advanceTo(time)
                clock.puffing shouldBe puffing
            }
        }

        it("turns the valve once, just before each set of puffs") {
            val expected = listOf(0.5f to 0, 1.2f to 1, 1.3f to 2, 1.45f to 0, 1.6f to 0, 2.4f to 0, 3.2f to 0)
            for ((time, frame) in expected) {
                advanceTo(time)
                clock.valveFrame shouldBe frame
            }
        }
    }

    describe("update") {
        it("stops while the game is paused") {
            services.clock.paused = true
            clock.update(1f)
            clock.time shouldBe SteamClock.START_TIME
        }

        it("stops during a room transition") {
            services.levelState.roomTransition = true
            clock.update(1f)
            clock.time shouldBe SteamClock.START_TIME
        }
    }

    describe("in a boss room") {
        lateinit var bossComponent: BossComponent
        val bosses = ArrayList<AbstractBoss>()

        fun enterRoom(event: String?) {
            val room = RectangleMapObject()
            if (event != null) room.properties.put(ConstKeys.EVENT, event)
            services.levelState.currentRoomSupplier = { room }
        }

        fun spawnBoss(phase: BossPhase) {
            bossComponent = BossComponent().also { it.phase = phase }
            val boss = mockk<AbstractBoss>(relaxed = true).also {
                every { it.getType() } returns EntityType.BOSS
                every { it.bossComponent } returns bossComponent
                every { it.getComponent(MapObjectComponent::class) } returns null
                every { it.getComponent(TagsComponent::class) } returns TagsComponent("TestBoss")
            }
            MegaGameEntities.add(boss)
            bosses.add(boss)
        }

        afterEach {
            bosses.forEach { MegaGameEntities.remove(it) }
            bosses.clear()
        }

        it("holds at the start of the cycle during the transition into the room") {
            clock.update(0.3f)
            enterRoom(ConstKeys.BOSS)
            services.levelState.roomTransition = true
            clock.update(1f)
            clock.time shouldBe 0f
        }

        it("holds at the start of the cycle while the boss is not ready, and while its intro runs") {
            enterRoom(ConstKeys.BOSS)
            spawnBoss(BossPhase.ENTRANCE)
            clock.update(1f)
            clock.time shouldBe 0f
            clock.puffing shouldBe false
            bossComponent.phase = BossPhase.INTRO
            clock.update(1f)
            clock.time shouldBe 0f
        }

        it("gives the first puff a full rest after the fight starts") {
            enterRoom(ConstKeys.BOSS)
            spawnBoss(BossPhase.ENTRANCE)
            clock.update(1f)
            bossComponent.phase = BossPhase.FIGHT
            clock.update(SteamClock.PUFFS_START - 0.01f)
            clock.puffing shouldBe false
            clock.update(0.02f)
            clock.puffing shouldBe true
        }

        it("runs as usual in a room with no boss event") {
            enterRoom(null)
            spawnBoss(BossPhase.ENTRANCE)
            clock.update(0.2f)
            clock.time shouldBe (SteamClock.START_TIME + 0.2f plusOrMinus 0.0001f)
        }

        it("runs once the boss is gone") {
            enterRoom(ConstKeys.BOSS)
            clock.update(0.2f)
            clock.time shouldBe (SteamClock.START_TIME + 0.2f plusOrMinus 0.0001f)
        }
    }
})
