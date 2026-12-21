package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

/**
 * Frame points of each barrel: on the outer edge of the whole barrel, where the barrel was but past its broken stub,
 * and on the stub.
 */
private data class ContactPoints(
    val edge: Pair<Int, Int>,
    val pastStub: List<Pair<Int, Int>>,
    val stub: Pair<Int, Int>
)

private val CONTACT_POINTS = mapOf(
    WilyCapsuleBarrelMount.LEFT to ContactPoints(
        edge = 15 to 66,
        pastStub = listOf(17 to 66, 32 to 53),
        stub = 30 to 60
    ),
    WilyCapsuleBarrelMount.RIGHT to ContactPoints(
        edge = 112 to 66,
        pastStub = listOf(110 to 66, 96 to 53),
        stub = 97 to 60
    ),
    WilyCapsuleBarrelMount.BOTTOM to ContactPoints(
        edge = 64 to 126,
        pastStub = listOf(64 to 120),
        stub = 64 to 106
    )
)

class WilyCapsuleBarrelContactTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startPhase2(hardMode: Boolean) {
        rig = WilyFinalBossRig(hardMode = hardMode)
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
    }

    describe("a phase 2 barrel's contact damage") {
        for ((mount, points) in CONTACT_POINTS) {
            it("hurts at the whole barrel's edge, not past its stub once broken, and on the stub ($mount)") {
                startPhase2(hardMode = mount == WilyCapsuleBarrelMount.BOTTOM)
                val barrel = rig.barrel(mount)
                withClue("the whole barrel's edge") {
                    rig.damagersAt(points.edge, barrel).shouldNotBeEmpty()
                }
                withClue("a player is a target") { barrel.canDamage(rig.players[0]) shouldBe true }
                rig.breakBarrel(barrel)
                rig.tick()
                for (point in points.pastStub) withClue("past the stub at $point, no capsule damager") {
                    rig.damagersAt(point).shouldBeEmpty()
                }
                withClue("the stub") {
                    rig.damagersAt(points.stub, barrel).shouldNotBeEmpty()
                }
            }
        }
    }

    describe("the hard-mode bottom barrel") {
        for (hardMode in listOf(false, true)) {
            it("is on the capsule only in hard mode (hard=$hardMode)") {
                startPhase2(hardMode = hardMode)
                rig.barrels().map { it.mount } shouldBe
                    if (hardMode) WilyCapsuleBarrelMount.entries.toList()
                    else listOf(WilyCapsuleBarrelMount.LEFT, WilyCapsuleBarrelMount.RIGHT)
            }
        }

        it("takes as many shots as a side barrel, and its break costs the boss no health") {
            startPhase2(hardMode = true)
            val barrel = rig.barrel(WilyCapsuleBarrelMount.BOTTOM)
            val bossHealth = rig.boss.getCurrentHealth()
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH_HARD
            rig.breakBarrel(barrel)
            barrel.broken shouldBe true
            rig.boss.getCurrentHealth() shouldBe bossHealth
        }

        it("tucks into its mount in a dive: its damager rises with it and goes off once fully in; it comes back out") {
            startPhase2(hardMode = true)
            val barrel = rig.barrel(WilyCapsuleBarrelMount.BOTTOM)
            val edge = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.BOTTOM).edge
            withClue("a dive") { rig.ticksUntil(120f) { rig.phase2State == "DIVE" } shouldBe true }
            withClue("part way in") { rig.ticksUntil(0.3f) { barrel.tuckFrame in 1..2 } shouldBe true }
            withClue("the lowest row is out of reach part way in") {
                rig.damagersAt(edge, barrel).shouldBeEmpty()
            }
            fixturesOf(barrel, FixtureType.DAMAGER).shouldNotBeEmpty()
            withClue("fully in") { rig.ticksUntil(0.5f) { barrel.tuckFrame == 3 } shouldBe true }
            fixturesOf(barrel, FixtureType.DAMAGER).shouldBeEmpty()
            fixturesOf(barrel, FixtureType.SHIELD).shouldBeEmpty()
            withClue("out again after the dive") {
                rig.ticksUntil(20f) { rig.phase2State != "DIVE" && barrel.tuckFrame == 0 } shouldBe true
            }
            rig.damagersAt(edge, barrel).shouldNotBeEmpty()
        }
    }

    describe("the hard-mode volley") {
        fun liveOrbs() = rig.spawnLog.filterIsInstance<WilyCapsuleOrb>().filter { it.existenceState.liveNow }.distinct()

        for (broken in listOf(
            emptyList(),
            listOf(WilyCapsuleBarrelMount.LEFT, WilyCapsuleBarrelMount.RIGHT),
            listOf(WilyCapsuleBarrelMount.BOTTOM)
        )) {
            val count = 3 - broken.size
            it("flies $count orbs with $broken broken") {
                rig = WilyFinalBossRig(
                    hardMode = true,
                    stepsCannonOrbs = true
                )
                rig.toPhase2()
                rig.landPlayers()
                rig.tick()
                for (mount in broken) rig.breakBarrel(rig.barrel(mount))
                rig.ticksUntil(90f) { liveOrbs().isNotEmpty() } shouldBe true
                val orbs = liveOrbs()
                orbs shouldHaveSize count
                val center = rig.boss.body.getCenter(Vector2())
                val below = orbs.count { it.body.getCenter(Vector2()).y < center.y - 2f * ConstVals.PPM }
                withClue("the bottom orb") { below shouldBe if (WilyCapsuleBarrelMount.BOTTOM in broken) 0 else 1 }
            }
        }

        it("flies none with all three barrels broken") {
            rig = WilyFinalBossRig(
                hardMode = true,
                stepsCannonOrbs = true
            )
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            for (barrel in rig.barrels()) rig.breakBarrel(barrel)
            rig.ticksUntil(60f) { liveOrbs().isNotEmpty() } shouldBe false
        }
    }
})
