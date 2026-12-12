package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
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
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val HOVER_KEY = "phase_1/hover"
private const val TOLERANCE = 0.01f
private const val THRUSTER_WIDTH = 2f
private const val THRUSTER_HEIGHT = 3f
private const val WING_WIDTH = 3f
private const val WING_HEIGHT = 1.5f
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
        return out.filter { it.isActive() }.map { Box(it, it.getShape().copy()) }
    }

    fun rectangles(type: FixtureType, width: Float, height: Float) = activeBoxes(type)
        .map { it.shape }
        .filterIsInstance<GameRectangle>()
        .filter { it.getWidth() == width * T && it.getHeight() == height * T }

    fun centerXs(type: FixtureType, width: Float, height: Float) =
        rectangles(type, width, height).map { it.getCenter(Vector2()).x }.sorted()

    fun projectileFixture(bullet: Bullet): IFixture {
        val out = Array<IFixture>()
        bullet.body.getFixtures(out, FixtureType.PROJECTILE)
        return out.single()
    }

    fun bossBoxesHitBy(shape: IGameShape2D, vararg types: FixtureType) =
        activeBoxes(*types).filter { it.shape.overlaps(shape) }

    describe("hover fixtures") {
        it("puts a thruster damager and a thruster shield on each pod: left at the body's left edge, right at its right edge") {
            startStillHover()
            val body = rig.boss.body
            val expected = listOf(body.getX(), body.getMaxX())
            for (type in listOf(FixtureType.DAMAGER, FixtureType.SHIELD)) withClue("$type thruster boxes") {
                val boxes = rectangles(type, THRUSTER_WIDTH, THRUSTER_HEIGHT)
                boxes shouldHaveSize 2
                val xs = centerXs(type, THRUSTER_WIDTH, THRUSTER_HEIGHT)
                xs[0] shouldBe (expected[0] plusOrMinus TOLERANCE)
                xs[1] shouldBe (expected[1] plusOrMinus TOLERANCE)
                boxes.forEach { it.getMaxY() shouldBe ((body.getMaxY() - T) plusOrMinus TOLERANCE) }
            }
        }

        it("puts a wing damager and a wing shield on each wing, 6 tiles left and right of the body center") {
            startStillHover()
            val centerX = rig.boss.body.getCenter(Vector2()).x
            for (type in listOf(FixtureType.DAMAGER, FixtureType.SHIELD)) withClue("$type wing boxes") {
                val xs = centerXs(type, WING_WIDTH, WING_HEIGHT)
                xs shouldHaveSize 2
                xs[0] shouldBe ((centerX - WING_OFFSET * T) plusOrMinus TOLERANCE)
                xs[1] shouldBe ((centerX + WING_OFFSET * T) plusOrMinus TOLERANCE)
            }
        }
    }

    describe("hover contacts") {
        fun bounces(position: Vector2, trajectory: Vector2) {
            val bullet = rig.spawnBullet(position, trajectory)
            val shot = projectileFixture(bullet)
            val hits = bossBoxesHitBy(shot.getShape().copy(), FixtureType.SHIELD, FixtureType.DAMAGEABLE)
            withClue("the shot touches no damageable box") {
                hits.filter { it.fixture.getType() == FixtureType.DAMAGEABLE }.shouldBeEmpty()
            }
            val shields = hits.filter { it.fixture.getType() == FixtureType.SHIELD }
            withClue("the shot touches a shield") { shields.shouldNotBeEmpty() }

            ProjectileRule(rig.services.rules).onBegin(shot, shields.first().fixture, STEP)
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
                Vector2(body.getX() - 0.5f * T, body.getY() + 0.5f * T),
                Vector2(MegamanValues.BULLET_VEL * T, 0f)
            )
        }

        it("bounces a bullet shot left at the right wing off a shield") {
            startStillHover()
            val center = rig.boss.body.getCenter(Vector2())
            bounces(
                Vector2(center.x + (WING_OFFSET + 1f) * T, center.y),
                Vector2(-MegamanValues.BULLET_VEL * T, 0f)
            )
        }

        it("damages a player who touches the outer left pod") {
            startStillHover()
            val body = rig.boss.body
            val player = rig.players[0]
            player.body.setCenter(body.getX() - 0.6f * T, body.getY() + 0.4f * T)
            val touch = Fixture(
                player.body,
                FixtureType.DAMAGEABLE,
                GameRectangle().setSize(player.body.getWidth(), player.body.getHeight())
            ).setEntity(player)
            val damagers = bossBoxesHitBy(touch.getShape().copy(), FixtureType.DAMAGER)
            withClue("the player touches a damager") { damagers.shouldNotBeEmpty() }

            val before = player.getCurrentHealth()
            DamageRule { _, _ -> false }.onBegin(damagers.first().fixture, touch, STEP)
            player.getCurrentHealth() shouldBeLessThan before
        }
    }
})
