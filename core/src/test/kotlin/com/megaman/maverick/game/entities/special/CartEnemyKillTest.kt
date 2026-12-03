package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.explosions.Disintegration
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.body.setEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f

private class CartTestEnemy(services: MegaServices) : AbstractEnemy(services) {

    val effects: Set<EnemyDeathEffect> get() = ObjectSet<EnemyDeathEffect>().also { collectDeathEffects(it) }.toSet()

    override fun defineBodyComponent(): BodyComponent = BodyComponentCreator.create(this, Body(BodyType.DYNAMIC))

    override fun defineSpritesComponent() = SpritesComponent()
}

class CartEnemyKillTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var cart: Cart
    lateinit var enemy: CartTestEnemy

    fun cartSideFixture(): IFixture {
        val out = Array<IFixture>()
        cart.body.getFixtures(out, FixtureType.SIDE)
        return out.first()
    }

    fun hitByBody(velocityX: Float) {
        cart.body.physics.velocity.x = velocityX
        cartSideFixture().receiver(Receivers.HIT_BY_BODY)!!.invoke(enemy, ProcessState.BEGIN)
    }

    beforeEach {
        engine = GameEngine(Array<GameSystem>())
        services = testServices(engine = engine)
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        cart = Cart(services)
        cart.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 2f * PPM, PPM),
                ConstKeys.FACING pairTo Facing.RIGHT.name
            )
        ) shouldBe true
        enemy = CartTestEnemy(services)
        enemy.spawn(props()) shouldBe true
        engine.update(STEP)
    }

    afterEach {
        enemy.setHealthToMax()
        engine.reset()
        MegaEntityFactory.reset()
    }

    describe("an enemy that a Cart hits") {
        it("dies and disintegrates with no item drop when the cart moves") {
            hitByBody(velocityX = 4f * PPM)

            enemy.isHealthDepleted() shouldBe true
            enemy.effects shouldBe setOf(EnemyDeathEffect.DISINTEGRATE)
        }

        it("leaves a disintegration and no item when it is destroyed after a cart kill") {
            hitByBody(velocityX = 4f * PPM)

            enemy.destroy()
            engine.update(STEP)
            engine.update(STEP)

            MegaGameEntities.getOfTag(Disintegration.TAG).size shouldBe 1
            MegaGameEntities.getOfType(EntityType.ITEM).size shouldBe 0
        }

        it("dies the same way when the cart hits the enemy's side fixture") {
            val enemySide = Fixture(enemy.body, FixtureType.SIDE, GameRectangle())
            enemySide.setEntity(enemy)
            cart.body.physics.velocity.x = 4f * PPM

            cartSideFixture().receiver(Receivers.HIT_BY_SIDE)!!.invoke(enemySide, ProcessState.BEGIN)

            enemy.isHealthDepleted() shouldBe true
            enemy.effects shouldBe setOf(EnemyDeathEffect.DISINTEGRATE)
        }

        it("stays alive and keeps its drop when the cart stands still") {
            hitByBody(velocityX = 0f)

            enemy.isHealthDepleted() shouldBe false
            enemy.effects shouldBe setOf(EnemyDeathEffect.DISINTEGRATE, EnemyDeathEffect.DROP_ITEM)
        }

        it("keeps its drop when another hit emptied its health first") {
            enemy.depleteHealth()

            hitByBody(velocityX = 4f * PPM)

            enemy.effects shouldBe setOf(EnemyDeathEffect.DISINTEGRATE, EnemyDeathEffect.DROP_ITEM)
        }

        it("drops an item again in its next life") {
            hitByBody(velocityX = 4f * PPM)
            enemy.destroy()
            engine.update(STEP)

            enemy.spawn(props()) shouldBe true
            engine.update(STEP)

            enemy.isHealthDepleted() shouldBe false
            enemy.effects shouldBe setOf(EnemyDeathEffect.DISINTEGRATE, EnemyDeathEffect.DROP_ITEM)
        }
    }
})
