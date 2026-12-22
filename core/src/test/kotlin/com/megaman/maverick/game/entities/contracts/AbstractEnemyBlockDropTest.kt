package com.megaman.maverick.game.entities.contracts

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.CollideDownOnlyBlock
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f
private const val VIEW_SIZE = 64f
private const val GRAVITY = -37.5f

private class BlockDropEnemy(services: MegaServices, private val bodyType: BodyType) : AbstractEnemy(services) {

    var droppedItem: Boolean? = null

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        super.collectDeathEffects(out)
        droppedItem = out.contains(EnemyDeathEffect.DROP_ITEM)
        out.clear()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(bodyType)
        body.setSize(PPM, PPM)
        if (bodyType == BodyType.DYNAMIC) body.physics.gravity.set(0f, GRAVITY * PPM)
        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY))
    }

    override fun defineSpritesComponent() = SpritesComponent()
}

class AbstractEnemyBlockDropTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    fun step(cycles: Int = 1) = repeat(cycles) { engine.update(STEP) }

    beforeEach {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = STEP,
            worldContainerSupplier = { services.levelState.worldContainer },
            contactListener = ContactRuleDispatcher(megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply { add(worldSystem) })
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(
                OrthographicCamera().apply {
                    viewportWidth = VIEW_SIZE * PPM
                    viewportHeight = VIEW_SIZE * PPM
                }
            )
        )
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun spawnBlock(block: Block, x: Float, y: Float, width: Float, height: Float) {
        block.spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, y * PPM, width * PPM, height * PPM))
        ) shouldBe true
    }

    fun spawnEnemy(centerX: Float, centerY: Float, type: BodyType = BodyType.DYNAMIC): BlockDropEnemy {
        val enemy = BlockDropEnemy(
            services = services,
            bodyType = type
        )
        enemy.spawn(props(ConstKeys.POSITION pairTo Vector2(centerX * PPM, centerY * PPM))) shouldBe true
        return enemy
    }

    fun kill(enemy: BlockDropEnemy): Boolean? {
        enemy.depleteHealth()
        enemy.destroy()
        step()
        return enemy.droppedItem
    }

    describe("the item drop of an enemy that dies at a block") {
        it("stays on for an enemy that stands on a floor, although its body touches the floor") {
            spawnBlock(
                block = Block(services),
                x = -4f,
                y = -1f,
                width = 8f,
                height = 1f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0.5f)
            step(10)

            enemy.body.isSensing(BodySense.BODY_TOUCHING_BLOCK) shouldBe true
            kill(enemy) shouldBe true
        }

        it("stays on for an enemy whose side is in a wall and whose center is not") {
            spawnBlock(
                block = Block(services),
                x = 0.25f,
                y = -4f,
                width = 4f,
                height = 8f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0f, type = BodyType.ABSTRACT)
            step(2)

            enemy.body.isSensing(BodySense.BODY_TOUCHING_BLOCK) shouldBe true
            kill(enemy) shouldBe true
        }

        it("turns off for an enemy whose center is inside a block") {
            spawnBlock(
                block = Block(services),
                x = -0.25f,
                y = -4f,
                width = 4f,
                height = 8f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0f, type = BodyType.ABSTRACT)
            step(2)

            kill(enemy) shouldBe false
        }

        it("stays on for an enemy that fell into a floor less deep than an item is high") {
            spawnBlock(
                block = Block(services),
                x = -4f,
                y = -4f,
                width = 8f,
                height = 4.25f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0f, type = BodyType.ABSTRACT)
            step(2)

            kill(enemy) shouldBe true
        }

        it("takes the side against the gravity as the way out of the floor") {
            services.gravity.direction = Direction.LEFT
            spawnBlock(
                block = Block(services),
                x = -0.25f,
                y = -4f,
                width = 4f,
                height = 8f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0f, type = BodyType.ABSTRACT)
            step(2)

            kill(enemy) shouldBe true
        }

        it("stays on inside a one-way platform, which an item falls through") {
            spawnBlock(
                block = CollideDownOnlyBlock(services),
                x = -4f,
                y = -0.5f,
                width = 8f,
                height = 1f
            )
            val enemy = spawnEnemy(centerX = 0f, centerY = 0f, type = BodyType.ABSTRACT)
            step(2)

            kill(enemy) shouldBe true
        }
    }
})
