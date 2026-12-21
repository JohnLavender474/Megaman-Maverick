package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.EntityExistenceState
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.DamageRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

/** A frame point on the middle of the left barrel, and its mirror on the right barrel. */
private val LEFT_BARREL_POINT = 24 to 66
private val RIGHT_BARREL_POINT = 104 to 66

/** The row of Dr. Wily's head, from the left barrel's outer edge in to the enclosure's left post. */
private const val LANE_Y = 66
private const val LANE_FROM_X = 12
private const val LANE_TO_X = 46

class WilyFinalBossPhase2BarrelTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startPhase2(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(hardMode = hardMode)
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
    }

    fun barrel(right: Boolean) = rig.barrels().single { it.right == right }

    fun point(barrel: WilyCapsuleBarrel) = if (barrel.right) RIGHT_BARREL_POINT else LEFT_BARREL_POINT

    /** One buster shot at the middle of [barrel]: it must touch one of the barrel's shields. */
    fun shoot(barrel: WilyCapsuleBarrel) {
        val bullet = rig.bulletAt(point(barrel))
        val shield = fixturesOf(barrel, FixtureType.SHIELD).firstOrNull {
            it.getShape().overlaps(bulletFixture(bullet, FixtureType.PROJECTILE).getShape())
        }
        withClue("the shot touches a shield of the barrel") { (shield != null) shouldBe true }
        rig.hitWith(bullet, shield!!)
    }

    fun breakBarrel(barrel: WilyCapsuleBarrel) {
        while (!barrel.broken) shoot(barrel)
    }

    describe("a phase 2 side barrel") {
        it("bounces a buster shot back, takes 1 health from it, and costs the boss none") {
            startPhase2()
            val barrel = barrel(right = false)
            val bossHealth = rig.boss.getCurrentHealth()
            val bullet = rig.bulletAt(LEFT_BARREL_POINT)
            withClue("no damageable shape") { rig.touched(bullet, FixtureType.DAMAGEABLE).shouldBeEmpty() }
            val shields = rig.touched(bullet, FixtureType.SHIELD)
            withClue("a barrel shield") { shields.shouldNotBeEmpty() }
            rig.hitWith(bullet, shields.first())
            withClue("the shot bounces back") {
                bullet.existenceState shouldBe EntityExistenceState.LIVE
                bullet.body.physics.velocity.x shouldBeLessThan 0f
            }
            barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH - 1
            rig.boss.getCurrentHealth() shouldBe bossHealth
        }

        for (hardMode in listOf(false, true)) {
            val shots = if (hardMode) WilyCapsuleBarrel.MAX_HEALTH_HARD else WilyCapsuleBarrel.MAX_HEALTH
            it("breaks on the ${shots}th buster shot and costs the boss ${WilyFinalBoss.Phase2ConstVals.BARREL_BREAK_COST} HP (hard=$hardMode)") {
                startPhase2(hardMode = hardMode)
                val barrel = barrel(right = true)
                val bossHealth = rig.boss.getCurrentHealth()
                repeat(shots - 1) { shoot(barrel) }
                withClue("whole after ${shots - 1} shots") { barrel.broken shouldBe false }
                shoot(barrel)
                barrel.broken shouldBe true
                rig.boss.getCurrentHealth() shouldBe bossHealth - WilyFinalBoss.Phase2ConstVals.BARREL_BREAK_COST
                withClue("the stub stays") { barrel.existenceState.liveNow shouldBe true }
                fixturesOf(barrel, FixtureType.SHIELD).shouldBeEmpty()
            }
        }

        it("opens its side: a shot along Dr. Wily's row meets no shield from the barrel's edge to the enclosure, and damages him") {
            startPhase2()
            val barrel = barrel(right = false)
            withClue("the whole barrel blocks the row") {
                rig.touched(rig.bulletAt(LEFT_BARREL_POINT), FixtureType.SHIELD).shouldNotBeEmpty()
            }
            breakBarrel(barrel)
            for (x in LANE_FROM_X..LANE_TO_X step 2) withClue("broken barrel, x $x") {
                rig.touched(rig.bulletAt(x to LANE_Y), FixtureType.SHIELD).shouldBeEmpty()
            }
            val bullet = rig.bulletAt(LANE_TO_X to LANE_Y)
            val damageables = rig.touched(bullet, FixtureType.DAMAGEABLE)
            withClue("the shot reaches the enclosure") { damageables.shouldNotBeEmpty() }
            withClue("the boss can take damage") {
                rig.ticksUntil(2f) { rig.boss.canBeDamagedBy(bullet) } shouldBe true
            }
            val before = rig.boss.getCurrentHealth()
            bullet.body.setCenter(rig.framePoint(LANE_TO_X to LANE_Y))
            DamageRule { _, _ -> false }.onBegin(
                bulletFixture(bullet, FixtureType.DAMAGER),
                rig.touched(bullet, FixtureType.DAMAGEABLE).first(),
                STEP
            )
            rig.boss.getCurrentHealth() shouldBeLessThan before
        }

        it("never ends the phase: a break at 2 HP costs 1, a break at 1 HP costs none") {
            startPhase2()
            rig.boss.translateHealth(-(rig.boss.getCurrentHealth() - 2))
            breakBarrel(barrel(right = false))
            rig.boss.getCurrentHealth() shouldBe 1
            breakBarrel(barrel(right = true))
            rig.boss.getCurrentHealth() shouldBe 1
            rig.ticks(1f)
            withClue("still phase 2") { rig.animKey!!.startsWith("phase_2/") shouldBe true }
            rig.barrels() shouldHaveSize 2
        }

        it("fires a volley from the right hole only when the left barrel is broken") {
            startPhase2()
            breakBarrel(barrel(right = false))
            val logged = rig.spawnLog.size
            rig.ticksUntil(60f) { (logged until rig.spawnLog.size).any { rig.spawnLog[it] is WilyCapsuleOrb } } shouldBe true
            rig.tick()
            val orbs = (logged until rig.spawnLog.size).map { rig.spawnLog[it] }.filterIsInstance<WilyCapsuleOrb>()
            orbs shouldHaveSize 1
            orbs.single().body.getCenter(Vector2()).x shouldBeGreaterThan rig.boss.body.getCenter(Vector2()).x
        }

        it("fires no volley when both barrels are broken") {
            startPhase2()
            breakBarrel(barrel(right = false))
            breakBarrel(barrel(right = true))
            val logged = rig.spawnLog.size
            rig.ticks(60f)
            (logged until rig.spawnLog.size).map { rig.spawnLog[it] }.filterIsInstance<WilyCapsuleOrb>().shouldBeEmpty()
        }

        it("comes back whole after a level reset and a new phase 2") {
            startPhase2()
            breakBarrel(barrel(right = false))
            rig.levelReset()
            withClue("the reset removes the barrels") { rig.barrels().shouldBeEmpty() }
            rig.respawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            val barrels = rig.barrels()
            barrels shouldHaveSize 2
            for (barrel in barrels) withClue("right=${barrel.right}") {
                barrel.broken shouldBe false
                barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH
                fixturesOf(barrel, FixtureType.SHIELD).shouldNotBeEmpty()
            }
        }

        it("goes with the phase 2 end: the stand-up starts phase 3 at once, with the barrels baked in the phase 3 art") {
            startPhase2()
            breakBarrel(barrel(right = false))
            rig.killPhase()
            rig.tick()
            rig.barrels().shouldBeEmpty()
            withClue("the capsule shows phase 3 art") { rig.animKey!!.startsWith("phase_3/") shouldBe true }
        }
    }
})
