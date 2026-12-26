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
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlin.reflect.KClass

private const val WORLD_STEP = 1f / 150f
private const val FLIGHT_STEPS = 90
private const val START_DISTANCE_NES_PX = 24

/** The rows (NES px, y down) of the skull's outer face, where no shot touches a barrel. */
private val SKULL_LANES = 26..46 step 2

/** The rows of the side barrels' outer faces. */
private val BARREL_LANES = 58..78 step 2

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
            shot.body.translate(
                x = velocity.x * WORLD_STEP,
                y = velocity.y * WORLD_STEP
            )
            val now = shields.filter { it.getShape().overlaps(shotFixture.getShape()) }
            mostAtOnce = maxOf(mostAtOnce, now.count { it !in touching })
            for (shield in now) if (shield !in touching && shot.existenceState == EntityExistenceState.LIVE)
                rule.onBegin(
                    a = shotFixture,
                    b = shield,
                    delta = WORLD_STEP
                )
            touching = now
            GameObjectPools.performNextReclaim()
            if (shot.existenceState != EntityExistenceState.LIVE) break
        }
        return mostAtOnce
    }

    /** How a shot ended on each lane, from both sides, and the most shields that it entered at once. */
    class Flights(val ends: Map<String, String>, val mostAtOnce: Int)

    fun flyLanes(weapon: Weapon, lanes: IntProgression): Flights {
        val ends = LinkedHashMap<String, String>()
        var mostAtOnce = 0
        for (fromLeft in listOf(true, false)) for (lane in lanes) {
            val shot = spawn(
                weapon = weapon,
                lane = lane,
                fromLeft = fromLeft
            )
            mostAtOnce = maxOf(mostAtOnce, fly(shot))
            val center = shot.body.getCenter(Vector2())
            val edge = rig.framePoint((if (fromLeft) 0 else CAPSULE_FRAME_NES_PX) to lane).x
            ends["lane $lane fromLeft=$fromLeft"] = when {
                shot.existenceState != EntityExistenceState.LIVE -> "gone"
                if (fromLeft) center.x < edge else center.x > edge -> "back"
                else -> "in"
            }
            shot.destroy()
        }
        return Flights(
            ends = ends,
            mostAtOnce = mostAtOnce
        )
    }

    fun startHardPhase2() {
        rig = WilyFinalBossRig(hardMode = true)
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
    }

    describe("a shot at the shields of the phase 2 capsule") {
        for (weapon in Weapon.entries) it("sends a $weapon back off the skull") {
            startHardPhase2()
            flyLanes(
                weapon = weapon,
                lanes = SKULL_LANES
            ).ends.filterValues { it != "back" } shouldBe emptyMap()
        }

        for ((weapon, end) in listOf(
            Weapon.BULLET to "back",
            Weapon.HALF_CHARGED to "gone",
            Weapon.FULL_CHARGED to "gone",
            Weapon.MOON_SCYTHE to "in"
        )) it("a $weapon at a side barrel ends $end: a bullet bounces, a charged shot bursts, a scythe cuts through") {
            startHardPhase2()
            val flights = flyLanes(
                weapon = weapon,
                lanes = BARREL_LANES
            )
            flights.ends.filterValues { it != end } shouldBe emptyMap()
            withClue("a shot touches several shield boxes at once") { flights.mostAtOnce shouldBeGreaterThan 1 }
            for (barrel in rig.barrels().filter { !it.isBottomBarrel }) withClue(
                "${barrel.mount} lost health once in its hit pause"
            ) {
                WilyCapsuleBarrel.MAX_HEALTH - barrel.health shouldBeInRange 5..6
            }
        }

        it("bounces a shot again when something turns it back at the capsule") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            val bullet = spawn(
                weapon = Weapon.BULLET,
                lane = SECOND_HIT_LANE,
                fromLeft = true
            )
            fly(bullet)
            bullet.existenceState shouldBe EntityExistenceState.LIVE
            bullet.straightCourse!!.scl(-1f)
            fly(bullet)
            bullet.existenceState shouldBe EntityExistenceState.DESTROY_QUEUED
        }
    }
})
