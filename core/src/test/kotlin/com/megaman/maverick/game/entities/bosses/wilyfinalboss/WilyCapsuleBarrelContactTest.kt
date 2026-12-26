package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstVals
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

/** The barrels break this long (seconds) before the volley of whole barrels is due: before its charge-up starts. */
private const val BREAK_LEAD = 5f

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
                    rig.damagersAt(
                        point = points.edge,
                        entity = barrel
                    ).shouldNotBeEmpty()
                }
                withClue("a player is a target") { barrel.canDamage(rig.players[0]) shouldBe true }
                rig.breakBarrels(barrel)
                rig.tick()
                for (point in points.pastStub) withClue("past the stub at $point, no capsule damager") {
                    rig.damagersAt(point).shouldBeEmpty()
                }
                withClue("the stub") {
                    rig.damagersAt(
                        point = points.stub,
                        entity = barrel
                    ).shouldNotBeEmpty()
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
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH
            rig.breakBarrels(barrel)
            barrel.broken shouldBe true
            rig.boss.getCurrentHealth() shouldBe bossHealth
        }

        it("stays out through a dive and a slingshot: its damagers and shields stay as when it is whole") {
            startPhase2(hardMode = true)
            val barrel = rig.barrel(WilyCapsuleBarrelMount.BOTTOM)
            val edge = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.BOTTOM).edge
            val whole = fixturesOf(
                entity = barrel,
                type = FixtureType.SHIELD
            ).size
            for (state in listOf("DIVE", "SLINGSHOT")) {
                withClue(state) { rig.ticksUntil(180f) { rig.phase2State == state } shouldBe true }
                var checked = 0
                while (rig.phase2State == state && checked < 120) {
                    withClue("$state, tick $checked") {
                        rig.damagersAt(
                            point = edge,
                            entity = barrel
                        ).shouldNotBeEmpty()
                        fixturesOf(
                            entity = barrel,
                            type = FixtureType.SHIELD
                        ).size shouldBe whole
                    }
                    rig.tick()
                    checked++
                }
            }
        }
    }

    describe("the hard-mode volley") {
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
                rig.breakBarrels(*broken.map { rig.barrel(it) }.toTypedArray())
                rig.ticksUntil(90f) { rig.liveOrbs().isNotEmpty() } shouldBe true
                val orbs = rig.liveOrbs()
                orbs shouldHaveSize count
                val center = rig.boss.body.getCenter(Vector2())
                val below = orbs.count { it.body.getCenter(Vector2()).y < center.y - 2f * ConstVals.PPM }
                withClue("the bottom orb") { below shouldBe if (WilyCapsuleBarrelMount.BOTTOM in broken) 0 else 1 }
            }
        }

        it("flies none while all three barrels are broken: a volley that whole barrels fire in that time does not come") {
            fun start(): Array<WilyCapsuleBarrel> {
                rig = WilyFinalBossRig(
                    hardMode = true,
                    stepsCannonOrbs = true
                )
                rig.toPhase2()
                rig.landPlayers()
                rig.tick()
                val barrels = rig.barrels().toTypedArray()
                rig.wearBarrels(*barrels)
                return barrels
            }

            start()
            val logged = rig.spawnLog.size
            fun volleySpawned() = (logged until rig.spawnLog.size).any { rig.spawnLog[it] is WilyCapsuleOrb }
            val startTick = rig.tickIndex
            withClue("whole barrels fire") { rig.ticksUntil(60f) { volleySpawned() } shouldBe true }
            val volleyAt = (rig.tickIndex - startTick) * STEP
            rig.dispose()

            val barrels = start()
            rig.ticks(volleyAt - BREAK_LEAD)
            withClue("no volley before the break") { volleySpawned() shouldBe false }
            rig.breakBarrels(*barrels)
            rig.ticks(WilyCapsuleBarrel.BROKEN_DURATION_HARD - 2f * STEP)
            barrels.all { it.broken } shouldBe true
            volleySpawned() shouldBe false
        }
    }

    describe("phase 3 contact") {
        fun startPhase3(breakLeft: Boolean) {
            rig = WilyFinalBossRig(hardMode = true)
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            if (breakLeft) rig.breakBarrels(rig.barrel(WilyCapsuleBarrelMount.LEFT))
            rig.killPhase()
            check(rig.untilPhaseStarts(maxSeconds = 40f)) { "phase 3 did not start" }
            rig.landPlayers()
            rig.tick()
        }

        it("is that of phase 2 on the docked barrels: whole ones hurt and shield, a stub hurts only on its art") {
            startPhase3(breakLeft = true)
            val left = CONTACT_POINTS.getValue(WilyCapsuleBarrelMount.LEFT)
            val barrel = rig.barrel(WilyCapsuleBarrelMount.LEFT)
            withClue("the stand-up mended the barrel that phase 2 broke") {
                barrel.broken shouldBe false
                fixturesOf(
                    entity = barrel,
                    type = FixtureType.SHIELD
                ).shouldNotBeEmpty()
                rig.damagersAt(
                    point = left.edge,
                    entity = barrel
                ).shouldNotBeEmpty()
            }
            rig.breakBarrels(barrel)
            rig.tick()
            fixturesOf(
                entity = barrel,
                type = FixtureType.SHIELD
            ).shouldBeEmpty()
            for (point in left.pastStub) withClue("past the left stub at $point") {
                rig.damagersAt(point).shouldBeEmpty()
            }
            rig.damagersAt(
                point = left.stub,
                entity = barrel
            ).shouldNotBeEmpty()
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
        it("does not hurt past the art at the hull's bottom corners") {
            startPhase2(hardMode = false)
            for (point in listOf(43 to 100, 85 to 100, 48 to 103, 80 to 103)) withClue("corner $point") {
                rig.damagersAt(point).shouldBeEmpty()
            }
            withClue("the skirt still hurts") { rig.damagersAt(64 to 100).shouldNotBeEmpty() }
        }
    }
})
