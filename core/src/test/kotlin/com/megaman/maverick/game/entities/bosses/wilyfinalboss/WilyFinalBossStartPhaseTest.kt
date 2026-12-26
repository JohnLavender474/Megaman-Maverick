package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.decorations.WarningSign
import com.megaman.maverick.game.entities.decorations.WilyFlightArrow
import com.megaman.maverick.game.entities.decorations.WilyShipDebris
import com.megaman.maverick.game.entities.hazards.WilyDeathPlaneLazor
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.hazards.WilyPlaneBody
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class WilyFinalBossStartPhaseTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun rigStartingAt(phase: Int) = WilyFinalBossRig {
        it.put(
            key = WilyFinalBoss.START_PHASE,
            value = phase
        )
    }

    describe("a boss with no start phase") {
        it("starts in phase 1, with the 2 bars of phase 1 and the lazors") {
            rig = WilyFinalBossRig()
            rig.spawnBoss()
            rig.tick()
            rig.boss.healthPhaseGroup shouldBe 0
            rig.boss.healthPhases shouldBe 2
            rig.spawnLog.count { it is WilyDeathPlaneLazor } shouldBe 2
        }

        for (hardMode in listOf(false, true)) for (seed in 1L..4L) {
            it("is ready once the players land, then hovers and attacks (hard=$hardMode, seed=$seed; owner, 2026-12-21)") {
                rig = WilyFinalBossRig(
                    hardMode = hardMode,
                    seed = seed
                )
                rig.spawnBoss()
                rig.ticks(1f)
                rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
                rig.landPlayers()
                rig.ticksUntil(20f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
                rig.ticksUntil(20f) { rig.phase1Changes.any { it.from == "HOVER" } } shouldBe true
            }
        }
    }

    describe("a boss with start phase 2") {
        it("starts in phase 2 as the capsule lands, with its bar and its claws, and no part of phase 1") {
            rig = rigStartingAt(2)
            rig.spawnBoss()
            rig.ticks(0.1f)
            rig.animKey!! shouldContain "phase_2/"
            rig.boss.healthPhaseGroup shouldBe 1
            rig.boss.healthPhases shouldBe 1
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
            rig.boss.body.getCenter(Vector2()) shouldBe Vector2(8f * T, 9.5f * T)
            rig.claws().size shouldBe 2
            rig.spawnLog.filter {
                it is WilyDeathPlaneLazor || it is WilyFlightArrow || it is WilyShipDebris || it is WilyPlaneBody
            } shouldBe emptyList()
        }

        it("is ready only when the players stand on the ground, then runs the phase 2 cycle") {
            rig = rigStartingAt(2)
            rig.spawnBoss()
            rig.ticks(1f)
            rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
            rig.phase2Changes.size shouldBe 0
            rig.landPlayers()
            rig.ticksUntil(0.1f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
            rig.ticksUntil(15f) { rig.phase2Changes.size > 0 } shouldBe true
        }

        it("is ready when a player rests on a ledge with only his body over it, not while he falls past the ledge") {
            rig = rigStartingAt(2)
            rig.spawnBoss()
            val body = rig.players[0].body
            rig.playersOverGround = true
            body.beginStep(1)
            body.translate(
                x = 0f,
                y = -0.1f * T
            )
            body.endStep()
            rig.ticks(1f)
            rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
            body.beginStep(2)
            body.endStep()
            rig.ticksUntil(0.1f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
        }

        it("goes on to phase 3 at its defeat") {
            rig = rigStartingAt(2)
            rig.spawnBoss()
            rig.landPlayers()
            rig.tick()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            rig.boss.healthPhaseGroup shouldBe 2
            rig.boss.defeated shouldBe false
        }
    }

    describe("a boss with start phase 3") {
        it("starts at the first second of the phase 2 to 3 transition, with two harmless fists and no part of phase 1 or 2") {
            rig = rigStartingAt(3)
            rig.spawnBoss()
            rig.landPlayers()
            rig.ticks(0.1f)
            rig.boss.healthPhaseGroup shouldBe 1
            rig.boss.getCurrentHealth() shouldBe 0
            rig.hitWithBullet() shouldBe false
            rig.fists().map { it.state } shouldBe List(2) { WilyMechFistState.STAND_UP }
            rig.claws() shouldBe emptyList()
            rig.spawnLog.filter { it is WilyDeathPlaneLazor || it is WilyFlightArrow || it is WarningSign } shouldBe
                emptyList()
        }

        it("ends the transition with the phase 3 bar and two fists") {
            rig = rigStartingAt(3)
            rig.spawnBoss()
            rig.landPlayers()
            rig.ticksUntil(15f) { rig.boss.healthPhaseGroup == 2 } shouldBe true
            rig.boss.healthPhases shouldBe 1
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
            rig.fists().size shouldBe 2
        }

        it("is ready only when the players stand on the ground, then runs the phase 3 cycle") {
            rig = rigStartingAt(3)
            rig.spawnBoss()
            rig.ticks(1f)
            rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
            rig.spawnLog.count { it is WilyCapsuleOrb } shouldBe 0
            rig.landPlayers()
            rig.ticksUntil(0.1f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
            rig.ticksUntil(45f) { rig.spawnLog.any { it is WilyCapsuleOrb } } shouldBe true
        }

        it("ends the fight at its defeat, with no phase transition") {
            rig = rigStartingAt(3)
            rig.spawnBoss()
            rig.landPlayers()
            rig.ticksUntil(15f) { rig.boss.healthPhaseGroup == 2 } shouldBe true
            rig.killPhase()
            rig.tick()
            rig.boss.defeated shouldBe true
            rig.eventsOf(EventType.BOSS_DEFEATED) shouldBe 1
        }

        it("loses its fists at a level reset, and starts the transition again when the reset spawns it again") {
            rig = rigStartingAt(3)
            rig.spawnBoss()
            rig.landPlayers()
            rig.ticksUntil(15f) { rig.boss.healthPhaseGroup == 2 } shouldBe true
            rig.fists().size shouldBe 2
            rig.levelReset()
            rig.fists() shouldBe emptyList()
            rig.respawnBoss()
            rig.landPlayers()
            rig.ticks(0.1f)
            rig.boss.healthPhaseGroup shouldBe 1
            rig.boss.getCurrentHealth() shouldBe 0
            rig.fists().map { it.state } shouldBe List(2) { WilyMechFistState.STAND_UP }
        }
    }

    describe("a boss with start phase 4") {
        it("fails at spawn: the fight has 3 phases") {
            rig = rigStartingAt(4)
            shouldThrow<IllegalStateException> { rig.spawnBoss() }.message!! shouldContain WilyFinalBoss.START_PHASE
        }
    }

    it("fails at spawn in a room with no ground for its lazors") {
        rig = WilyFinalBossRig(editSpawnProps = { it.remove("lazor_ground_1") })
        shouldThrow<IllegalStateException> { rig.spawnBoss() }.message!! shouldContain "lazor_ground_1"
    }
})
