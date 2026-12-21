package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.entities.IGameEntity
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
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Splash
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
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

const val BAYOU_PPM = ConstVals.PPM.toFloat()
const val BAYOU_DELTA = 1f / 60f

fun tilesRect(x: Float, y: Float, width: Float, height: Float) =
    GameRectangle(x * BAYOU_PPM, y * BAYOU_PPM, width * BAYOU_PPM, height * BAYOU_PPM)

/** A 1 x 1.5 tile body with feet and a water listener: a player for the bayou terrain, with no sprites. */
class BayouWalker(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BAYOU_PPM, 1.5f * BAYOU_PPM)
        body.physics.gravityOn = true
        body.physics.gravity.y = -30f * BAYOU_PPM
        body.physics.defaultFrictionOnSelf.set(1f, 1f)
        val feet = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.75f * BAYOU_PPM, 0.1f * BAYOU_PPM))
        feet.offsetFromBodyAttachment.y = -0.75f * BAYOU_PPM
        body.addFixture(feet)
        body.addFixture(Fixture(body, FixtureType.WATER_LISTENER, GameRectangle().setSize(BAYOU_PPM, 1.5f * BAYOU_PPM)))
        addComponent(BodyComponentCreator.create(this, body))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        place(spawnProps.get(ConstKeys.X, Float::class)!!, spawnProps.get(ConstKeys.Y, Float::class)!!)
    }

    fun place(x: Float, y: Float) {
        body.setPosition(x * BAYOU_PPM, y * BAYOU_PPM)
        body.physics.velocity.setZero()
    }

    override fun getType() = EntityType.SPECIAL
}

/**
 * The world, updatables and animations systems in the game order, a 1024 x 1024 texture whose atlas regions are all
 * 64 x 64 at its corner, and a [BayouWalker] at (30, 0).
 */
class BayouRig {

    val players = MegaPlayers(1)
    val gravity = WorldGravity(players)
    val engine: GameEngine
    val services: MegaServices
    val walker: BayouWalker
    var time = 0f

    init {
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
            add(AnimationsSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 80f * BAYOU_PPM
            viewportHeight = 80f * BAYOU_PPM
        }
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        walker = BayouWalker(services)
        players.register(PlayerSlot(0), walker)
        spawned(walker, props(ConstKeys.X pairTo 30f, ConstKeys.Y pairTo 0f))
    }

    fun tearDown() {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun tick() {
        engine.update(BAYOU_DELTA)
        GameObjectPools.performNextReclaim()
        time += BAYOU_DELTA
    }

    fun ticks(count: Int) = repeat(count) { tick() }

    fun <T : MegaGameEntity> spawned(entity: T, spawnProps: Properties): T {
        entity.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return entity
    }

    fun block(x: Float, y: Float, width: Float, height: Float) =
        spawned(Block(services), props(ConstKeys.BOUNDS pairTo tilesRect(x, y, width, height)))

    fun mud(x: Float, y: Float, width: Float, height: Float, vararg extra: Pair<String, Any?>): Mud {
        val spawnProps = props(ConstKeys.BOUNDS pairTo tilesRect(x, y, width, height))
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        return spawned(MegaEntityFactory.fetch(Mud::class)!!, spawnProps)
    }

    fun water(x: Float, y: Float, width: Float, height: Float): Water = spawned(
        MegaEntityFactory.fetch(Water::class)!!,
        props(ConstKeys.BOUNDS pairTo tilesRect(x, y, width, height), ConstKeys.HIDDEN pairTo true)
    )

    fun lilyPad(x: Float, y: Float): LilyPad = spawned(
        MegaEntityFactory.fetch(LilyPad::class)!!,
        props(ConstKeys.BOUNDS pairTo tilesRect(x, y, 2f, 0.5f))
    )

    fun splash(x: Float, y: Float, type: Splash.SplashType, vararg extra: Pair<String, Any?>): Splash {
        val spawnProps = props(ConstKeys.POSITION pairTo Vector2(x * BAYOU_PPM, y * BAYOU_PPM), ConstKeys.TYPE pairTo type)
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        return spawned(MegaEntityFactory.fetch(Splash::class)!!, spawnProps)
    }

    fun splashes(): List<Splash> =
        MegaGameEntities.getOfType(EntityType.DECORATION).orderedItems().filterIsInstance<Splash>()

    fun splashSounds(sound: SoundAsset) = splashes().sumOf { soundsOf(it, sound) }
}

fun soundsOf(entity: IGameEntity, sound: SoundAsset) =
    entity.getComponent(AudioComponent::class)!!.playSoundRequests.count { it.source == sound }

/** The quads that [sprite] sends to a batch: each is the 20 floats of 4 vertices (x, y, colour, u, v). */
fun drawnQuads(sprite: GameSprite): List<FloatArray> {
    val drawn = ArrayList<FloatArray>()
    val batch = mockk<Batch>(relaxed = true)
    every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
        drawn.add(secondArg<FloatArray>().copyOf())
    }
    sprite.draw(batch)
    return drawn
}

fun FloatArray.xs() = floatArrayOf(this[0], this[5], this[10], this[15])

fun FloatArray.ys() = floatArrayOf(this[1], this[6], this[11], this[16])
