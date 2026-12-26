package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.contacts.rules.DamageRule
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val HOVER_KEY = "phase_1/hover"
private const val TOLERANCE = 0.5f
private const val NES = ConstVals.GAME_PX_PER_NES_PX
private const val HULL_ABOVE_BODY = 0.5f
private const val WING_OFFSET = 6f

/** A copy of an active fixture's shape, with its type, read after a tick. */
private class Box(val fixture: IFixture, val shape: IGameShape2D)

class WilyFinalBossHoverHitboxesTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    /** Ticks to the first hover, then one tick more with the ship still, so the shapes set in preProcess hold. */
    fun startStillHover() {
        rig.landPlayers()
        rig.spawnBoss()
        withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == HOVER_KEY } shouldBe true }
        withClue("the ship stops") { rig.ticksUntil(2f) { rig.boss.body.physics.velocity.isZero } shouldBe true }
        rig.tick()
    }

    fun activeBoxes(vararg types: FixtureType): List<Box> {
        val out = Array<IFixture>()
        rig.boss.body.getFixtures(out, *types)
        return out.filter { it.isActive() }.map {
            Box(
                fixture = it,
                shape = it.getShape().copy()
            )
        }
    }

    fun projectileFixture(bullet: Bullet): IFixture {
        val out = Array<IFixture>()
        bullet.body.getFixtures(out, FixtureType.PROJECTILE)
        return out.single()
    }

    fun bossBoxesHitBy(shape: IGameShape2D, vararg types: FixtureType) =
        activeBoxes(*types).filter { it.shape.overlaps(shape) }

    describe("hover fixtures") {
        it("puts a damager on each box of the front view, and a shield on the pods and wings, around the hull") {
            startStillHover()
            val hull = rig.boss.body.getCenter(Vector2()).add(0f, HULL_ABOVE_BODY * T)
            val table = WilyShipHitboxes.hover(jawStep = 0)
            for (type in listOf(FixtureType.DAMAGER, FixtureType.SHIELD)) withClue(type) {
                val expected = table.filter { type == FixtureType.DAMAGER || it.hasShield }
                val boxes = activeBoxes(type).map { it.shape as GameRectangle }
                boxes shouldHaveSize expected.size
                for (part in expected) withClue("art x ${part.minX}..${part.maxX}, y ${part.minY}..${part.maxY}") {
                    boxes.count { box ->
                        abs(box.getX() - hull.x - part.minX * NES) <= TOLERANCE &&
                            abs(box.getY() - hull.y - part.minY * NES) <= TOLERANCE &&
                            abs(box.getMaxX() - hull.x - part.maxX * NES) <= TOLERANCE &&
                            abs(box.getMaxY() - hull.y - part.maxY * NES) <= TOLERANCE
                    } shouldBe 1
                }
            }
        }

        it("leaves the head open: no shield touches it") {
            startStillHover()
            val head = activeBoxes(FixtureType.DAMAGEABLE).single().shape
            activeBoxes(FixtureType.SHIELD).filter { it.shape.overlaps(head) }.shouldBeEmpty()
        }
    }

    describe("hover contacts") {
        fun bounces(position: Vector2, trajectory: Vector2) {
            val bullet = rig.spawnBullet(
                position = position,
                trajectory = trajectory
            )
            val shot = projectileFixture(bullet)
            val hits = bossBoxesHitBy(shot.getShape().copy(), FixtureType.SHIELD, FixtureType.DAMAGEABLE)
            withClue("the shot touches no damageable box") {
                hits.filter { it.fixture.getType() == FixtureType.DAMAGEABLE }.shouldBeEmpty()
            }
            val shields = hits.filter { it.fixture.getType() == FixtureType.SHIELD }
            withClue("the shot touches a shield") { shields.shouldNotBeEmpty() }

            ProjectileRule(rig.services.rules).onBegin(
                a = shot,
                b = shields.first().fixture,
                delta = STEP
            )
            bullet.body.preProcess()
            withClue("the shot bounces back and up") {
                bullet.existenceState shouldBe EntityExistenceState.LIVE
                (bullet.body.physics.velocity.x * trajectory.x) shouldBeLessThan 0f
                bullet.body.physics.velocity.y shouldBeGreaterThan 0f
            }
        }

        it("bounces a bullet shot right at the outer left pod off a shield") {
            startStillHover()
            val body = rig.boss.body
            bounces(
                position = Vector2(body.getX() - 0.5f * T, body.getY() + 0.5f * T),
                trajectory = Vector2(MegamanValues.BULLET_VEL * T, 0f)
            )
        }

        it("bounces a bullet shot left at the right wing off a shield") {
            startStillHover()
            val center = rig.boss.body.getCenter(Vector2())
            bounces(
                position = Vector2(center.x + (WING_OFFSET + 1f) * T, center.y),
                trajectory = Vector2(-MegamanValues.BULLET_VEL * T, 0f)
            )
        }

        it("damages a player who touches the outer left pod") {
            startStillHover()
            val body = rig.boss.body
            val player = rig.players[0]
            player.body.setCenter(
                x = body.getX() - 0.6f * T,
                y = body.getY() + 0.4f * T
            )
            val touch = Fixture(
                body = player.body,
                type = FixtureType.DAMAGEABLE,
                rawShape = GameRectangle().setSize(
                    width = player.body.getWidth(),
                    height = player.body.getHeight()
                )
            ).setEntity(player)
            val damagers = bossBoxesHitBy(touch.getShape().copy(), FixtureType.DAMAGER)
            withClue("the player touches a damager") { damagers.shouldNotBeEmpty() }

            val before = player.getCurrentHealth()
            DamageRule { _, _ -> false }.onBegin(
                a = damagers.first().fixture,
                b = touch,
                delta = STEP
            )
            player.getCurrentHealth() shouldBeLessThan before
        }
    }
})
