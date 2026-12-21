package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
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

        it("stays out through a dive and a low sway: its damagers and shields stay as when it is whole") {
            startPhase2(hardMode = true)
            val barrel = rig.barrel(WilyCapsuleBarrelMount.BOTTOM)
            val edge = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.BOTTOM).edge
            val whole = fixturesOf(barrel, FixtureType.SHIELD).size
            for (state in listOf("DIVE", "LOW_SWAY")) {
                withClue(state) { rig.ticksUntil(180f) { rig.phase2State == state } shouldBe true }
                var checked = 0
                while (rig.phase2State == state && checked < 120) {
                    withClue("$state, tick $checked") {
                        rig.damagersAt(edge, barrel).shouldNotBeEmpty()
                        fixturesOf(barrel, FixtureType.SHIELD).size shouldBe whole
                    }
                    rig.tick()
                    checked++
                }
            }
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

    describe("phase 3 contact") {
        fun startPhase3(breakLeft: Boolean) {
            rig = WilyFinalBossRig(hardMode = true)
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            if (breakLeft) rig.breakBarrel(rig.barrel(WilyCapsuleBarrelMount.LEFT))
            rig.killPhase()
            check(rig.untilPhaseStarts(maxSeconds = 40f)) { "phase 3 did not start" }
            rig.landPlayers()
            rig.tick()
        }

        it("hurts on the docked barrels, whole or stub, not past a stub; the barrels take no hit") {
            startPhase3(breakLeft = true)
            val left = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.LEFT)
            val right = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.RIGHT)
            for (point in left.pastStub) withClue("past the left stub at $point") {
                rig.damagersAt(point).shouldBeEmpty()
            }
            withClue("the left stub") {
                rig.damagersAt(left.stub, rig.barrel(WilyCapsuleBarrelMount.LEFT)).shouldNotBeEmpty()
            }
            withClue("the whole right barrel's edge") {
                rig.damagersAt(right.edge, rig.barrel(WilyCapsuleBarrelMount.RIGHT)).shouldNotBeEmpty()
            }
            for (barrel in rig.barrels()) withClue("${barrel.mount} shields") {
                fixturesOf(barrel, FixtureType.SHIELD).shouldBeEmpty()
            }
        }

        it("draws every barrel under the jaw plate in each plate state") {
            startPhase3(breakLeft = false)
            val seen = HashSet<Int>()
            val faults = ArrayList<String>()
            rig.ticksUntil(30f) {
                val frame = rig.jawPlateFrame()
                if (frame != null) {
                    seen.add(frame)
                    val plate = rig.bossSprite(WilyFinalBoss.JAW_PLATE)!!.priority
                    for (barrel in rig.barrels()) {
                        val sprites = barrel.getComponent(SpritesComponent::class)!!
                        sprites.preProcess(0f)
                        val priority = sprites.sprites[WilyCapsuleBarrel.TAG]!!.priority
                        if (priority >= plate) faults.add("${barrel.mount} $priority over plate frame $frame $plate")
                    }
                }
                seen.size == WilyMechJawPlate.FRAMES
            } shouldBe true
            faults.shouldBeEmpty()
        }
    }

    describe("the hull's contact damage") {
        for (phase in listOf(2, 3)) {
            it("does not hurt past the art at the hull's bottom corners (phase $phase)") {
                rig = WilyFinalBossRig()
                if (phase == 2) rig.toPhase2() else rig.toPhase3()
                rig.landPlayers()
                rig.tick()
                for (point in listOf(43 to 100, 85 to 100, 48 to 103, 80 to 103)) withClue("corner $point") {
                    rig.damagersAt(point).shouldBeEmpty()
                }
                withClue("the skirt still hurts") { rig.damagersAt(64 to 100).shouldNotBeEmpty() }
            }
        }
    }
})
