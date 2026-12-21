package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.DamageRule
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

/** The capsule frame is 128 NES px square; a frame point is in NES px from its top left, y down. */
private const val FRAME_NES_PX = 128

/** Frame points on the skull: the top cap, the left and right horns, the face, the jaw just above the seat. */
private val SKULL_POINTS = listOf(64 to 22, 14 to 40, 114 to 40, 64 to 42, 30 to 34, 98 to 48, 64 to 53)

/** Frame points on Dr. Wily's seat, under the skull. */
private val SEAT_POINTS = listOf(64 to 60, 64 to 66, 46 to 70, 82 to 88)

class WilyFinalBossPhase2SkullShieldTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun startPhase2() {
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
    }

    fun preProcessSprites() = rig.boss.getComponent(SpritesComponent::class)!!.preProcess(0f)

    /** The world point of a point of the drawn capsule frame. */
    fun framePoint(point: Pair<Int, Int>): Vector2 {
        preProcessSprites()
        val sprite = rig.shipSprite
        val px = sprite.width / FRAME_NES_PX
        return Vector2(sprite.x + point.first * px, sprite.y + (FRAME_NES_PX - point.second) * px)
    }

    fun bossFixtures(type: FixtureType): List<IFixture> {
        val out = Array<IFixture>()
        rig.boss.body.getFixtures(out, type)
        return out.filter { it.isActive() }
    }

    fun bulletFixture(bullet: Bullet, type: FixtureType): IFixture {
        val out = Array<IFixture>()
        bullet.body.getFixtures(out, type)
        return out.single()
    }

    /** A bullet centered on a frame point, flying right on the left half and left on the right half. */
    fun bulletAt(point: Pair<Int, Int>): Bullet {
        val speed = MegamanValues.BULLET_VEL * T
        val bullet = rig.spawnBullet(
            position = framePoint(point),
            trajectory = Vector2(if (point.first < FRAME_NES_PX / 2) speed else -speed, 0f)
        )
        bullet.body.setCenter(framePoint(point))
        return bullet
    }

    fun touched(bullet: Bullet, type: FixtureType): List<IFixture> {
        val shot = bulletFixture(bullet, FixtureType.PROJECTILE).getShape().copy()
        return bossFixtures(type).filter { it.getShape().overlaps(shot) }
    }

    describe("the skull of the phase 2 capsule") {
        it("bounces a bullet at any part of the skull off a shield, and the shot touches no damageable box") {
            startPhase2()
            val health = rig.boss.getCurrentHealth()
            for (point in SKULL_POINTS) withClue("skull point $point") {
                val bullet = bulletAt(point)
                withClue("no damageable box") { touched(bullet, FixtureType.DAMAGEABLE).shouldBeEmpty() }
                val shields = touched(bullet, FixtureType.SHIELD)
                withClue("a shield") { shields.shouldNotBeEmpty() }
                val startX = if (point.first < FRAME_NES_PX / 2) 1f else -1f
                ProjectileRule(rig.services.rules).onBegin(
                    bulletFixture(bullet, FixtureType.PROJECTILE),
                    shields.first(),
                    STEP
                )
                bullet.body.preProcess()
                withClue("the shot bounces back") {
                    bullet.existenceState shouldBe EntityExistenceState.LIVE
                    (bullet.body.physics.velocity.x * startX) shouldBeLessThan 0f
                }
            }
            rig.boss.getCurrentHealth() shouldBe health
        }

        it("lets a bullet at Dr. Wily's seat touch the damageable box and no shield, and the shot damages him") {
            startPhase2()
            for (point in SEAT_POINTS) withClue("seat point $point") {
                val bullet = bulletAt(point)
                withClue("no shield") { touched(bullet, FixtureType.SHIELD).shouldBeEmpty() }
                withClue("the damageable box") { touched(bullet, FixtureType.DAMAGEABLE).shouldNotBeEmpty() }
            }
            val bullet = bulletAt(SEAT_POINTS[1])
            withClue("the boss can take damage") {
                rig.ticksUntil(2f) { rig.boss.canBeDamagedBy(bullet) } shouldBe true
            }
            val before = rig.boss.getCurrentHealth()
            bullet.body.setCenter(framePoint(SEAT_POINTS[1]))
            DamageRule { _, _ -> false }.onBegin(
                bulletFixture(bullet, FixtureType.DAMAGER),
                touched(bullet, FixtureType.DAMAGEABLE).first(),
                STEP
            )
            rig.boss.getCurrentHealth() shouldBeLessThan before
        }

        it("keeps each shield in place on the drawn skull while the capsule moves") {
            startPhase2()
            val start = rig.boss.body.getCenter(Vector2())
            val first = ArrayList<Vector2>()
            var travel = 0f
            var drift = 0f
            rig.ticksUntil(12f) {
                preProcessSprites()
                val sprite = rig.shipSprite
                val spriteCenter = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
                val offsets = bossFixtures(FixtureType.SHIELD).map { it.getShape().getCenter(Vector2()).sub(spriteCenter) }
                if (first.isEmpty()) first.addAll(offsets)
                for (i in offsets.indices) drift = maxOf(drift, offsets[i].dst(first[i]))
                travel = maxOf(travel, rig.boss.body.getCenter(Vector2()).dst(start))
                false
            }
            withClue("the capsule moved") { travel shouldBeGreaterThan 2f * ConstVals.PPM }
            withClue("the shields stayed on the art") { drift shouldBeLessThan 0.01f }
        }
    }
})
