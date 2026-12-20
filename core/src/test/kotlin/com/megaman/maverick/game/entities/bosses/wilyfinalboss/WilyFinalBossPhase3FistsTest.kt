package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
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

    fun WilyFinalBossRig.veinTellShown() = bossSprite(WilyFinalBoss.MECH_REACTOR_GLOW)?.hidden == false

    fun WilyFinalBossRig.plateOpen(): Boolean {
        val frame = jawPlateFrame()
        return frame != null && frame != 0
    }

    /**
     * Ticks until the [n]th vein tell of the fight starts, and shoots each of [fists] down to 1 health while it rests
     * before then. Returns true when that tell started.
     */
    fun WilyFinalBossRig.untilVeinTell(n: Int, fists: List<WilyMechFist>): Boolean {
        var starts = 0
        var shown = false
        return ticksUntil(60f) {
            for (fist in fists) if (fist.health > 1 && fist.state == WilyMechFistState.REST) hitFistWithBullet(fist)
            val now = veinTellShown()
            if (now && !shown) starts++
            shown = now
            starts >= n
        }
    }

    /** Destroys each of [fists], at 1 health, with one shot now; they go in the next tick, still in the tell. */
    fun WilyFinalBossRig.destroyNow(fists: List<WilyMechFist>) {
        for (fist in fists) {
            withClue("the ${fist.side} fist is at 1 health and takes the shot") {
                fist.health shouldBe 1
                hitFistWithBullet(fist) shouldBe true
            }
        }
        tick()
        withClue("the fists are gone inside the vein tell") {
            fists.none { it.existenceState.liveNow } shouldBe true
            veinTellShown() shouldBe true
        }
    }

    describe("the card of the vein tell (owner, 2026-12-20)") {
        it("is dealt at the tell's end: a fist lost in the plate's tell keeps the plate next, so no slam comes first") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val right = listOf(rig.fistOn(WilyMechSide.RIGHT)!!)
            withClue("the tell of the round's plate (punch, slam, plate)") {
                rig.untilVeinTell(n = 3, fists = right) shouldBe true
            }
            rig.destroyNow(right)
            val faults = ArrayList<String>()
            val opened = rig.ticksUntil(40f) {
                if (rig.fists().any { it.state == WilyMechFistState.RISE_TRACK })
                    faults.add("tick ${rig.tickIndex}: a slam before the plate")
                rig.plateOpen()
            }
            withClue("the plate opens once the replacement docks") { opened shouldBe true }
            faults.take(1).shouldBeEmpty()
        }

        it("goes back to the idle when no fist can start it, and stays next: the slam comes after the replacements") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val both = rig.fists().toList()
            both.size shouldBe 2
            withClue("the tell of the round's slam (punch, slam, plate)") {
                rig.untilVeinTell(n = 2, fists = both) shouldBe true
            }
            rig.destroyNow(both)
            var first: WilyMechFistState? = null
            rig.ticksUntil(40f) {
                first = rig.fists().firstOrNull {
                    it.state == WilyMechFistState.TELL || it.state == WilyMechFistState.RISE_TRACK
                }?.state
                first != null
            } shouldBe true
            withClue("the first card after the replacements is the slam") {
                first shouldBe WilyMechFistState.RISE_TRACK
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
