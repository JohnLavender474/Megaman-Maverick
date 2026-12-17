package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.util.Random

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val GRAIN = SandGrainArt.SIZE
private const val PILE_LEFT = 6f * PPM
private const val PILE_BOTTOM = 4f * PPM
private const val PILE_COLUMNS = 32
private const val PILE_ROWS = 12
private const val FULL_PILE = 252

private fun stubGrainAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 64
    every { texture.height } returns 64
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion("Decor/grain") } returns AtlasRegion(texture, 0, 0, 6, 2)
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

private class PileTestFeet(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val feet = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * PPM, 0.25f * PPM))
        feet.offsetFromBodyAttachment.y = -0.75f * PPM
        body.addFixture(feet)
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setPosition(position.x * PPM, position.y * PPM)
        body.physics.velocity.set(spawnProps.get(ConstKeys.VELOCITY, Vector2::class)!!).scl(PPM)
    }

    override fun getType() = EntityType.SPECIAL
}

private fun fullMound(seed: Long = 1L): SandPileGrains {
    val grains = SandPileGrains(SeededRandom(Random(seed)))
    grains.reset(
        pileLeft = PILE_LEFT,
        pileColumns = PILE_COLUMNS,
        pileBottom = PILE_BOTTOM,
        maxRows = PILE_ROWS
    )
    return grains
}

private fun SandPileGrains.settle() = repeat(Math.round(SandPileGrains.KICKED_LIFE / STEP) + 1) { update(STEP) }

class SandPileTest : DescribeSpec({

    describe("the grains of a pile") {

        it("start as a mound with 45-degree sides and a flat top at its height") {
            val grains = fullMound()
            (0 until PILE_COLUMNS).map { grains.pileHeight(it) } shouldBe
                (1..12).toList() + List(8) { 12 } + (12 downTo 1).toList()
            grains.pileTotal shouldBe FULL_PILE
        }

        it("do nothing for a toucher that stands, walks slowly or touches outside the footprint") {
            val grains = fullMound()
            grains.kick(
                left = PILE_LEFT + 8f * GRAIN,
                right = PILE_LEFT + 16f * GRAIN,
                velocityX = 0f,
                velocityY = 0f
            ) shouldBe 0
            grains.kick(
                left = PILE_LEFT + 8f * GRAIN,
                right = PILE_LEFT + 16f * GRAIN,
                velocityX = SandPileGrains.MIN_KICK_SPEED / 2f,
                velocityY = 0f
            ) shouldBe 0
            grains.kick(
                left = PILE_LEFT - 2f * PPM,
                right = PILE_LEFT - PPM,
                velocityX = SandPileGrains.FULL_KICK_SPEED,
                velocityY = -2f * SandPileGrains.LANDING_SPEED
            ) shouldBe 0
            grains.pileTotal shouldBe FULL_PILE
            grains.kicked.count shouldBe 0
        }

        it("take grains off the columns under a runner and throw them up and ahead of its move") {
            listOf(1f, -1f).forEach { direction ->
                val grains = fullMound()
                val taken = grains.kick(
                    left = PILE_LEFT + 12f * GRAIN,
                    right = PILE_LEFT + 20f * GRAIN,
                    velocityX = direction * SandPileGrains.FULL_KICK_SPEED,
                    velocityY = 0f
                )
                taken shouldBe 9 * SandPileGrains.MAX_ROWS_PER_KICK
                grains.pileTotal shouldBe FULL_PILE - taken
                (12..20).map { grains.pileHeight(it) } shouldBe List(9) { 12 - SandPileGrains.MAX_ROWS_PER_KICK }
                grains.kicked.count shouldBe taken
                for (i in 0 until grains.kicked.count) withClue("grain $i, direction $direction") {
                    (grains.kicked.velocityX[i] * direction) shouldBeGreaterThan 0f
                    grains.kicked.velocityY[i] shouldBeGreaterThan 0f
                }
            }
        }

        it("take more grains, from a wider stretch, and throw them to both sides at a landing") {
            val run = fullMound().kick(
                left = PILE_LEFT + 12f * GRAIN,
                right = PILE_LEFT + 20f * GRAIN,
                velocityX = SandPileGrains.MIN_KICK_SPEED,
                velocityY = 0f
            )
            val grains = fullMound()
            val landing = grains.kick(
                left = PILE_LEFT + 12f * GRAIN,
                right = PILE_LEFT + 20f * GRAIN,
                velocityX = 0f,
                velocityY = -2f * SandPileGrains.LANDING_SPEED
            )
            landing shouldBeGreaterThan run
            grains.pileHeight(12 - SandPileGrains.LANDING_REACH) shouldBeLessThan 12
            val left = (0 until grains.kicked.count).count { grains.kicked.velocityX[it] < 0f }
            left shouldBeGreaterThan 0
            left shouldBeLessThan grains.kicked.count
        }

        it("end every kicked grain at the floor or its life, and never grow back") {
            val grains = fullMound()
            grains.kick(
                left = PILE_LEFT,
                right = PILE_LEFT + PILE_COLUMNS * GRAIN,
                velocityX = 0f,
                velocityY = -2f * SandPileGrains.LANDING_SPEED
            )
            val left = grains.pileTotal
            left shouldBeLessThan FULL_PILE
            grains.settle()
            grains.kicked.count shouldBe 0
            repeat(Math.round(10f / STEP)) { grains.update(STEP) }
            grains.pileTotal shouldBe left
        }

        it("throw no grain past the buffer: a kick while it is full takes the grains off and drops them") {
            val grains = fullMound()
            repeat(10) {
                grains.kick(
                    left = PILE_LEFT,
                    right = PILE_LEFT + PILE_COLUMNS * GRAIN,
                    velocityX = 0f,
                    velocityY = -2f * SandPileGrains.LANDING_SPEED
                )
            }
            grains.pileTotal shouldBe 0
            grains.kicked.count shouldBe SandPileGrains.KICKED_CAPACITY
        }
    }

    describe("a pile in the world") {

        lateinit var engine: GameEngine
        lateinit var services: MegaServices
        lateinit var players: MegaPlayers

        beforeEach {
            players = MegaPlayers(2)
            val gravity = WorldGravity(players)
            val container = SimpleGridWorldContainer(ConstVals.PPM)
            val worldSystem = WorldSystem(
                ppm = ConstVals.PPM,
                fixedStep = STEP,
                worldContainerSupplier = { container },
                contactListener = ContactRuleDispatcher(
                    megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
                ),
                collisionHandler = MegaCollisionHandler(),
                contactFilter = MegaContactFilter()
            )
            engine = GameEngine(Array<GameSystem>().apply {
                add(worldSystem)
                add(UpdatablesSystem())
            })
            val camera = OrthographicCamera()
            camera.viewportWidth = 16f * PPM
            camera.viewportHeight = 14f * PPM
            camera.position.set(8f * PPM, 7f * PPM, 0f)
            services = testServices(
                engine = engine,
                players = players,
                gravity = gravity,
                gameCamera = CameraView(camera)
            )
            stubGrainAtlas(services)
        }

        afterEach {
            engine.reset()
        }

        fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

        fun pileProps() = props(
            ConstKeys.BOUNDS pairTo GameRectangle(PILE_LEFT, PILE_BOTTOM, PILE_COLUMNS * GRAIN, PILE_ROWS * GRAIN),
            ConstKeys.GROUND pairTo RectangleMapObject(5f * PPM, 3f * PPM, 4f * PPM, PPM)
        )

        fun spawnPile(): SandPile {
            val pile = SandPile(services)
            pile.spawn(pileProps()) shouldBe true
            engine.update(0f)
            return pile
        }

        fun spawnFeet(slot: Int?, x: Float, speedTiles: Float): PileTestFeet {
            val feet = PileTestFeet(services)
            if (slot != null) players.register(PlayerSlot(slot), feet)
            feet.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(x, PILE_BOTTOM / PPM),
                    ConstKeys.VELOCITY pairTo Vector2(speedTiles, 0f)
                )
            ) shouldBe true
            engine.update(0f)
            return feet
        }

        fun SandPile.drawnGrains(): Int {
            val batch = mockk<Batch>(relaxed = true)
            var rows = 0f
            every {
                batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
            } answers { rows += arg<Float>(6) / GRAIN }
            getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
            return Math.round(rows)
        }

        it("draws the full mound at its spawn") {
            spawnPile().drawnGrains() shouldBe FULL_PILE
        }

        it("flattens where a player runs through it, and stays flat until it spawns again") {
            val pile = spawnPile()
            spawnFeet(
                slot = 0,
                x = 3f,
                speedTiles = 6f
            )
            step(1f)
            step(SandPileGrains.KICKED_LIFE)
            val scattered = pile.drawnGrains()
            scattered shouldBeLessThan FULL_PILE / 2
            step(10f)
            pile.drawnGrains() shouldBe scattered
            pile.destroy()
            engine.update(0f)
            pile.spawn(pileProps()) shouldBe true
            engine.update(0f)
            pile.drawnGrains() shouldBe FULL_PILE
        }

        it("does not react to the feet of an entity that is not a player") {
            val pile = spawnPile()
            spawnFeet(
                slot = null,
                x = 3f,
                speedTiles = 6f
            )
            step(1f)
            pile.drawnGrains() shouldBe FULL_PILE
        }

        it("does not react to a player that stands on it") {
            val pile = spawnPile()
            spawnFeet(
                slot = 0,
                x = 7f,
                speedTiles = 0f
            )
            step(1f)
            pile.drawnGrains() shouldBe FULL_PILE
        }

        it("refuses a ground block whose top is not its bottom edge") {
            val pile = SandPile(services)
            val spawnProps = pileProps()
            spawnProps.put(ConstKeys.GROUND, RectangleMapObject(5f * PPM, 2f * PPM, 4f * PPM, PPM))
            pile.spawn(spawnProps)
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
            MegaGameEntities.remove(pile)
        }
    }
})
