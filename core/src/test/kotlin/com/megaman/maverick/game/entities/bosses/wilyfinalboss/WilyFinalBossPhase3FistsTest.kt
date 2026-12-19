package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe

private const val REPLACE_DELAY = 6f

class WilyFinalBossPhase3FistsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun IBodyEntity.fixtureActive(type: FixtureType): Boolean {
        var active = false
        body.forEachFixture { if (it.getType() == type && it.isActive()) active = true }
        return active
    }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.fistOn(side: WilyMechSide) = fists().singleOrNull { it.side == side }

    /** Shoots the right fist until it is destroyed; returns the hits it took. */
    fun WilyFinalBossRig.destroyRightFist(): Int {
        val fist = fistOn(WilyMechSide.RIGHT)!!
        var hits = 0
        val destroyed = ticksUntil(10f) {
            if (fist.existenceState.liveNow && hitFistWithBullet(fist)) hits++
            !fist.existenceState.liveNow
        }
        withClue("the right fist is destroyed") { destroyed shouldBe true }
        return hits
    }

    describe("a destroyed fist (Q7)") {
        it("takes 6 buster shots, and Wily loses no health") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.destroyRightFist() shouldBe WilyMechFist.MAX_HEALTH
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
        }

        it("leaves its side without attacks and the plate shut until a replacement flies in after 6 s and docks") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.destroyRightFist()
            val destroyedAt = rig.tickIndex
            val faults = ArrayList<String>()
            var replacement: WilyMechFist? = null
            var replacementAt = 0
            var hurtWhileEntering = false
            val docked = rig.ticksUntil(40f) {
                val fist = rig.fistOn(WilyMechSide.RIGHT)
                if (fist != null && replacement == null) {
                    replacement = fist
                    replacementAt = rig.tickIndex
                    if (fist.state != WilyMechFistState.ENTERING) faults.add("the replacement starts in ${fist.state}")
                }
                if (fist != null && fist.state == WilyMechFistState.ENTERING && fist.fixtureActive(FixtureType.DAMAGER))
                    hurtWhileEntering = true
                val plate = rig.jawPlateFrame()
                if (plate != null && plate != 0) faults.add("tick ${rig.tickIndex}: plate frame $plate with one fist")
                fist != null && fist.state == WilyMechFistState.REST
            }
            withClue("the replacement docks") { docked shouldBe true }
            faults.shouldBeEmpty()
            ((replacementAt - destroyedAt) * STEP) shouldBeGreaterThanOrEqual REPLACE_DELAY
            withClue("the replacement hurts on its way in") { hurtWhileEntering shouldBe true }
            withClue("the replacement punches later") {
                rig.ticksUntil(40f) { replacement!!.state == WilyMechFistState.TELL } shouldBe true
            }
        }
    }

    describe("a stuck fist") {
        it("takes no damage") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            var stuck: WilyMechFist? = null
            rig.ticksUntil(30f) {
                stuck = rig.fists().firstOrNull { it.state == WilyMechFistState.STUCK }
                stuck != null
            } shouldBe true
            rig.hitFistWithBullet(stuck!!) shouldBe false
            stuck!!.health shouldBe WilyMechFist.MAX_HEALTH
        }
    }
})
