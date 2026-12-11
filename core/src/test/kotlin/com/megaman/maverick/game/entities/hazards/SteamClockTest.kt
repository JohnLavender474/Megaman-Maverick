package com.megaman.maverick.game.entities.hazards

import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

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
})
