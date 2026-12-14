package com.megaman.maverick.game.events

import com.badlogic.gdx.utils.ObjectSet
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class EventTypeNamesTest : DescribeSpec({

    fun read(listed: String): Set<Any> {
        val out = ObjectSet<Any>()
        readEventTypes(listed, "Valve (id=7, off_events)", out)
        return out.toSet()
    }

    describe("readEventTypes") {
        it("reads one name in any case") {
            read("Boss_Defeated") shouldBe setOf(EventType.BOSS_DEFEATED)
        }

        it("reads a comma-separated list with spaces") {
            read("boss_defeated, level_reset ,player_ready") shouldBe
                setOf(EventType.BOSS_DEFEATED, EventType.LEVEL_RESET, EventType.PLAYER_READY)
        }

        it("skips blank entries") {
            read("") shouldBe emptySet()
            read("boss_defeated,,") shouldBe setOf(EventType.BOSS_DEFEATED)
        }

        it("keeps what the set already holds") {
            val out = ObjectSet<Any>()
            out.add(EventType.GAME_PAUSE)
            readEventTypes("level_reset", "owner", out)
            out.toSet() shouldBe setOf(EventType.GAME_PAUSE, EventType.LEVEL_RESET)
        }

        it("names the owner and the bad name when a name is unknown") {
            val error = shouldThrow<IllegalArgumentException> { read("boss_defeated,boss_defeatd") }
            error.message!! shouldContain "Valve (id=7, off_events)"
            error.message!! shouldContain "'boss_defeatd'"
        }
    }
})
