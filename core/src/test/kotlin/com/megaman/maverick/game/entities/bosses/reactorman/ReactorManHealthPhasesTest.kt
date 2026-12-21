package com.megaman.maverick.game.entities.bosses.reactorman

import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class ReactorManHealthPhasesTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach {
        rig = ReactorManRig()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    describe("the health phases") {
        it("has 2 phases") {
            rig.boss.healthPhases shouldBe 2
            rig.boss.healthPhase shouldBe 1
        }

        it("rolls the bar over at 0 in phase 1, and is defeated only at 0 in phase 2") {
            rig.boss.takeDamageFrom(rig.bullet())
            val damage = ConstVals.MAX_HEALTH - rig.boss.getCurrentHealth()
            damage shouldBeGreaterThan 0

            while (rig.boss.getCurrentHealth() - damage > 0) rig.boss.takeDamageFrom(rig.bullet())
            rig.boss.healthPhase shouldBe 1
            val before = rig.boss.getCurrentHealth()

            rig.boss.takeDamageFrom(rig.bullet())
            rig.checkPoints()
            rig.boss.healthPhase shouldBe 2
            rig.boss.getCurrentHealth() shouldBe maxOf(ConstVals.MAX_HEALTH + before - damage, 1)
            rig.boss.defeated shouldBe false

            while (rig.boss.getCurrentHealth() - damage > 0) {
                rig.boss.takeDamageFrom(rig.bullet())
                rig.checkPoints()
                rig.boss.defeated shouldBe false
            }
            rig.boss.healthPhase shouldBe 2

            rig.boss.takeDamageFrom(rig.bullet())
            rig.checkPoints()
            rig.boss.getCurrentHealth() shouldBe 0
            rig.boss.healthPhase shouldBe 2
            rig.boss.defeated shouldBe true
        }
    }
})
