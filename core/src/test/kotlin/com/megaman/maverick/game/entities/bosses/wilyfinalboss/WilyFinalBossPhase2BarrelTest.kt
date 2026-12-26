package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.EntityExistenceState
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.contacts.rules.DamageRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

/** The row of Dr. Wily's head, from the left barrel's outer edge in to the enclosure's left post. */
private const val LANE_Y = 66
private const val LANE_FROM_X = 12
private const val LANE_TO_X = 46

private object BreakReaction {
    const val DURATION = WilyFinalBoss.Phase2ConstVals.BREAK_REACTION_DURATION
    const val SCARED = WilyFinalBoss.Phase2ConstVals.BREAK_REACTION_SCARED_DURATION
}

/** The health that a full charged shot, an axe or a moon scythe takes off a barrel. */
private const val HEAVY_SHOT_COST = 6

/** The barrels break this long (seconds) before the volley of whole barrels is due: before its charge-up starts. */
private const val BREAK_LEAD = 5f

class WilyFinalBossPhase2BarrelTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startPhase2(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            stepsCannonOrbs = true
        )
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
    }

    fun barrel(right: Boolean) = rig.barrels().single { !it.isBottomBarrel && it.isRightBarrel == right }

    /** Tells the barrel that [shot] touches one of its shields, without the shot's own bounce. */
    fun hit(barrel: WilyCapsuleBarrel, shot: IProjectileEntity) =
        fixturesOf(
            entity = barrel,
            type = FixtureType.SHIELD
        ).first().receiver(Receivers.HIT_BY_PROJECTILE)!!.invoke(shot)

    fun breakReacting() = rig.animKey == "phase_2/scared" || rig.animKey == "phase_2/angry"

    fun bossCenter() = rig.boss.body.getCenter(Vector2())

    describe("a phase 2 side barrel") {
        it("bounces a buster shot back, loses 5 health, and costs the boss none") {
            startPhase2()
            val barrel = barrel(right = false)
            val bossHealth = rig.boss.getCurrentHealth()
            val bullet = rig.bulletAt(barrelPoint(WilyCapsuleBarrelMount.LEFT))
            withClue("no damageable shape") {
                rig.touched(
                    bullet = bullet,
                    type = FixtureType.DAMAGEABLE
                ).shouldBeEmpty()
            }
            val shields = rig.touched(
                bullet = bullet,
                type = FixtureType.SHIELD
            )
            withClue("a barrel shield") { shields.shouldNotBeEmpty() }
            rig.hitWith(
                bullet = bullet,
                fixture = shields.first()
            )
            withClue("the shot bounces back") {
                bullet.existenceState shouldBe EntityExistenceState.LIVE
                bullet.body.physics.velocity.x shouldBeLessThan 0f
            }
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH - BUSTER_SHOT_COST
            rig.boss.getCurrentHealth() shouldBe bossHealth
        }

        it("loses health once to a shot that touches several of its shields, and to none in the hit pause") {
            startPhase2()
            val barrel = barrel(right = false)
            val shields = fixturesOf(
                entity = barrel,
                type = FixtureType.SHIELD
            )
            shields.size shouldBeGreaterThan 1
            val bullet = rig.bulletAt(barrelPoint(WilyCapsuleBarrelMount.LEFT))
            shields.forEach { it.receiver(Receivers.HIT_BY_PROJECTILE)!!.invoke(bullet) }
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH - BUSTER_SHOT_COST
            rig.ticks(WilyCapsuleBarrel.HIT_PAUSE_DURATION - 0.1f)
            hit(
                barrel = barrel,
                shot = bullet
            )
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH - BUSTER_SHOT_COST
            rig.ticks(0.2f)
            hit(
                barrel = barrel,
                shot = bullet
            )
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH - 2 * BUSTER_SHOT_COST
        }

        it("loses 6 health to a full charged shot, an axe and a moon scythe, and 5 to a half charged shot") {
            startPhase2()
            val barrel = barrel(right = false)
            val player = rig.players[0]
            val full = mockk<ChargedShot> { every { owner } returns player; every { fullyCharged } returns true }
            val half = mockk<ChargedShot> { every { owner } returns player; every { fullyCharged } returns false }
            val axe = mockk<Axe> { every { owner } returns player }
            val scythe = mockk<MoonScythe> { every { owner } returns player }
            val costs = listOf(
                full to HEAVY_SHOT_COST,
                half to BUSTER_SHOT_COST,
                axe to HEAVY_SHOT_COST,
                scythe to HEAVY_SHOT_COST
            )
            for ((shot, cost) in costs) {
                val before = barrel.health
                hit(
                    barrel = barrel,
                    shot = shot
                )
                before - barrel.health shouldBe cost
                rig.passHitPause()
            }
        }

        for (hardMode in listOf(false, true)) {
            val shots = WilyCapsuleBarrel.MAX_HEALTH / BUSTER_SHOT_COST
            it("breaks on the ${shots}th buster shot and costs the boss no health (hard=$hardMode)") {
                startPhase2(hardMode = hardMode)
                val barrel = barrel(right = true)
                val bossHealth = rig.boss.getCurrentHealth()
                repeat(shots - 1) {
                    rig.shootBarrel(barrel)
                    rig.passHitPause()
                }
                withClue("whole after ${shots - 1} shots") { barrel.broken shouldBe false }
                rig.shootBarrel(barrel)
                barrel.broken shouldBe true
                rig.boss.getCurrentHealth() shouldBe bossHealth
                withClue("the stub stays") { barrel.existenceState.liveNow shouldBe true }
                fixturesOf(
                    entity = barrel,
                    type = FixtureType.SHIELD
                ).shouldBeEmpty()
            }
        }

        it("opens its side: a shot along Dr. Wily's row meets no shield from the barrel's edge to the enclosure, and damages him") {
            startPhase2()
            val barrel = barrel(right = false)
            withClue("the whole barrel blocks the row") {
                rig.touched(
                    bullet = rig.bulletAt(barrelPoint(WilyCapsuleBarrelMount.LEFT)),
                    type = FixtureType.SHIELD
                ).shouldNotBeEmpty()
            }
            rig.breakBarrels(barrel)
            for (x in LANE_FROM_X..LANE_TO_X step 2) withClue("broken barrel, x $x") {
                rig.touched(
                    bullet = rig.bulletAt(x to LANE_Y),
                    type = FixtureType.SHIELD
                ).shouldBeEmpty()
            }
            val bullet = rig.bulletAt(LANE_TO_X to LANE_Y)
            val damageables = rig.touched(
                bullet = bullet,
                type = FixtureType.DAMAGEABLE
            )
            withClue("the shot reaches the enclosure") { damageables.shouldNotBeEmpty() }
            withClue("the boss can take damage") {
                rig.ticksUntil(2f) { rig.boss.canBeDamagedBy(bullet) } shouldBe true
            }
            val before = rig.boss.getCurrentHealth()
            bullet.body.setCenter(rig.framePoint(LANE_TO_X to LANE_Y))
            DamageRule { _, _ -> false }.onBegin(
                a = bulletFixture(
                    bullet = bullet,
                    type = FixtureType.DAMAGER
                ),
                b = rig.touched(
                    bullet = bullet,
                    type = FixtureType.DAMAGEABLE
                ).first(),
                delta = STEP
            )
            rig.boss.getCurrentHealth() shouldBeLessThan before
        }

        it("makes Dr. Wily scared, then angry, for the break reaction, with the capsule, claws and clock held") {
            startPhase2()
            rig.wearBarrels(barrel(right = false))
            val center = bossCenter()
            val state = rig.phase2State
            val clock = rig.cannonTimeRatio
            rig.breakBarrels(barrel(right = false))
            rig.tick()
            rig.animKey shouldBe "phase_2/scared"
            rig.ticks(BreakReaction.SCARED - 0.1f)
            rig.animKey shouldBe "phase_2/scared"
            rig.ticks(0.2f)
            rig.animKey shouldBe "phase_2/angry"
            rig.ticks(BreakReaction.DURATION - BreakReaction.SCARED - 0.2f)
            withClue("held through the reaction") {
                rig.animKey shouldBe "phase_2/angry"
                bossCenter() shouldBe center
                rig.phase2State shouldBe state
                rig.cannonTimeRatio shouldBe clock
                rig.claws().forEach { it.on shouldBe false }
            }
            rig.ticks(0.2f)
            breakReacting() shouldBe false
            rig.claws().forEach { it.on shouldBe true }
            withClue("the boss goes on after the reaction") {
                rig.ticksUntil(3f) {
                    bossCenter() != center || rig.phase2State != state || rig.cannonTimeRatio != clock
                } shouldBe true
            }
        }

        it("restarts the reaction on a second break") {
            startPhase2()
            rig.wearBarrels(
                barrel(right = false),
                barrel(right = true)
            )
            rig.breakBarrels(barrel(right = false))
            rig.ticks(BreakReaction.DURATION - 0.2f)
            rig.breakBarrels(barrel(right = true))
            rig.tick()
            rig.animKey shouldBe "phase_2/scared"
            rig.ticks(BreakReaction.DURATION - 0.2f)
            breakReacting() shouldBe true
        }

        it("gives way to a freeze, and a frozen boss does not react") {
            startPhase2()
            rig.wearBarrels(
                barrel(right = false),
                barrel(right = true)
            )
            rig.breakBarrels(barrel(right = false))
            rig.tick()
            breakReacting() shouldBe true
            rig.boss.frozen = true
            rig.tick()
            breakReacting() shouldBe false
            rig.animKey shouldBe "phase_2/frozen"
            rig.breakBarrels(barrel(right = true))
            rig.tick()
            rig.animKey shouldBe "phase_2/frozen"
            rig.boss.frozen = false
            rig.tick()
            withClue("no reaction after the thaw") { breakReacting() shouldBe false }
        }

        it("lets an orb that is out fly on through the reaction") {
            startPhase2()
            rig.wearBarrels(barrel(right = false))
            rig.ticksUntil(60f) {
                rig.spawned.any {
                    it is WilyCapsuleOrb && it.existenceState.liveNow &&
                        it.orbState == WilyCapsuleOrb.WilyCapsuleOrbState.FLYING_OUT
                }
            } shouldBe true
            val orb = rig.spawned.first {
                it is WilyCapsuleOrb && it.existenceState.liveNow &&
                    it.orbState == WilyCapsuleOrb.WilyCapsuleOrbState.FLYING_OUT
            } as WilyCapsuleOrb
            val orbCenter = orb.body.getCenter(Vector2())
            val center = bossCenter()
            rig.breakBarrels(barrel(right = false))
            rig.ticks(0.1f)
            breakReacting() shouldBe true
            bossCenter() shouldBe center
            withClue("the orb moved on") { orb.body.getCenter(Vector2()) shouldNotBe orbCenter }
        }

        it("fires a volley from the right hole only when the left barrel is broken") {
            startPhase2()
            rig.breakBarrels(barrel(right = false))
            val logged = rig.spawnLog.size
            rig.ticksUntil(60f) { (logged until rig.spawnLog.size).any { rig.spawnLog[it] is WilyCapsuleOrb } } shouldBe true
            rig.tick()
            val orbs = (logged until rig.spawnLog.size).map { rig.spawnLog[it] }.filterIsInstance<WilyCapsuleOrb>()
            orbs shouldHaveSize 1
            orbs.single().body.getCenter(Vector2()).x shouldBeGreaterThan rig.boss.body.getCenter(Vector2()).x
        }

        it("fires no volley while both barrels are broken: a volley that whole barrels fire in that time does not come") {
            fun start(): Array<WilyCapsuleBarrel> {
                rig = WilyFinalBossRig(
                    hardMode = false,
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
            rig.ticks(WilyCapsuleBarrel.BROKEN_DURATION - 2f * STEP)
            barrels.all { it.broken } shouldBe true
            volleySpawned() shouldBe false
        }

        it("comes back whole after a level reset and a new phase 2") {
            startPhase2()
            rig.breakBarrels(barrel(right = false))
            rig.levelReset()
            withClue("the reset removes the barrels") { rig.barrels().shouldBeEmpty() }
            rig.respawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            val barrels = rig.barrels()
            barrels shouldHaveSize 2
            for (barrel in barrels) withClue("right=${barrel.isRightBarrel}") {
                barrel.broken shouldBe false
                barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH
                fixturesOf(
                    entity = barrel,
                    type = FixtureType.SHIELD
                ).shouldNotBeEmpty()
            }
        }

        for (hardMode in listOf(false, true)) {
            val duration = if (hardMode) WilyCapsuleBarrel.BROKEN_DURATION_HARD else WilyCapsuleBarrel.BROKEN_DURATION
            it("comes back whole after it was broken for ${duration.toInt()} s, not while a player is in its place (hard=$hardMode)") {
                startPhase2(hardMode = hardMode)
                val barrel = barrel(right = false)
                rig.breakBarrels(barrel)
                rig.ticks(duration)
                barrel.broken shouldBe true
                rig.ticksUntil(30f) {
                    rig.players[0].body.setCenter(barrel.body.getCenter(Vector2()))
                    !barrel.broken
                } shouldBe false
                rig.players[0].body.setCenter(
                    x = 1.5f * T,
                    y = 1.75f * T
                )
                rig.ticksUntil(30f) { !barrel.broken } shouldBe true
                barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH
                fixturesOf(
                    entity = barrel,
                    type = FixtureType.SHIELD
                ).shouldNotBeEmpty()
            }
        }

        it("takes hits in the stand-up of phase 3, and keeps only those: the damage of phase 2 is mended") {
            startPhase2()
            rig.breakBarrels(barrel(right = false))
            rig.shootBarrel(barrel(right = true))
            rig.killPhase()
            rig.tick()
            withClue("the capsule shows phase 3 art") { rig.animKey!!.startsWith("phase_3/") shouldBe true }
            rig.ticks(1f)
            barrel(right = false).broken shouldBe true
            rig.shootBarrel(barrel(right = true))
            barrel(right = true).health shouldBe WilyCapsuleBarrel.MAX_HEALTH - 2 * BUSTER_SHOT_COST
            check(rig.untilPhaseStarts(maxSeconds = 40f)) { "phase 3 did not start" }
            barrel(right = false).health shouldBe WilyCapsuleBarrel.MAX_HEALTH
            barrel(right = true).health shouldBe WilyCapsuleBarrel.MAX_HEALTH - BUSTER_SHOT_COST
        }
    }
})
