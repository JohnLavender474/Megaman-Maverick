package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.ints.shouldBeGreaterThan
import kotlin.reflect.KClass

private const val WORLD_STEP = 1f / 150f
private const val FLIGHT_STEPS = 90
private const val START_DISTANCE_NES_PX = 24

/** The rows (NES px, y down) of the skull's and the barrels' outer faces: every shot here first meets a shield. */
private val LANES = 26..78 step 2

/** A lane on the skull; a bullet bounces once, and its second bounce destroys it. */
private const val SECOND_HIT_LANE = 40

private enum class Weapon(val type: KClass<out AbstractProjectile>, val fullyCharged: Boolean = false) {
    BULLET(Bullet::class),
    HALF_CHARGED(ChargedShot::class),
    FULL_CHARGED(ChargedShot::class, fullyCharged = true),
    MOON_SCYTHE(MoonScythe::class)
}

class WilyCapsuleShieldBounceTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    @Suppress("UNCHECKED_CAST")
    fun spawn(weapon: Weapon, lane: Int, fromLeft: Boolean): AbstractProjectile {
        val x = if (fromLeft) -START_DISTANCE_NES_PX else CAPSULE_FRAME_NES_PX + START_DISTANCE_NES_PX
        val speed = MegamanValues.BULLET_VEL * T
        val start = rig.framePoint(x to lane)
        val shot = MegaEntityFactory.fetch(weapon.type as KClass<AbstractProjectile>)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo rig.players[0],
                ConstKeys.POSITION pairTo start,
                ConstKeys.TRAJECTORY pairTo Vector2(if (fromLeft) speed else -speed, 0f),
                ConstKeys.BOOLEAN pairTo weapon.fullyCharged
            )
        )
        rig.processSpawns()
        shot.body.setCenter(start)
        return shot
    }

    /** Flies [shot] at the still capsule with the contacts of the world: one begin for each shield that it enters. */
    fun fly(shot: AbstractProjectile): Int {
        val rule = ProjectileRule(rig.services.rules)
        val shields = rig.capsuleFixtures(FixtureType.SHIELD)
        val shotFixture = Array<IFixture>().also { shot.body.getFixtures(it, FixtureType.PROJECTILE) }.single()
        var touching = emptyList<IFixture>()
        var mostAtOnce = 0
        for (step in 0 until FLIGHT_STEPS) {
            shot.getComponent(UpdatablesComponent::class)?.updatables?.values()?.forEach { it.update(WORLD_STEP) }
            shot.body.preProcess()
            val velocity = shot.body.physics.velocity
            shot.body.translate(velocity.x * WORLD_STEP, velocity.y * WORLD_STEP)
            val now = shields.filter { it.getShape().overlaps(shotFixture.getShape()) }
            mostAtOnce = maxOf(mostAtOnce, now.count { it !in touching })
            for (shield in now) if (shield !in touching && shot.existenceState == EntityExistenceState.LIVE)
                rule.onBegin(shotFixture, shield, WORLD_STEP)
            touching = now
            GameObjectPools.performNextReclaim()
            if (shot.existenceState != EntityExistenceState.LIVE) break
        }
        return mostAtOnce
    }

    describe("a shot at the shields of the phase 2 capsule") {
        for (weapon in Weapon.entries) it("sends a $weapon back when it touches several shield boxes at once") {
            rig = WilyFinalBossRig(hardMode = true)
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            val wrong = ArrayList<String>()
            var mostAtOnce = 0
            for (fromLeft in listOf(true, false)) for (lane in LANES) {
                val shot = spawn(weapon, lane, fromLeft)
                mostAtOnce = maxOf(mostAtOnce, fly(shot))
                val center = shot.body.getCenter(Vector2())
                val edge = rig.framePoint((if (fromLeft) 0 else CAPSULE_FRAME_NES_PX) to lane).x
                val back = if (fromLeft) center.x < edge else center.x > edge
                val live = shot.existenceState == EntityExistenceState.LIVE
                if (!live || !back) wrong.add("lane $lane fromLeft=$fromLeft live=$live back=$back")
                shot.destroy()
            }
            wrong.joinToString("; ") shouldBe ""
            mostAtOnce shouldBeGreaterThan 1
        }

        it("bounces a shot again when something turns it back at the capsule") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            val bullet = spawn(Weapon.BULLET, SECOND_HIT_LANE, fromLeft = true)
            fly(bullet)
            bullet.existenceState shouldBe EntityExistenceState.LIVE
            bullet.straightCourse!!.scl(-1f)
            fly(bullet)
            bullet.existenceState shouldBe EntityExistenceState.DESTROY_QUEUED
        }
    }
})
