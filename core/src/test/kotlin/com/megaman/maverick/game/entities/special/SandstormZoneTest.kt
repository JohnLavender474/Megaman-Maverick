package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.addStormCarry
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val CALM = 3f
private const val TELEGRAPH = 1.5f
private const val GUST_START = 4.5f
private const val TOLERANCE = 0.02f

private class StormDrifter(services: MegaServices, private val factor: Float) : MegaGameEntity(services), IBodyEntity {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addStormCarry(factor)
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setPosition(position.x, position.y)
        body.setBodySense(BodySense.FEET_ON_GROUND, spawnProps.get(ConstKeys.GROUND, Boolean::class)!!)
    }

    override fun getType() = EntityType.SPECIAL
}

private class PhaseRecorder(key: EventType = EventType.STORM_PHASE) : IEventListener {

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(key)
    val events = Array<Event>()

    override fun onEvent(event: Event) {
        events.add(event)
    }
}

class SandstormZoneTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

    fun useMap(map: TiledMap) {
        services.levelState.tiledMapLoadResult = TiledMapLoadResult(map, ObjectMap(), 60, 14, 32, 32)
    }

    beforeEach {
        val players = MegaPlayers()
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
        services = testServices(engine = engine, players = players, gravity = gravity)
        useMap(tiledMap())
    }

    afterEach {
        engine.reset()
    }

    fun zone(offset: Float, vararg extra: Pair<String, Any>): SandstormZone {
        val zone = SandstormZone(services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.PHASE pairTo offset
        )
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        zone.spawn(spawnProps) shouldBe true
        return zone
    }

    fun drifter(x: Float, grounded: Boolean = true, factor: Float = 1f): StormDrifter {
        val drifter = StormDrifter(services, factor)
        drifter.spawn(
            props(ConstKeys.POSITION pairTo Vector2(x * PPM, PPM), ConstKeys.GROUND pairTo grounded)
        ) shouldBe true
        return drifter
    }

    fun StormDrifter.tileX() = body.getX() / PPM

    describe("the phase events") {

        it("sends calm at spawn, then telegraph, gust and calm, with the zone and the direction") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            val zone = zone(offset = 0f)
            engine.update(0f)
            services.events.run()

            repeat(80) {
                step(0.1f)
                services.events.run()
            }

            recorder.events.map { it.getProperty(ConstKeys.PHASE) } shouldBe
                listOf(StormPhase.CALM, StormPhase.TELEGRAPH, StormPhase.GUST, StormPhase.CALM)
            recorder.events.forEach { event ->
                event.getProperty(ConstKeys.ENTITY) shouldBeSameInstanceAs zone
                event.getProperty(ConstKeys.DIRECTION) shouldBe Facing.LEFT
            }
        }

        it("sends the starting phase of the offset at spawn") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            zone(offset = GUST_START + 0.5f, ConstKeys.DIRECTION to ConstKeys.RIGHT)
            engine.update(0f)
            services.events.run()

            recorder.events.size shouldBe 1
            recorder.events[0].getProperty(ConstKeys.PHASE) shouldBe StormPhase.GUST
            recorder.events[0].getProperty(ConstKeys.DIRECTION) shouldBe Facing.RIGHT
        }

        it("shakes the camera once at each gust start, by whole NES pixels") {
            val recorder = PhaseRecorder(EventType.SHAKE_CAM)
            services.events.addListener(recorder)
            zone(offset = 0f)
            engine.update(0f)
            services.events.run()

            repeat(80) {
                step(0.1f)
                services.events.run()
            }

            recorder.events.size shouldBe 1
            val shake = recorder.events[0]
            shake.getProperty(ConstKeys.DURATION) shouldBe 0.4f
            (shake.getProperty(ConstKeys.X, Float::class)!! * PPM) shouldBe 4f
            (shake.getProperty(ConstKeys.Y, Float::class)!! * PPM) shouldBe 2f
        }

        it("throws at spawn for a direction other than left or right") {
            val zone = zone(offset = 0f, ConstKeys.DIRECTION to "up")
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
            MegaGameEntities.remove(zone)
        }
    }

    describe("the carry") {

        it("moves a grounded body 7 tiles per second in a full gust") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 3.5f) plusOrMinus TOLERANCE)
        }

        it("moves a body in the air 4 tiles per second") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f, grounded = false)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 2f) plusOrMinus TOLERANCE)
        }

        it("moves with the wind to the right") {
            zone(offset = GUST_START + 0.3f, ConstKeys.DIRECTION to ConstKeys.RIGHT)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f + 3.5f) plusOrMinus TOLERANCE)
        }

        it("ramps up over the first 0.3 s of the gust") {
            val start = zone(offset = GUST_START)
            val half = zone(offset = GUST_START + 0.15f)
            val full = zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)
            engine.update(0f)

            start.getCarryVelocityX(drifter.body) shouldBe (0f plusOrMinus 0.01f)
            half.getCarryVelocityX(drifter.body) shouldBe (-3.5f * PPM plusOrMinus 0.01f * PPM)
            full.getCarryVelocityX(drifter.body) shouldBe (-7f * PPM plusOrMinus 0.01f * PPM)
        }

        it("does not move a body in calm or in the telegraph") {
            zone(offset = 1f)
            val calmDrifter = drifter(10f)
            step(0.5f)
            calmDrifter.tileX() shouldBe (10f plusOrMinus 0.0001f)

            engine.reset()
            zone(offset = CALM + 0.5f)
            val telegraphDrifter = drifter(10f)
            step(TELEGRAPH - 0.6f)
            telegraphDrifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
        }

        it("stops at the end of the gust") {
            zone(offset = GUST_START + 2.4f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 0.7f) plusOrMinus 0.1f)
        }

        it("does not move a sheltered body") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 2f))))
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
        }

        it("does not move a body whose center is outside the zone") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(25f)

            step(0.5f)

            drifter.tileX() shouldBe (25f plusOrMinus 0.0001f)
        }

        it("scales the carry by the factor of the component") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f, factor = 0.5f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 1.75f) plusOrMinus TOLERANCE)
        }

        it("moves two carried bodies") {
            zone(offset = GUST_START + 0.3f)
            val first = drifter(10f)
            val second = drifter(15f, grounded = false)

            step(0.5f)

            first.tileX() shouldBe ((10f - 3.5f) plusOrMinus TOLERANCE)
            second.tileX() shouldBe ((15f - 2f) plusOrMinus TOLERANCE)
        }
    }
})
