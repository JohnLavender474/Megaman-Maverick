package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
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
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.MegaGameEntities
import com.maverick.game.engine.entities.special.CartV2
import com.maverick.game.engine.entities.explosions.Disintegration
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.contracts.EnemyDeathOutcome
import com.maverick.game.engine.testServices
import com.megaman.maverick.game.titles.MaverickTitle
import com.maverick.game.engine.world.body.BodyComponentCreator
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.Receivers
import com.maverick.game.engine.world.body.receiver
import com.maverick.game.engine.world.body.setEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f

private class CartTestEnemy(services: MegaServices) : AbstractEnemy(services) {

    val outcome get() = deathOutcome()

    override fun defineBodyComponent(): BodyComponent = BodyComponentCreator.create(this, Body(BodyType.DYNAMIC))

    override fun defineSpritesComponent() = SpritesComponent()
}

class CartV2EnemyKillTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var cart: CartV2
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
        services = testServices(engine = engine, titleEntityRules = MaverickTitle)
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        cart = CartV2(services)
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

    describe("an enemy that a CartV2 hits") {
        it("dies and disintegrates with no item drop when the cart moves") {
            hitByBody(velocityX = 4f * PPM)

            enemy.isHealthDepleted() shouldBe true
            enemy.outcome shouldBe EnemyDeathOutcome.DISINTEGRATE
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
            enemy.outcome shouldBe EnemyDeathOutcome.DISINTEGRATE
        }

        it("stays alive and keeps its drop when the cart stands still") {
            hitByBody(velocityX = 0f)

            enemy.isHealthDepleted() shouldBe false
            enemy.outcome shouldBe EnemyDeathOutcome.DISINTEGRATE_AND_DROP
        }

        it("keeps its drop when another hit emptied its health first") {
            enemy.depleteHealth()

            hitByBody(velocityX = 4f * PPM)

            enemy.outcome shouldBe EnemyDeathOutcome.DISINTEGRATE_AND_DROP
        }

        it("drops an item again in its next life") {
            hitByBody(velocityX = 4f * PPM)
            enemy.destroy()
            engine.update(STEP)

            enemy.spawn(props()) shouldBe true
            engine.update(STEP)

            enemy.isHealthDepleted() shouldBe false
            enemy.outcome shouldBe EnemyDeathOutcome.DISINTEGRATE_AND_DROP
        }
    }
})
