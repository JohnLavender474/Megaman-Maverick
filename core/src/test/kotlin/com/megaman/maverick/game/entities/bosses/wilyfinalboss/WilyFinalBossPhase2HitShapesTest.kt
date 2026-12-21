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

/** Frame points on the skull: the top cap, the left and right horns, the face, the jaw just above the enclosure. */
private val SKULL_POINTS = listOf(64 to 22, 14 to 40, 114 to 40, 64 to 42, 30 to 34, 98 to 48, 64 to 53)

/**
 * Frame points on the enclosure that holds Dr. Wily: Dr. Wily, the top rail's corners, the posts, the console, the
 * left and right spikes, the lip between the spikes.
 */
private val SEAT_POINTS = listOf(
    64 to 66, 44 to 59, 84 to 59, 46 to 68, 82 to 68, 64 to 80, 46 to 88, 82 to 88, 64 to 86
)

/** Frame points outside the enclosure, under the skull: the left and right barrels, the round port, the skirt. */
private val OUTSIDE_POINTS = listOf(24 to 68, 104 to 68, 64 to 99, 46 to 99, 82 to 99)

/** The band around the edge between the skull and the enclosure (frame rows), and its columns. */
private const val SEAM_TOP = 52f
private const val SEAM_BOTTOM = 60f
private const val SEAM_LEFT = 40f
private const val SEAM_RIGHT = 88f

class WilyFinalBossPhase2HitShapesTest : DescribeSpec({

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
    fun framePoint(x: Float, y: Float): Vector2 {
        preProcessSprites()
        val sprite = rig.shipSprite
        val px = sprite.width / FRAME_NES_PX
        return Vector2(sprite.x + x * px, sprite.y + (FRAME_NES_PX - y) * px)
    }

    fun framePoint(point: Pair<Int, Int>) = framePoint(
        x = point.first.toFloat(),
        y = point.second.toFloat()
    )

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

    fun damages(point: Pair<Int, Int>) {
        val bullet = bulletAt(point)
        withClue("the boss can take damage") {
            rig.ticksUntil(2f) { rig.boss.canBeDamagedBy(bullet) } shouldBe true
        }
        val before = rig.boss.getCurrentHealth()
        bullet.body.setCenter(framePoint(point))
        DamageRule { _, _ -> false }.onBegin(
            bulletFixture(bullet, FixtureType.DAMAGER),
            touched(bullet, FixtureType.DAMAGEABLE).first(),
            STEP
        )
        rig.boss.getCurrentHealth() shouldBeLessThan before
    }

    describe("the hit shapes of the phase 2 capsule") {
        it("bounces a bullet at any part of the skull off a shield, and the shot touches no damageable shape") {
            startPhase2()
            val health = rig.boss.getCurrentHealth()
            for (point in SKULL_POINTS) withClue("skull point $point") {
                val bullet = bulletAt(point)
                withClue("no damageable shape") { touched(bullet, FixtureType.DAMAGEABLE).shouldBeEmpty() }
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

        it("lets a bullet at any part of the enclosure, spikes included, touch a damageable shape and no shield, and it damages") {
            startPhase2()
            for (point in SEAT_POINTS) withClue("enclosure point $point") {
                val bullet = bulletAt(point)
                withClue("no shield") { touched(bullet, FixtureType.SHIELD).shouldBeEmpty() }
                withClue("a damageable shape") { touched(bullet, FixtureType.DAMAGEABLE).shouldNotBeEmpty() }
            }
            damages(SEAT_POINTS[0])
        }

        it("gives the barrels, the round port and the skirt under the enclosure no damageable shape") {
            startPhase2()
            for (point in OUTSIDE_POINTS) withClue("outside point $point") {
                touched(bulletAt(point), FixtureType.DAMAGEABLE).shouldBeEmpty()
            }
        }

        it("leaves no gap and no overlap between the skull's shields and the enclosure's damageable shapes") {
            startPhase2()
            val shields = bossFixtures(FixtureType.SHIELD).map { it.getShape().copy() }
            val damageables = bossFixtures(FixtureType.DAMAGEABLE).map { it.getShape().copy() }
            for (shield in shields) for (damageable in damageables) withClue("$shield and $damageable") {
                shield.overlaps(damageable) shouldBe false
            }
            val gaps = ArrayList<String>()
            var y = SEAM_TOP
            while (y <= SEAM_BOTTOM) {
                var x = SEAM_LEFT + 0.25f
                while (x < SEAM_RIGHT) {
                    val point = framePoint(x = x, y = y)
                    if (shields.none { it.contains(point) } && damageables.none { it.contains(point) })
                        gaps.add("($x, $y)")
                    x += 0.5f
                }
                y += 0.25f
            }
            gaps.shouldBeEmpty()
        }

        it("damages with a bullet that touches a shield and a damageable shape at once") {
            startPhase2()
            val seam = 64 to WilyCapsuleHitShapes.SEAT_TOP
            val bullet = bulletAt(seam)
            withClue("a shield") { touched(bullet, FixtureType.SHIELD).shouldNotBeEmpty() }
            withClue("a damageable shape") { touched(bullet, FixtureType.DAMAGEABLE).shouldNotBeEmpty() }
            damages(seam)
        }

        it("keeps each shape in place on the drawn capsule while the capsule moves") {
            startPhase2()
            val start = rig.boss.body.getCenter(Vector2())
            val first = ArrayList<Vector2>()
            var travel = 0f
            var drift = 0f
            rig.ticksUntil(12f) {
                preProcessSprites()
                val sprite = rig.shipSprite
                val spriteCenter = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
                val offsets = (bossFixtures(FixtureType.SHIELD) + bossFixtures(FixtureType.DAMAGEABLE))
                    .map { it.getShape().getCenter(Vector2()).sub(spriteCenter) }
                if (first.isEmpty()) first.addAll(offsets)
                for (i in offsets.indices) drift = maxOf(drift, offsets[i].dst(first[i]))
                travel = maxOf(travel, rig.boss.body.getCenter(Vector2()).dst(start))
                false
            }
            withClue("the capsule moved") { travel shouldBeGreaterThan 2f * ConstVals.PPM }
            withClue("the shapes stayed on the art") { drift shouldBeLessThan 0.01f }
        }
    }
})
