package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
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
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.SinkingLog
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.CanonHopper
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import kotlin.math.abs

private const val PPM = ConstVals.PPM.toFloat()
private const val DELTA = 1f / 60f
private const val WALKER_GRAVITY = -30f

private fun rect(x: Float, y: Float, width: Float, height: Float) =
    GameRectangle(x * PPM, y * PPM, width * PPM, height * PPM)

private class MudWalker(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        body.physics.gravityOn = true
        body.physics.gravity.y = WALKER_GRAVITY * PPM
        body.physics.defaultFrictionOnSelf.set(1f, 1f)
        val feet = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.75f * PPM, 0.1f * PPM))
        feet.offsetFromBodyAttachment.y = -0.75f * PPM
        body.addFixture(feet)
        body.addFixture(Fixture(body, FixtureType.WATER_LISTENER, GameRectangle().setSize(PPM, 1.5f * PPM)))
        addComponent(BodyComponentCreator.create(this, body))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        place(spawnProps.get(ConstKeys.X, Float::class)!!, spawnProps.get(ConstKeys.Y, Float::class)!!)
    }

    fun place(x: Float, y: Float) {
        body.setPosition(x * PPM, y * PPM)
        body.physics.velocity.setZero()
    }

    override fun getType() = EntityType.SPECIAL
}

class BayouTerrainTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var walker: MudWalker
    var time = 0f

    fun tick() {
        engine.update(DELTA)
        GameObjectPools.performNextReclaim()
        time += DELTA
    }

    fun ticks(seconds: Float) {
        val end = time + seconds
        while (time < end) tick()
    }

    fun <T : MegaGameEntity> spawned(entity: T, spawnProps: Properties): T {
        entity.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return entity
    }

    fun block(x: Float, y: Float, width: Float, height: Float) =
        spawned(Block(services), props(ConstKeys.BOUNDS pairTo rect(x, y, width, height)))

    beforeEach {
        val players = MegaPlayers(1)
        val gravity = WorldGravity(players)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = Performance.MEDIUM.fixedStep,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 80f * PPM
            viewportHeight = 80f * PPM
        }
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        time = 0f
        walker = MudWalker(services)
        players.register(PlayerSlot(0), walker)
        spawned(walker, props(ConstKeys.X pairTo 30f, ConstKeys.Y pairTo 0f))
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun mud(x: Float, y: Float, width: Float, height: Float): Mud {
        return spawned(MegaEntityFactory.fetch(Mud::class)!!, props(ConstKeys.BOUNDS pairTo rect(x, y, width, height)))
    }

    fun water(x: Float, y: Float, width: Float, height: Float): Water {
        return spawned(
            MegaEntityFactory.fetch(Water::class)!!,
            props(ConstKeys.BOUNDS pairTo rect(x, y, width, height), ConstKeys.HIDDEN pairTo true)
        )
    }

    fun log(x: Float, top: Float): SinkingLog {
        return spawned(
            MegaEntityFactory.fetch(SinkingLog::class)!!,
            props(ConstKeys.BOUNDS pairTo rect(x, top - 0.5f, 3f, 0.5f))
        )
    }

    fun hopper(x: Float, bottom: Float): CanonHopper {
        return spawned(
            MegaEntityFactory.fetch(CanonHopper::class)!!,
            props(
                ConstKeys.BOUNDS pairTo rect(x - 0.75f, bottom, 1.5f, 1f),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        )
    }

    fun lilyPad(x: Float, y: Float): LilyPad {
        return spawned(MegaEntityFactory.fetch(LilyPad::class)!!, props(ConstKeys.BOUNDS pairTo rect(x, y, 2f, 0.5f)))
    }

    describe("mud") {
        it("sets the mud friction on a body in it") {
            block(-10f, -1f, 20f, 1f)
            mud(-5f, 0f, 10f, 3f)
            walker.place(0f, 1f)
            tick()
            walker.body.physics.frictionOnSelf.x shouldBe Mud.MUD_FRICTION_X * PPM
            walker.body.physics.frictionOnSelf.y shouldBe Mud.MUD_FRICTION_Y * PPM
        }

        it("leaves the friction of a body in water as it was") {
            block(-10f, -1f, 20f, 1f)
            water(-5f, 0f, 10f, 3f)
            walker.place(0f, 1f)
            tick()
            walker.body.physics.frictionOnSelf.y shouldBe walker.body.physics.defaultFrictionOnSelf.y
        }

        it("holds a skater on its surface and lets the player sink through it") {
            block(-10f, -1f, 20f, 1f)
            mud(-5f, 0f, 10f, 3f)
            val hopper = hopper(0f, 4f)
            walker.place(-3f, 4f)
            ticks(0.5f)
            hopper.body.getY() shouldBe (3f * PPM plusOrMinus 1f)

            ticks(1f)
            walker.body.getY() shouldBeLessThan PPM
        }
    }

    describe("the mud silhouette") {
        fun silhouettes(mud: Mud, log: SinkingLog): Array<FloatArray> {
            log.getComponent(SpritesComponent::class)!!.preProcess(0f)
            val drawn = Array<FloatArray>()
            val batch = mockk<Batch>(relaxed = true)
            every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
                drawn.add(secondArg<FloatArray>().copyOf())
            }
            mud.sprites[Mud.TAG]!!.draw(batch)
            return drawn
        }

        it("draws in black only the part of a body below the mud trough") {
            block(-10f, -1f, 20f, 1f)
            val mud = mud(-5f, 0f, 10f, 3f)
            val log = log(0f, 3.25f)
            tick()

            val atRest = silhouettes(mud, log)
            atRest.size shouldBe 1
            (atRest[0][6] - atRest[0][1]) shouldBe 2f
            atRest[0][2] shouldBe Color.toFloatBits(0f, 0f, 0f, 1f)

            walker.place(1f, 3.3f)
            ticks(3f)
            val sunk = silhouettes(mud, log)
            sunk.size shouldBe 1
            (sunk[0][6] - sunk[0][1]) shouldBe 0.5f * PPM
        }
    }

    describe("the canon hopper") {
        fun hopDistance(onMud: Boolean, seconds: Float): Float {
            if (onMud) {
                block(-20f, -2f, 40f, 1f)
                mud(-10f, -1f, 20f, 1f)
                block(10f, -1f, 10f, 1f)
            } else block(-20f, -1f, 40f, 1f)
            walker.place(15f, 0f)
            val hopper = hopper(0f, 0f)
            tick()
            val start = hopper.body.getX()
            ticks(seconds)
            if (!onMud) abs(hopper.body.physics.velocity.x) shouldBe 0f
            return (hopper.body.getX() - start) / PPM
        }

        it("stops at its landing on the ground") {
            hopDistance(onMud = false, seconds = 2.5f) shouldBe (3.56f plusOrMinus 0.2f)
        }

        it("skates on after a landing on mud, then stops") {
            hopDistance(onMud = true, seconds = 2.5f) shouldBeGreaterThan 3.56f + 1.2f
        }
    }

    describe("the sinking log") {
        it("dips at a landing, sinks to its minimum, and rises back when left") {
            val log = log(0f, 2f)
            val rest = log.body.getMaxY()
            walker.place(1f, 2.05f)

            ticks(0.15f)
            (rest - log.body.getMaxY()) shouldBe (SinkingLog.BOB_DEPTH plusOrMinus 1.5f)

            ticks(2.8f)
            val bottom = rest - SinkingLog.DEFAULT_MIN * PPM
            log.body.getMaxY() shouldBe (bottom + SinkingLog.SWAY_HEIGHT / 2f plusOrMinus SinkingLog.SWAY_HEIGHT)

            walker.place(-20f, 5f)
            ticks(0.5f)
            log.body.getMaxY() shouldBe (rest - 0.5f * PPM plusOrMinus 3f + SinkingLog.SWAY_HEIGHT)

            ticks(1f)
            log.body.getMaxY() shouldBe (rest plusOrMinus 0.01f)
        }
    }

    describe("the lily pad") {
        fun peakSpeedY(seconds: Float): Float {
            var peak = walker.body.physics.velocity.y
            val end = time + seconds
            while (time < end) {
                tick()
                peak = maxOf(peak, walker.body.physics.velocity.y)
            }
            return peak
        }

        it("bounces a player who lands on it from above") {
            block(-10f, -2f, 20f, 1f)
            lilyPad(0f, 0f)
            walker.place(0.5f, 2f)
            peakSpeedY(0.5f) shouldBeGreaterThan 20f * PPM
        }

        it("does not bounce an enemy that lands on it") {
            block(-10f, -2f, 20f, 1f)
            lilyPad(0f, 0f)
            val hopper = hopper(1f, 1f)
            var peak = hopper.body.physics.velocity.y
            val end = time + 0.5f
            while (time < end) {
                tick()
                peak = maxOf(peak, hopper.body.physics.velocity.y)
            }
            hopper.body.getY() shouldBeLessThan 0f
            peak shouldBeLessThan PPM
        }

        it("does not bounce a player who rises through it") {
            lilyPad(0f, 0f)
            walker.place(0.5f, -0.3f)
            walker.body.physics.velocity.y = 10f * PPM
            ticks(0.1f)
            walker.body.getY() shouldBeGreaterThan 0f
            walker.body.physics.velocity.y shouldBeLessThan 10f * PPM
        }
    }
})
