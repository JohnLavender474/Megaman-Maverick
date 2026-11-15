package com.megaman.maverick.game.world.contacts.rules

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.points.Points
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.KibboHammer
import com.megaman.maverick.game.entities.projectiles.MagmaMeteor
import com.megaman.maverick.game.entities.projectiles.MagmaOrb
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify

private open class TestDeathProjectile(services: MegaServices, override val explodesOnDeathFixture: Boolean) :
    AbstractProjectile(services) {

    var explosions = 0

    override fun explodeAndDie(vararg params: Any?) {
        explosions++
    }

    override fun defineBodyComponent(): BodyComponent = throw UnsupportedOperationException()

    override fun defineSpritesComponent(): SpritesComponent = throw UnsupportedOperationException()
}

private class TestDamageableProjectile(services: MegaServices) : TestDeathProjectile(services, false), IHealthEntity,
    IDamageableEntity {

    override val invincible = false

    init {
        addComponent(PointsComponent(ConstKeys.HEALTH pairTo Points(0, 30, 30)))
    }
}

private class TestHealthEntity(services: MegaServices) : MegaGameEntity(services), IHealthEntity, IDamageableEntity {

    override val invincible = false

    init {
        addComponent(PointsComponent(ConstKeys.HEALTH pairTo Points(0, 30, 30)))
    }

    override fun getType() = EntityType.ENEMY
}

class DeathRuleTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    fun deathFixture(): Fixture {
        val death = mockk<MegaGameEntity>(relaxed = true)
        val fixture = Fixture(Body(BodyType.ABSTRACT), FixtureType.DEATH)
        fixture.putProperty(ConstKeys.ENTITY, death)
        return fixture
    }

    fun bodyFixtureOf(entity: MegaGameEntity): Fixture {
        val fixture = Fixture(Body(BodyType.ABSTRACT), FixtureType.BODY)
        fixture.putProperty(ConstKeys.ENTITY, entity)
        return fixture
    }

    beforeEach {
        engine = mockk(relaxed = true)
        services = testServices(engine = engine)
    }

    describe("DeathRule") {
        it("does not explode or destroy a projectile that does not opt in") {
            val projectile = TestDeathProjectile(services, explodesOnDeathFixture = false)
            DeathRule.onBegin(deathFixture(), bodyFixtureOf(projectile), 0f)
            DeathRule.onContinue(deathFixture(), bodyFixtureOf(projectile), 0f)
            projectile.explosions shouldBe 0
            verify(exactly = 0) { engine.destroy(any()) }
        }

        it("explodes a projectile that opts in") {
            val projectile = TestDeathProjectile(services, explodesOnDeathFixture = true)
            DeathRule.onBegin(deathFixture(), bodyFixtureOf(projectile), 0f)
            projectile.explosions shouldBe 1
        }

        it("depletes the health of a damageable projectile and does not explode it") {
            val projectile = TestDamageableProjectile(services)
            DeathRule.onBegin(deathFixture(), bodyFixtureOf(projectile), 0f)
            projectile.getCurrentHealth() shouldBe 0
            projectile.explosions shouldBe 0
        }

        it("keeps the health of a non-projectile that opts out with the entity property") {
            val entity = TestHealthEntity(services)
            entity.putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)
            DeathRule.onBegin(deathFixture(), bodyFixtureOf(entity), 0f)
            entity.getCurrentHealth() shouldBe 30
        }

        it("depletes the health of a non-projectile with no opt-out") {
            val entity = TestHealthEntity(services)
            DeathRule.onBegin(deathFixture(), bodyFixtureOf(entity), 0f)
            entity.getCurrentHealth() shouldBe 0
        }
    }

    describe("explodesOnDeathFixture") {
        it("is false for a projectile that does not opt in") {
            KibboHammer(services).explodesOnDeathFixture shouldBe false
        }

        it("is true for the lava projectiles") {
            MagmaMeteor(services).explodesOnDeathFixture shouldBe true
            Fireball(services).explodesOnDeathFixture shouldBe true
            MagmaOrb(services).explodesOnDeathFixture shouldBe true
            MagmaWave(services).explodesOnDeathFixture shouldBe true
        }
    }
})
