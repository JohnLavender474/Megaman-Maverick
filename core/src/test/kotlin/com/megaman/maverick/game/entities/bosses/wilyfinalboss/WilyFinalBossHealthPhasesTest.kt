package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.events.EventType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyFinalBossHealthPhasesTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun shouldBeAt(group: Int, phase: Int, phases: Int, health: Int) {
        rig.boss.healthPhaseGroup shouldBe group
        rig.boss.healthPhase shouldBe phase
        rig.boss.healthPhases shouldBe phases
        rig.boss.getCurrentHealth() shouldBe health
    }

    describe("phase 1") {
        it("has 2 health phases and takes 2 damage from a bullet") {
            rig.spawnBoss()
            shouldBeAt(
                group = 0,
                phase = 1,
                phases = 2,
                health = 30
            )
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe 28
        }

        it("rolls over into health phase 2 with full health, with no phase transition") {
            rig.spawnBoss()
            repeat(14) { rig.hitWithBullet() shouldBe true }
            shouldBeAt(
                group = 0,
                phase = 1,
                phases = 2,
                health = 2
            )
            rig.hitWithBullet() shouldBe true
            shouldBeAt(
                group = 0,
                phase = 2,
                phases = 2,
                health = 30
            )
            rig.tick()
            rig.boss.getCurrentHealth() shouldBe 30
            rig.boss.defeated shouldBe false
            rig.eventsOf(EventType.BOSS_DEFEATED) shouldBe 0
        }
    }

    describe("phase 2") {
        it("starts at health phase 1 of 1 with full health after phase 1 health phase 2 ends") {
            rig.spawnBoss()
            repeat(30) { rig.hitWithBullet() shouldBe true }
            rig.boss.healthPhase shouldBe 2
            rig.boss.getCurrentHealth() shouldBe 0
            rig.ticks(0.5f)
            shouldBeAt(
                group = 0,
                phase = 2,
                phases = 2,
                health = 0
            )
            rig.untilPhaseStarts() shouldBe true
            shouldBeAt(
                group = 1,
                phase = 1,
                phases = 1,
                health = 30
            )
        }

        it("starts at health phase 1 of 1 after a kill in phase 1 health phase 1 that skips the roll-over") {
            rig.spawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            shouldBeAt(
                group = 1,
                phase = 1,
                phases = 1,
                health = 30
            )
        }

        it("takes 1 damage from a bullet") {
            rig.spawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe 29
        }
    }

    describe("phase 3") {
        it("starts at health phase 1 of 1 with full health, and takes 1 damage with the jaw plate open") {
            rig.toPhase3()
            shouldBeAt(
                group = 2,
                phase = 1,
                phases = 1,
                health = 30
            )
            rig.landPlayers()
            rig.ticksUntil(45f) { rig.jawPlateFrame() == WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME } shouldBe true
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe 29
        }
    }
})
