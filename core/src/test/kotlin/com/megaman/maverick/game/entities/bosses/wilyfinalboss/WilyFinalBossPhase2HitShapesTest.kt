package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.EntityExistenceState
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.DamageRule
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

/** Frame points on the skull: the top cap, the left and right horns, the face, the jaw just above the enclosure. */
private val SKULL_POINTS = listOf(64 to 22, 14 to 40, 114 to 40, 64 to 42, 30 to 34, 98 to 48, 64 to 53)

/**
 * Frame points on the enclosure that holds Dr. Wily: Dr. Wily, the top rail's corners, the posts, the console, the
 * left and right spikes, the lip between the spikes.
 */
private val SEAT_POINTS = listOf(
    64 to 66, 44 to 59, 84 to 59, 46 to 68, 82 to 68, 64 to 80, 46 to 88, 82 to 88, 64 to 85
)

/** Frame points on the skirt under the enclosure: shields, not barrels. */
private val SKIRT_POINTS = listOf(64 to 91, 46 to 95, 82 to 95, 64 to 99, 50 to 99, 78 to 99, 64 to 102)

/** Frame points outside the enclosure, under the skull: the left and right barrels, the skirt. */
private val OUTSIDE_POINTS = listOf(24 to 68, 104 to 68, 64 to 99, 46 to 99, 82 to 99)

/** The middle of the drawn flame of each jet, under the skirt: the hull has no damager there. */
private val LEFT_JET_FLAME = 50 to 113
private val RIGHT_JET_FLAME = 78 to 113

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

    fun damages(point: Pair<Int, Int>) {
        val bullet = rig.bulletAt(point)
        withClue("the boss can take damage") {
            rig.ticksUntil(2f) { rig.boss.canBeDamagedBy(bullet) } shouldBe true
        }
        val before = rig.boss.getCurrentHealth()
        bullet.body.setCenter(rig.framePoint(point))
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

    describe("the hit shapes of the phase 2 capsule") {
        it("bounces a bullet at the skull or the skirt off a shield, and the shot touches no damageable shape") {
            startPhase2()
            val health = rig.boss.getCurrentHealth()
            for (point in SKULL_POINTS + SKIRT_POINTS) withClue("shield point $point") {
                val bullet = rig.bulletAt(point)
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
                withClue("a shield") { shields.shouldNotBeEmpty() }
                val startX = if (point.first < CAPSULE_FRAME_NES_PX / 2) 1f else -1f
                ProjectileRule(rig.services.rules).onBegin(
                    a = bulletFixture(
                        bullet = bullet,
                        type = FixtureType.PROJECTILE
                    ),
                    b = shields.first(),
                    delta = STEP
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
                val bullet = rig.bulletAt(point)
                withClue("no shield") {
                    rig.touched(
                        bullet = bullet,
                        type = FixtureType.SHIELD
                    ).shouldBeEmpty()
                }
                withClue("a damageable shape") {
                    rig.touched(
                        bullet = bullet,
                        type = FixtureType.DAMAGEABLE
                    ).shouldNotBeEmpty()
                }
            }
            damages(SEAT_POINTS[0])
        }

        it("gives the barrels and the skirt no damageable shape") {
            startPhase2()
            for (point in OUTSIDE_POINTS) withClue("outside point $point") {
                rig.touched(
                    bullet = rig.bulletAt(point),
                    type = FixtureType.DAMAGEABLE
                ).shouldBeEmpty()
            }
        }

        it("leaves no gap and no overlap between the skull's shields and the enclosure's damageable shapes") {
            startPhase2()
            val shields = rig.capsuleFixtures(FixtureType.SHIELD).map { it.getShape().copy() }
            val damageables = rig.capsuleFixtures(FixtureType.DAMAGEABLE).map { it.getShape().copy() }
            for (shield in shields) for (damageable in damageables) withClue("$shield and $damageable") {
                shield.overlaps(damageable) shouldBe false
            }
            val gaps = ArrayList<String>()
            var y = SEAM_TOP
            while (y <= SEAM_BOTTOM) {
                var x = SEAM_LEFT + 0.25f
                while (x < SEAM_RIGHT) {
                    val point = rig.framePoint(
                        x = x,
                        y = y
                    )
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
            val bullet = rig.bulletAt(seam)
            withClue("a shield") {
                rig.touched(
                    bullet = bullet,
                    type = FixtureType.SHIELD
                ).shouldNotBeEmpty()
            }
            withClue("a damageable shape") {
                rig.touched(
                    bullet = bullet,
                    type = FixtureType.DAMAGEABLE
                ).shouldNotBeEmpty()
            }
            damages(seam)
        }

        it("keeps each shape in place on the drawn capsule while the capsule moves") {
            startPhase2()
            val start = rig.boss.body.getCenter(Vector2())
            val first = ArrayList<Vector2>()
            var travel = 0f
            var drift = 0f
            rig.ticksUntil(12f) {
                rig.preProcessShipSprites()
                val sprite = rig.shipSprite
                val spriteCenter = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
                val offsets = (rig.capsuleFixtures(FixtureType.SHIELD) + rig.capsuleFixtures(FixtureType.DAMAGEABLE))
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

    it("hurts with its jet flames exactly while they are drawn, and cuts them in a walk and a slingshot") {
        startPhase2()
        repeat(10) { rig.hitWithBullet() shouldBe true }
        fun hurtsAtFlame(point: Pair<Int, Int>) = rig.damagersAt(
            point = point,
            entity = rig.boss
        ).isNotEmpty()
        fun drawn() = rig.bossSprite(WilyFinalBoss.CAPSULE_JET_LEFT)?.hidden == false
        val seen = HashSet<Pair<String, Boolean>>()
        var drawnBefore = drawn()
        rig.ticksUntil(150f) {
            val hurts = hurtsAtFlame(LEFT_JET_FLAME)
            hurtsAtFlame(RIGHT_JET_FLAME) shouldBe hurts
            withClue("${rig.phase2State} at ${rig.tickIndex}") { (hurts == drawn() || hurts == drawnBefore) shouldBe true }
            seen.add(rig.phase2State to hurts)
            drawnBefore = drawn()
            false
        }
        seen shouldContainAll listOf("HOVER" to true, "CHARGE" to true, "WALK" to false, "SLINGSHOT" to false)
    }
})
