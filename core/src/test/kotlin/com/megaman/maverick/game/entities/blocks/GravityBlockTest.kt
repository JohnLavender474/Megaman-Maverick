package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesSystem
import com.maverick.game.engine.cullables.GameEntityCuller
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder
import com.megaman.maverick.game.spawns.ISpawner
import com.megaman.maverick.game.spawns.Spawn
import com.megaman.maverick.game.spawns.SpawnerFactory
import com.megaman.maverick.game.spawns.SpawnsManager
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import kotlin.math.abs

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

private const val BLOCK_ROOM = "block_room"
private const val NEXT_ROOM = "next_room"

private const val START_X = 4f * PPM
private const val START_Y = 4f * PPM
private const val BLOCK_SIZE = 2f * PPM

class GravityBlockTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var spawnsMan: SpawnsManager
    lateinit var gravity: WorldGravity
    val spawnCameraBounds = GameRectangle()
    var currentRoom = RectangleMapObject()

    fun room(name: String) = RectangleMapObject().also { it.name = name }

    fun frames(count: Int) = repeat(count) {
        spawnsMan.update(STEP)
        engine.update(STEP)
        services.events.run()
    }

    fun wall(x: Float, y: Float, width: Float, height: Float) {
        Block(services).spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = x * PPM,
                    y = y * PPM,
                    width = width * PPM,
                    height = height * PPM
                )
            )
        ) shouldBe true
    }

    fun gravityBlocks() = MegaGameEntities.getOfTag(GravityBlock.TAG)

    fun theBlock(): GravityBlock {
        gravityBlocks().size shouldBe 1
        return gravityBlocks().first() as GravityBlock
    }

    fun blocksOfBlockSize() = MegaGameEntities.getOfTag(Block.TAG).filter {
        (it as Block).body.getWidth() == BLOCK_SIZE && it.body.getHeight() == BLOCK_SIZE
    }

    fun distanceFromStart() = theBlock().body.let { abs(it.getX() - START_X) + abs(it.getY() - START_Y) }

    fun shouldBeOneBlockAtTheStart() {
        val body = theBlock().body
        withClue("x") { body.getX() shouldBe (START_X plusOrMinus 1f) }
        withClue("y") { body.getY() shouldBe (START_Y plusOrMinus 1f) }
        withClue("inner blocks") { blocksOfBlockSize().size shouldBe 1 }
    }

    fun spawnProps() = props(
        ConstKeys.BOUNDS pairTo GameRectangle(
            x = START_X,
            y = START_Y,
            width = BLOCK_SIZE,
            height = BLOCK_SIZE
        ),
        SpawnType.SPAWN_ROOM pairTo BLOCK_ROOM
    )

    fun useRoomSpawner() {
        val spawnProps = spawnProps()
        val events = SpawnersLayerBuilder.spawnRoomEvents(spawnProps, GravityBlock::class)
        val spawner = SpawnerFactory.spawnerForOnEvent(
            predicate = { events.contains(it.key) && services.levelState.currentRoom?.name == BLOCK_ROOM },
            eventKeyMask = events,
            spawnSupplier = { Spawn(MegaEntityFactory.fetch(GravityBlock::class)!!, spawnProps) }
        )
        services.events.addListener(spawner)
        spawnsMan.setSpawners(Array<ISpawner>().apply { add(spawner) })
    }

    fun useCameraSpawner() {
        val spawnProps = spawnProps()
        val spawner = SpawnerFactory.spawnerForWhenInCamera(
            cameraBounds = spawnCameraBounds,
            spawnShape = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!,
            spawnSupplier = { Spawn(MegaEntityFactory.fetch(GravityBlock::class)!!, spawnProps) }
        )
        spawnsMan.setSpawners(Array<ISpawner>().apply { add(spawner) })
    }

    fun lookAtBlockRoom() {
        spawnCameraBounds.set(
            x = 0f,
            y = 0f,
            width = 10f * PPM,
            height = 10f * PPM
        )
    }

    fun lookAway() {
        spawnCameraBounds.set(
            x = 100f * PPM,
            y = 0f,
            width = 10f * PPM,
            height = 10f * PPM
        )
    }

    fun send(type: EventType) = services.events.submitEvent(
        Event(
            key = type,
            properties = props(ConstKeys.ROOM pairTo currentRoom)
        )
    )

    fun respawnIn(roomName: String) {
        currentRoom = room(roomName)
        gravity.set(Direction.UP)
        services.events.submitEvent(Event(EventType.LEVEL_RESET))
        frames(30)
        withClue("blocks before the player is ready") { gravityBlocks().size shouldBe 0 }
        services.events.submitEvent(Event(EventType.PLAYER_READY))
        services.events.run()
        frames(1)
    }

    fun turnAndSettle(direction: Direction) {
        gravity.set(direction)
        frames(90)
        distanceFromStart() shouldBeGreaterThan PPM
    }

    beforeEach {
        val players = MegaPlayers()
        gravity = WorldGravity(players)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = STEP,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        val culler = object : GameEntityCuller {
            override fun cull(entity: IGameEntity) {
                entity.destroy()
            }
        }
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(CullablesSystem(culler))
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 200f * PPM
            viewportHeight = 200f * PPM
        }
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(camera)
        )
        services.levelState.currentRoomSupplier = { currentRoom }
        currentRoom = room(BLOCK_ROOM)
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        spawnsMan = SpawnsManager { entity, props -> engine.spawn(entity, props) }
        wall(x = 0f, y = -1f, width = 10f, height = 1f)
        wall(x = 0f, y = 10f, width = 10f, height = 1f)
        wall(x = -1f, y = 0f, width = 1f, height = 10f)
        wall(x = 10f, y = 0f, width = 1f, height = 10f)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    describe("a gravity block after a death") {
        for (direction in Direction.entries) {
            it("is back at its start, once, when the player respawns in its room with the gravity $direction at the death") {
                useRoomSpawner()
                send(EventType.SET_TO_ROOM_NO_TRANS)
                services.events.run()
                frames(1)
                shouldBeOneBlockAtTheStart()
                turnAndSettle(direction)

                respawnIn(BLOCK_ROOM)

                shouldBeOneBlockAtTheStart()
            }
        }

        it("is gone when the player respawns in the next room, and back at its start when the player returns") {
            useRoomSpawner()
            send(EventType.SET_TO_ROOM_NO_TRANS)
            services.events.run()
            frames(1)
            turnAndSettle(Direction.UP)

            respawnIn(NEXT_ROOM)
            gravityBlocks().size shouldBe 0
            blocksOfBlockSize().size shouldBe 0

            currentRoom = room(BLOCK_ROOM)
            send(EventType.BEGIN_ROOM_TRANS)
            services.events.run()
            frames(1)
            shouldBeOneBlockAtTheStart()
        }

        it("is back at its start when a camera spawner made it and the camera returns") {
            useCameraSpawner()
            lookAtBlockRoom()
            frames(1)
            turnAndSettle(Direction.UP)

            lookAway()
            respawnIn(NEXT_ROOM)
            gravityBlocks().size shouldBe 0

            lookAtBlockRoom()
            frames(1)
            shouldBeOneBlockAtTheStart()
        }
    }

    describe("a gravity block on a room change") {
        for (type in listOf(EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS)) {
            it("stays where it is on $type into its room, and is gone on $type into another room") {
                useRoomSpawner()
                send(EventType.SET_TO_ROOM_NO_TRANS)
                services.events.run()
                frames(1)
                turnAndSettle(Direction.DOWN)
                val block = theBlock()

                send(type)
                frames(3)
                theBlock() shouldBeSameInstanceAs block
                distanceFromStart() shouldBeGreaterThan PPM

                currentRoom = room(NEXT_ROOM)
                send(type)
                frames(3)
                gravityBlocks().size shouldBe 0
                blocksOfBlockSize().size shouldBe 0
            }
        }
    }
})
