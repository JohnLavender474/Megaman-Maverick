package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.locks.isLocked
import com.megaman.maverick.game.entities.special.DrWily
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyFinalBossDefeatEndTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun shouldStartNoScene() {
        rig.boss.existenceState shouldBe EntityExistenceState.UNSPAWNED
        rig.drWilySpawns() shouldBe 0
        rig.eventsOf(EventType.TURN_CONTROLLER_OFF) shouldBe 0
        rig.players.forEach { withClue("player $it") { it.isLocked(MegaLockGroup.DAMAGE) shouldBe false } }
    }

    describe("the end of the phase 3 defeat") {
        it("spawns DrWily once, locks the player and turns the controller off") {
            rig = WilyFinalBossRig()
            rig.toPhase3()
            rig.killPhase()
            rig.boss.defeated shouldBe true
            rig.ticksUntil(4f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            rig.drWilySpawns() shouldBe 1
            rig.eventsOf(EventType.TURN_CONTROLLER_OFF) shouldBe 1
            rig.lockedByWily(rig.players[0]) shouldBe true
        }

        it("spawns no DrWily when the only player died in the same frame as the kill (D1, kept on purpose)") {
            rig = WilyFinalBossRig()
            rig.toPhase3()
            rig.killPhase()
            rig.players[0].existenceState = EntityExistenceState.UNSPAWNED
            rig.ticksUntil(4f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            shouldStartNoScene()
        }
    }

    describe("a LEVEL_RESET destroy") {
        it("during the phase 3 defeat spawns nothing and locks nothing (W1, W3, W4)") {
            rig = WilyFinalBossRig()
            rig.toPhase3()
            rig.killPhase()
            rig.ticks(1f)
            rig.boss.existenceState shouldBe EntityExistenceState.LIVE
            rig.levelReset()
            rig.tick()
            shouldStartNoScene()
        }

        it("in the phase 2 to 3 POST_PAUSE spawns nothing and locks nothing (W2)") {
            rig = WilyFinalBossRig()
            rig.spawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            rig.killPhase()
            withClue("phase 3 starts while the health is still depleted") {
                rig.ticksUntil(10f) { rig.animKey == "phase_3/scared" } shouldBe true
            }
            rig.ticks(0.5f)
            rig.animKey shouldBe "phase_3/scared"
            rig.boss.isHealthDepleted() shouldBe true
            rig.levelReset()
            rig.tick()
            shouldStartNoScene()
        }
    }

    describe("co-op") {
        it("spawns DrWily for the live partner and locks both players") {
            rig = WilyFinalBossRig(playerCount = 2)
            rig.toPhase3()
            rig.killPhase()
            rig.players[1].existenceState = EntityExistenceState.UNSPAWNED
            rig.ticksUntil(4f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            rig.drWilySpawns() shouldBe 1
            rig.players.forEach { withClue("player $it") { rig.lockedByWily(it) shouldBe true } }
        }

        it("keeps the lock on a partner that slot-respawns during the DrWily scene (P1)") {
            rig = WilyFinalBossRig(playerCount = 2)
            rig.toPhase3()
            rig.killPhase()
            rig.players[1].existenceState = EntityExistenceState.UNSPAWNED
            rig.ticksUntil(4f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            rig.spawned.any { it is DrWily && it.existenceState.liveNow } shouldBe true
            rig.slotSpawn(rig.players[1])
            rig.tick()
            rig.players.forEach { withClue("player $it") { rig.lockedByWily(it) shouldBe true } }
        }
    }
})
