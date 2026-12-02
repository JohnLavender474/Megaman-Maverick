package com.megaman.maverick.game.entities.items

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.contracts.ItemEntity
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.state.TagsComponent
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.events.PlayerEventKeys
import com.maverick.game.engine.levels.LevelDefinition
import com.megaman.maverick.game.levels.MaverickLevels
import com.maverick.game.engine.players.MegaPlayers
import com.maverick.game.engine.players.WorldGravity
import com.maverick.game.engine.state.GameMode
import com.maverick.game.engine.state.MegaHealthTank
import com.maverick.game.engine.state.MegaHeartTank
import com.maverick.game.engine.testServices
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.world.collisions.MegaCollisionHandler
import com.maverick.game.engine.world.contacts.MegaContactFilter
import com.maverick.game.engine.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import com.maverick.game.engine.entities.items.ItemDef

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f

private class ItemKindFacts(
    val name: String,
    val def: ItemDef,
    val spawnProps: () -> Properties,
    val largeBody: Vector2,
    val smallBody: Vector2?,
    val spriteSize: Float,
    val priority: Int,
    val gravity: Float,
    val lowGravity: Float,
    val cullsOutOfCamera: Boolean,
    val timedCull: Boolean,
    val centered: Boolean,
    val followsWorldGravity: Boolean
)

private fun energyFacts(name: String, def: ItemDef) = ItemKindFacts(
    name = name,
    def = def,
    spawnProps = { Properties() },
    largeBody = Vector2(1f, 0.75f),
    smallBody = Vector2(0.5f, 0.5f),
    spriteSize = 2f,
    priority = 1,
    gravity = 37.5f,
    lowGravity = 15f,
    cullsOutOfCamera = true,
    timedCull = true,
    centered = false,
    followsWorldGravity = true
)

private val KINDS = listOf(
    energyFacts("HealthBulb", MaverickItems.HEALTH_BULB),
    energyFacts("WeaponEnergyBulb", MaverickItems.WEAPON_ENERGY_BULB),
    energyFacts("Screw", MaverickItems.SCREW),
    ItemKindFacts(
        name = "Life",
        def = MaverickItems.LIFE,
        spawnProps = { Properties() },
        largeBody = Vector2(1f, 1f),
        smallBody = Vector2(1f, 1f),
        spriteSize = 2f,
        priority = 0,
        gravity = 37.5f,
        lowGravity = 15f,
        cullsOutOfCamera = true,
        timedCull = false,
        centered = false,
        followsWorldGravity = true
    ),
    ItemKindFacts(
        name = "HeartTank",
        def = MaverickItems.HEART_TANK,
        spawnProps = { props(ConstKeys.VALUE pairTo MegaHeartTank.C) },
        largeBody = Vector2(1f, 1f),
        smallBody = null,
        spriteSize = 2f,
        priority = 10,
        gravity = 37.5f,
        lowGravity = 15f,
        cullsOutOfCamera = true,
        timedCull = false,
        centered = false,
        followsWorldGravity = true
    ),
    ItemKindFacts(
        name = "HealthTank",
        def = MaverickItems.HEALTH_TANK,
        spawnProps = { props(ConstKeys.VALUE pairTo "A") },
        largeBody = Vector2(1f, 1.25f),
        smallBody = null,
        spriteSize = 2f,
        priority = 10,
        gravity = 22.5f,
        lowGravity = 22.5f,
        cullsOutOfCamera = true,
        timedCull = false,
        centered = false,
        followsWorldGravity = true
    ),
    ItemKindFacts(
        name = "Coin",
        def = MaverickItems.COIN,
        spawnProps = { Properties() },
        largeBody = Vector2(1f, 1f),
        smallBody = null,
        spriteSize = 1f,
        priority = 0,
        gravity = 0f,
        lowGravity = 0f,
        cullsOutOfCamera = false,
        timedCull = false,
        centered = true,
        followsWorldGravity = false
    )
)

class MaverickItemsTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var players: MegaPlayers
    val received = ArrayList<Event>()

    fun newWorld(level: LevelDefinition) {
        players = MegaPlayers()
        val gravity = WorldGravity(players)
        val worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = STEP,
            worldContainerSupplier = { worldContainer },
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
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(OrthographicCamera().apply {
                viewportWidth = 64f * PPM
                viewportHeight = 64f * PPM
            })
        )
        services.levelState.currentLevel = level
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        received.clear()
        services.events.addListener(object : IEventListener {
            override val eventKeyMask = ObjectSet<Any>().apply {
                addAll(
                    EventType.ADD_PLAYER_HEALTH,
                    EventType.ADD_WEAPON_ENERGY,
                    EventType.ADD_CURRENCY,
                    EventType.ATTAIN_HEART_TANK,
                    EventType.ATTAIN_HEALTH_TANK
                )
            }

            override fun onEvent(event: Event) {
                received.add(event)
            }
        })
    }

    beforeEach { newWorld(MaverickLevels.TEST_1) }

    afterEach { engine.reset() }

    fun step(frames: Int) = repeat(frames) { engine.update(STEP) }

    fun spawn(kind: ItemKindFacts, extra: Properties = Properties()): MegaGameEntity {
        val entity = kind.def.create(services)
        val spawnProps = kind.spawnProps()
        spawnProps.put(ConstKeys.POSITION, Vector2(0f, 4f * PPM))
        spawnProps.putAll(extra)
        entity.spawn(spawnProps) shouldBe true
        step(1)
        return entity
    }

    fun player(): IPlayer {
        val player = mockk<IPlayer>(relaxed = true)
        every { player.slot } returns PlayerSlot(0)
        return player
    }

    KINDS.forEach { kind ->
        describe(kind.name) {
            it("has the tag ${kind.name}") {
                val entity = spawn(kind)
                val tags = entity.getComponent(TagsComponent::class)!!
                (0 until tags.size).map { tags.get(it) } shouldBe listOf(kind.name)
            }

            it("has its body size, large and small") {
                val large = spawn(kind) as IBodyEntity
                large.body.getWidth() shouldBe kind.largeBody.x * PPM
                large.body.getHeight() shouldBe kind.largeBody.y * PPM
                if (kind.smallBody != null) {
                    val small = spawn(kind, props(ConstKeys.LARGE pairTo false)) as IBodyEntity
                    small.body.getWidth() shouldBe kind.smallBody.x * PPM
                    small.body.getHeight() shouldBe kind.smallBody.y * PPM
                }
            }

            it("has its sprite size, priority and anchor") {
                val entity = spawn(kind)
                val sprites = entity.getComponent(SpritesComponent::class)!!
                sprites.sprites.size shouldBe 1
                val sprite = sprites.sprites.values().first()
                sprite.priority shouldBe DrawingPriority(DrawingSection.PLAYGROUND, kind.priority)
                sprite.width shouldBe kind.spriteSize * PPM
                sprite.height shouldBe kind.spriteSize * PPM
                sprites.preProcess(STEP)
                val body = (entity as IBodyEntity).body
                if (kind.centered) {
                    (sprite.y + sprite.height / 2f) shouldBe (body.getCenter().y plusOrMinus 0.01f)
                } else {
                    sprite.y shouldBe (body.getY() plusOrMinus 0.01f)
                }
                (sprite.x + sprite.width / 2f) shouldBe (body.getCenter().x plusOrMinus 0.01f)
            }

            it("falls with its gravity and clamp") {
                val body = (spawn(kind) as IBodyEntity).body
                body.physics.gravity.y shouldBe (-kind.gravity * PPM plusOrMinus 0.01f)
                body.physics.velocityClamp.y shouldBe 12f * PPM
            }

            it("falls with its gravity and clamp on a low-gravity level") {
                newWorld(MaverickLevels.MOON_MAN)
                val body = (spawn(kind) as IBodyEntity).body
                body.physics.gravity.y shouldBe (-kind.lowGravity * PPM plusOrMinus 0.01f)
                body.physics.velocityClamp.y shouldBe 2.5f * PPM
            }

            it("takes the GRAVITY prop unless its gravity is fixed") {
                val body = (spawn(kind, props(ConstKeys.GRAVITY pairTo 5f)) as IBodyEntity).body
                val expected = if (kind.name == "HealthTank") 22.5f else 5f
                body.physics.gravity.y shouldBe (-expected * PPM plusOrMinus 0.01f)
            }

            it("culls out of the camera: ${kind.cullsOutOfCamera}") {
                val entity = spawn(kind) as ICullableEntity
                (entity.getCullable(ConstKeys.CULL_OUT_OF_BOUNDS) != null) shouldBe kind.cullsOutOfCamera
            }

            it("is culled after 4 seconds: ${kind.timedCull}") {
                val entity = spawn(kind)
                step((4.1f / STEP).toInt())
                entity.existenceState.liveAfterUpdate shouldBe !kind.timedCull
            }

            it("follows a world gravity change: ${kind.followsWorldGravity}") {
                val entity = spawn(kind) as IBodyEntity
                services.gravity.set(Direction.LEFT)
                step(1)
                entity.body.direction shouldBe if (kind.followsWorldGravity) Direction.LEFT else Direction.UP
            }

            it("is destroyed on a player contact") {
                val entity = spawn(kind)
                (entity as ItemEntity).contactWithPlayer(player())
                entity.existenceState.liveAfterUpdate shouldBe false
            }
        }
    }

    describe("the contact effects") {
        listOf(
            Triple("HealthBulb", EventType.ADD_PLAYER_HEALTH, KINDS[0]),
            Triple("WeaponEnergyBulb", EventType.ADD_WEAPON_ENERGY, KINDS[1]),
            Triple("Screw", EventType.ADD_CURRENCY, KINDS[2])
        ).forEach { (name, eventType, kind) ->
            it("$name submits $eventType 8 when large and 4 when small") {
                (spawn(kind) as ItemEntity).contactWithPlayer(player())
                (spawn(kind, props(ConstKeys.LARGE pairTo false)) as ItemEntity).contactWithPlayer(player())
                services.events.run()
                received.map { it.key } shouldBe listOf(eventType, eventType)
                received.map { it.getProperty(ConstKeys.VALUE) } shouldBe listOf(8, 4)
                received.map { it.getProperty(PlayerEventKeys.SLOT) } shouldBe listOf(PlayerSlot(0), PlayerSlot(0))
            }
        }

        it("Life adds a life") {
            val before = services.gameState.getLives(PlayerSlot(0))
            (spawn(KINDS[3]) as ItemEntity).contactWithPlayer(player())
            services.gameState.getLives(PlayerSlot(0)) shouldBe before + 1
        }

        it("HeartTank submits ATTAIN_HEART_TANK with its tank") {
            (spawn(KINDS[4]) as ItemEntity).contactWithPlayer(player())
            services.events.run()
            received.map { it.key } shouldBe listOf(EventType.ATTAIN_HEART_TANK)
            received.first().getProperty(ConstKeys.VALUE) shouldBe MegaHeartTank.C
        }

        it("HealthTank submits ATTAIN_HEALTH_TANK with its tank") {
            (spawn(KINDS[5]) as ItemEntity).contactWithPlayer(player())
            services.events.run()
            received.map { it.key } shouldBe listOf(EventType.ATTAIN_HEALTH_TANK)
            received.first().getProperty(ConstKeys.VALUE) shouldBe MegaHealthTank.A
        }

        it("Coin adds a coin, and does nothing with PLAYER_CONTACT false") {
            val coin = spawn(KINDS[6])
            coin as ItemEntity
            coin.contactWithPlayer(player())
            services.levelState.coins shouldBe 1
            val inert = spawn(KINDS[6], props("${ConstKeys.PLAYER}_${ConstKeys.CONTACT}" pairTo false))
            (inert as ItemEntity).contactWithPlayer(player())
            services.levelState.coins shouldBe 1
            inert.existenceState.liveAfterUpdate shouldBe true
        }

        it("Coin takes its IMPULSE and CULL_TIME props") {
            val coin = spawn(
                KINDS[6], props(
                    ConstKeys.IMPULSE pairTo Vector2(0f, 3f * PPM),
                    ConstKeys.CULL_TIME pairTo 0.5f
                )
            ) as IBodyEntity
            coin.body.physics.velocity.y shouldBe (3f * PPM plusOrMinus 0.05f * PPM)
            step((0.6f / STEP).toInt())
            (coin as MegaGameEntity).existenceState.liveAfterUpdate shouldBe false
        }

        it("an energy item does not take CULL_TIME, and TIMED false turns its cull off") {
            val bulb = spawn(KINDS[0], props(ConstKeys.CULL_TIME pairTo 0.5f, ConstKeys.TIMED pairTo false))
            step((4.1f / STEP).toInt())
            bulb.existenceState.liveAfterUpdate shouldBe true
        }
    }
})
