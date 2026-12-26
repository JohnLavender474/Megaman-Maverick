package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb.WilyCapsuleOrbState
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val PX = ConstVals.PPM.toFloat()

class WilyCapsuleOrbHealthTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    /** Phase 2 with the orbs stepped, run until a volley is out; returns its orbs. */
    fun volley(): List<WilyCapsuleOrb> {
        rig = WilyFinalBossRig(stepsCannonOrbs = true)
        rig.toPhase2()
        rig.landPlayers()
        rig.ticksUntil(60f) { rig.liveOrbs().size == 2 } shouldBe true
        return rig.liveOrbs()
    }

    fun <T : AbstractProjectile> owned(projectile: T) = projectile.also {
        it.init()
        it.owner = rig.players[0]
    }

    fun bullet() = rig.spawnBullet(
        position = Vector2(),
        trajectory = Vector2()
    )

    fun chargedShot(full: Boolean) = MegaEntityFactory.fetch(ChargedShot::class)!!.also {
        it.spawn(
            props(
                ConstKeys.OWNER pairTo rig.players[0],
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.TRAJECTORY pairTo Vector2(),
                ConstKeys.BOOLEAN pairTo full
            )
        )
        rig.processSpawns()
    }

    fun gem() = PreciousGem(rig.services).also {
        it.init()
        it.owner = rig.players[0]
    }

    /** One hit as the damage rule makes it: only when the orb can be damaged by [damager]. */
    fun hit(orb: WilyCapsuleOrb, damager: IDamagerEntity): Boolean {
        if (!orb.canBeDamagedBy(damager)) return false
        orb.takeDamageFrom(damager)
        return true
    }

    fun hitsToDestroy(orb: WilyCapsuleOrb, damager: () -> IDamagerEntity): Int {
        var hits = 0
        while (orb.orbState != WilyCapsuleOrbState.EXPLODING && hits < 100) {
            hit(
                orb = orb,
                damager = damager()
            )
            hits++
        }
        return hits
    }

    describe("a capsule orb") {
        listOf<Pair<String, (WilyFinalBossRig) -> () -> IDamagerEntity>>(
            "full charged shot" to { _ -> { chargedShot(full = true) } },
            "half charged shot" to { _ -> { chargedShot(full = false) } },
            "buster shot" to { _ -> { bullet() } },
            "moon scythe" to { r -> { owned(MoonScythe(r.services)) } },
            "precious gem" to { _ -> { gem() } },
            "axe" to { r -> { owned(Axe(r.services)) } }
        ).zip(listOf(1, 2, 3, 1, 1, 1)).forEach { (shot, expected) ->
            it("is destroyed by $expected ${shot.first} hits") {
                val orb = volley().first()
                hitsToDestroy(
                    orb = orb,
                    damager = shot.second(rig)
                ) shouldBe expected
                orb.health shouldBe 0
            }
        }

        it("takes a hit in each state before its explosion, and none in its explosion") {
            val orb = volley().first()
            orb.orbState shouldBe WilyCapsuleOrbState.FLYING_OUT
            withClue("flying out") {
                hit(
                    orb = orb,
                    damager = bullet()
                ) shouldBe true
            }
            rig.ticksUntil(10f) { orb.orbState == WilyCapsuleOrbState.PAUSING } shouldBe true
            withClue("pausing") {
                hit(
                    orb = orb,
                    damager = bullet()
                ) shouldBe true
            }
            rig.ticksUntil(10f) { orb.orbState == WilyCapsuleOrbState.FLYING } shouldBe true
            withClue("flying") {
                hit(
                    orb = orb,
                    damager = bullet()
                ) shouldBe true
            }
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            withClue("exploding") {
                hit(
                    orb = orb,
                    damager = chargedShot(full = true)
                ) shouldBe false
            }
        }

        it("counts a piercing shot once while it touches, and a new one again") {
            val orb = volley().first()
            val shot = chargedShot(full = false)
            hit(
                orb = orb,
                damager = shot
            ) shouldBe true
            val health = orb.health
            rig.tick()
            hit(
                orb = orb,
                damager = shot
            ) shouldBe false
            orb.health shouldBe health
            hit(
                orb = orb,
                damager = chargedShot(full = false)
            ) shouldBe true
            orb.health shouldBeLessThan health
        }

        it("is not hurt by a shot that is not a player's") {
            val (orb, other) = volley()
            hit(
                orb = orb,
                damager = other
            ) shouldBe false
            orb.health shouldBe WilyCapsuleOrb.MAX_HEALTH
        }

        it("explodes when destroyed, and the blast still hurts a Mega Man next to it") {
            val orb = volley().first()
            val player = rig.players[0]
            val center = orb.body.getCenter(Vector2())
            player.body.setCenter(
                x = center.x + 1.25f * PX,
                y = center.y
            )
            hit(
                orb = orb,
                damager = gem()
            )
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.preProcess()
            val damager = fixturesOf(
                entity = orb,
                type = FixtureType.DAMAGER
            ).single()
            withClue("the blast is on") { damager.isActive() shouldBe true }
            withClue("the blast reaches him") { damager.getShape().overlaps(player.body.getBounds(GameRectangle())) shouldBe true }
            orb.canDamage(player) shouldBe true
        }
    }

    describe("the cannon clock") {
        it("does not run sooner when the orbs are shot down before their launch") {
            val orbs = volley()
            val launchIn = orbs.maxOf { it.timeToLaunch() }
            for (orb in orbs) hit(
                orb = orb,
                damager = gem()
            )
            val clock = rig.cannonTimeRatio
            rig.ticks(launchIn - 0.1f)
            withClue("held until the launch was due") { rig.cannonTimeRatio shouldBe clock }
            withClue("runs once it was due") { rig.ticksUntil(10f) { rig.cannonTimeRatio != clock } shouldBe true }
        }
    }
})
