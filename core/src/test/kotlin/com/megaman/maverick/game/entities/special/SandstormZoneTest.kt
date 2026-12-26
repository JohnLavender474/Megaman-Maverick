package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.megaman.components.getMegamanSpritePriority
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.weather.StormLookTime
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val CALM = 3f
private const val TELEGRAPH = 1.5f
private const val GUST_START = 4.5f
private const val TOLERANCE = 0.02f

private class StormDrifter(services: MegaServices, private val stormScale: Float?) : MegaGameEntity(services),
    IBodyEntity {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        addComponent(BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY), doUpdate = { true }))
        if (stormScale != null) addComponent(PushComponent(body, objectMapOf(PushKind.STORM pairTo stormScale)))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setPosition(position.x, position.y)
        body.setBodySense(BodySense.FEET_ON_GROUND, spawnProps.get(ConstKeys.GROUND, Boolean::class)!!)
    }

    override fun getType() = EntityType.SPECIAL
}

private class ZoneTestPlayer(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.ABSTRACT)
        body.setSize(PPM, 1.5f * PPM)
        body.physics.gravityOn = false
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center.x, center.y)
    }

    override fun getType() = EntityType.SPECIAL
}

private class PhaseRecorder(key: EventType = EventType.PUSH_HAZARD_PHASE) : IEventListener {

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(key)
    val events = Array<Event>()

    override fun onEvent(event: Event) {
        events.add(event)
    }
}

class SandstormZoneTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var camera: OrthographicCamera

    fun SandstormZone.drawLayer(priority: DrawingPriority, batch: Batch) {
        getComponent(SpritesComponent::class)!!.sprites.values().first { it.priority == priority }.draw(batch)
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) {
        engine.update(STEP)
        GameObjectPools.performNextReclaim()
    }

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
        camera = OrthographicCamera()
        camera.viewportWidth = 20f * PPM
        camera.viewportHeight = 14f * PPM
        camera.position.set(10f * PPM, 7f * PPM, 0f)
        services = testServices(
            engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera)
        )
        stubStormAtlas(services)
        useMap(tiledMap())
    }

    afterEach {
        engine.reset()
    }

    fun zoneProps(offset: Float, rooms: String, extra: kotlin.Array<out Pair<String, Any>>): Properties {
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.PHASE pairTo offset
        ).asStormZone(rooms)
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        return spawnProps
    }

    /** A spawned zone that has not woken: no room event has reached it yet. */
    fun sleepingZone(offset: Float, rooms: String = STORM_TEST_ROOM, vararg extra: Pair<String, Any>): SandstormZone {
        val zone = SandstormZone(services)
        zone.spawn(zoneProps(offset, rooms, extra)) shouldBe true
        engine.update(0f)
        return zone
    }

    /** A zone that woke in its room at its offset. Its first phase event is delivered at the next run of the events. */
    fun zone(offset: Float, vararg extra: Pair<String, Any>): SandstormZone {
        val zone = sleepingZone(offset, STORM_TEST_ROOM, *extra)
        wakeStormZones(services)
        return zone
    }

    fun shouldThrowAtSpawn(spawnProps: Properties): IllegalArgumentException {
        val zone = SandstormZone(services)
        zone.spawn(spawnProps) shouldBe true
        val error = shouldThrow<IllegalArgumentException> { engine.update(0f) }
        MegaGameEntities.remove(zone)
        return error
    }

    fun drifter(x: Float, grounded: Boolean = true, stormScale: Float? = 1f): StormDrifter {
        val drifter = StormDrifter(services, stormScale)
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
                listOf(PushHazardPhase.CLEAR, PushHazardPhase.WARNING, PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
            recorder.events.forEach { event ->
                event.getProperty(ConstKeys.SOURCE) shouldBeSameInstanceAs zone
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
            recorder.events[0].getProperty(ConstKeys.PHASE) shouldBe PushHazardPhase.ACTIVE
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
            shouldThrowAtSpawn(zoneProps(0f, STORM_TEST_ROOM, arrayOf(ConstKeys.DIRECTION to "up")))
        }

        it("throws at spawn for a calm shorter than the dust tail, and spawns with a calm as long as it") {
            shouldThrowAtSpawn(zoneProps(0f, STORM_TEST_ROOM, arrayOf(ConstKeys.CALM to 1.2f)))
            zone(offset = 0f, ConstKeys.CALM to StormLookTime.TAIL_DURATION).phase shouldBe StormPhase.CALM
        }
    }

    describe("the push body") {

        fun SandstormZone.pushBodyInWorld() = getComponent(BodyComponent::class)!!.doUpdate()

        it("is in the world in a telegraph, a gust and its tail, and out of it in the calm and while asleep") {
            sleepingZone(offset = GUST_START + 0.3f).pushBodyInWorld() shouldBe false
            engine.reset()
            zone(offset = 0f).pushBodyInWorld() shouldBe false
            engine.reset()
            zone(offset = CALM + 0.1f).pushBodyInWorld() shouldBe true
            engine.reset()
            zone(offset = GUST_START + 0.3f).pushBodyInWorld() shouldBe true
            engine.reset()
            val tailZone = zone(offset = GUST_START + 2.4f)
            step(0.2f)
            withClue("tail") { tailZone.pushBodyInWorld() shouldBe true }
            step(StormLookTime.TAIL_DURATION)
            withClue("after the tail") { tailZone.pushBodyInWorld() shouldBe false }
        }

        it("covers the camera view and a 2-tile buffer, not the whole zone") {
            camera.viewportWidth = 6f * PPM
            camera.viewportHeight = 4f * PPM
            camera.position.set(10f * PPM, 7f * PPM, 0f)
            val zone = zone(offset = GUST_START + 0.3f)

            zone.pushBodyInWorld() shouldBe true

            val bounds = zone.body.getBounds(GameRectangle())
            bounds.getX() shouldBe (5f * PPM plusOrMinus 0.01f)
            bounds.getMaxX() shouldBe (15f * PPM plusOrMinus 0.01f)
            bounds.getY() shouldBe (3f * PPM plusOrMinus 0.01f)
            bounds.getMaxY() shouldBe (11f * PPM plusOrMinus 0.01f)
        }

        it("stays inside the zone when the view reaches past it") {
            camera.viewportWidth = 40f * PPM
            camera.viewportHeight = 30f * PPM
            camera.position.set(10f * PPM, 7f * PPM, 0f)
            val zone = zone(offset = GUST_START + 0.3f)

            zone.pushBodyInWorld() shouldBe true

            val bounds = zone.body.getBounds(GameRectangle())
            bounds.getX() shouldBe (0f plusOrMinus 0.01f)
            bounds.getMaxX() shouldBe (20f * PPM plusOrMinus 0.01f)
            bounds.getY() shouldBe (0f plusOrMinus 0.01f)
            bounds.getMaxY() shouldBe (14f * PPM plusOrMinus 0.01f)
        }

        it("is out of the world while the view and its buffer do not reach the zone") {
            camera.position.set(100f * PPM, 7f * PPM, 0f)

            zone(offset = GUST_START + 0.3f).pushBodyInWorld() shouldBe false
        }
    }

    describe("the push") {

        it("moves a body 5.5 tiles per second in a full gust, the same on the ground and in the air") {
            zone(offset = GUST_START + 0.3f)
            val grounded = drifter(10f)
            val inAir = drifter(15f, grounded = false)

            step(0.5f)

            grounded.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
            inAir.tileX() shouldBe ((15f - 2.75f) plusOrMinus TOLERANCE)
        }

        it("keeps the same push when the feet leave the ground at a ledge") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)

            step(0.2f)
            drifter.body.setBodySense(BodySense.FEET_ON_GROUND, false)
            step(0.3f)

            drifter.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
        }

        it("records the push of the step in the push component") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)

            step(0.1f)

            drifter.getComponent(PushComponent::class)!!.pushVelocityX(PushKind.STORM) shouldBe
                (-5.5f * PPM plusOrMinus 0.01f * PPM)
        }

        it("marks the push of a full gust as full at any receiver scale, and a body at scale 0 as pushed, not moved") {
            zone(offset = GUST_START + 0.3f)
            val halfScale = drifter(10f, stormScale = 0.5f)
            val zeroScale = drifter(15f, stormScale = 0f)

            step(0.1f)

            val halfPush = halfScale.getComponent(PushComponent::class)!!
            val zeroPush = zeroScale.getComponent(PushComponent::class)!!
            halfPush.isFullPush(PushKind.STORM) shouldBe true
            halfPush.pushVelocityX(PushKind.STORM) shouldBe (-2.75f * PPM plusOrMinus 0.01f * PPM)
            zeroPush.isFullPush(PushKind.STORM) shouldBe true
            zeroPush.isPushedBy(PushKind.STORM) shouldBe true
            zeroPush.pushVelocityX(PushKind.STORM) shouldBe 0f
            zeroScale.tileX() shouldBe (15f plusOrMinus 0.0001f)
        }

        it("does not mark the telegraph, the ramp or the tail as a full push, and marks no push in calm") {
            val zone = zone(offset = CALM)
            val drifter = drifter(19f)
            val push = drifter.getComponent(PushComponent::class)!!

            step(0.5f)
            withClue("telegraph") {
                push.isPushedBy(PushKind.STORM) shouldBe true
                push.isFullPush(PushKind.STORM) shouldBe false
            }

            step(TELEGRAPH - 0.5f + 0.1f)
            withClue("ramp, 0.1 s into the gust") {
                zone.phase shouldBe StormPhase.GUST
                push.isFullPush(PushKind.STORM) shouldBe false
            }

            step(0.4f)
            withClue("full gust") { push.isFullPush(PushKind.STORM) shouldBe true }

            step(2.1f)
            withClue("tail, 0.1 s into the calm") {
                zone.phase shouldBe StormPhase.CALM
                push.isPushedBy(PushKind.STORM) shouldBe true
                push.isFullPush(PushKind.STORM) shouldBe false
            }

            step(StormLookTime.TAIL_DURATION)
            withClue("calm after the tail") {
                zone.phase shouldBe StormPhase.CALM
                push.isPushedBy(PushKind.STORM) shouldBe false
            }
        }

        it("does not mark the push in a partial shelter as a full push") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 1f))))
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(11f)

            step(0.1f)

            val push = drifter.getComponent(PushComponent::class)!!
            push.isPushedBy(PushKind.STORM) shouldBe true
            push.isFullPush(PushKind.STORM) shouldBe false
        }

        it("uses the push of the spawn property") {
            zone(offset = GUST_START + 0.3f, ConstKeys.PUSH to 4f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 2f) plusOrMinus TOLERANCE)
        }

        it("moves with the wind to the right") {
            zone(offset = GUST_START + 0.3f, ConstKeys.DIRECTION to ConstKeys.RIGHT)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f + 2.75f) plusOrMinus TOLERANCE)
        }

        it("ramps up from half to the full push over the first 0.3 s of the gust") {
            zone(offset = GUST_START)
            val drifter = drifter(10f)

            step(0.3f)

            drifter.tileX() shouldBe ((10f - 0.75f * 5.5f * 0.3f) plusOrMinus 0.05f)
        }

        it("does not move a body in calm") {
            zone(offset = 1f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
        }

        it("moves a body at half the push through the telegraph") {
            zone(offset = CALM)
            val drifter = drifter(10f)

            step(TELEGRAPH - 0.1f)

            drifter.tileX() shouldBe ((10f - 0.5f * 5.5f * (TELEGRAPH - 0.1f)) plusOrMinus TOLERANCE)
        }

        it("does not move a body in a long telegraph until the veil shows, then moves it at half the push") {
            zone(offset = CALM + 0.5f, ConstKeys.TELEGRAPH to 3f)
            val drifter = drifter(10f)

            step(0.9f)
            withClue("1.4 s into a 3 s telegraph") { drifter.tileX() shouldBe (10f plusOrMinus 0.0001f) }

            step(0.5f)
            withClue("0.4 s of veil") { drifter.tileX() shouldBe ((10f - 0.5f * 5.5f * 0.4f) plusOrMinus 0.1f) }
        }

        it("fades from the full push to half over the tail of the gust, then stops") {
            zone(offset = GUST_START + 2.4f)
            val drifter = drifter(10f)

            step(0.1f + StormLookTime.TAIL_DURATION + 0.5f)

            drifter.tileX() shouldBe ((10f - 0.55f - 0.75f * 5.5f * StormLookTime.TAIL_DURATION) plusOrMinus 0.1f)
        }

        it("does not move a sheltered body") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 2f))))
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)

            step(0.5f)

            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
        }

        it("moves a body a third out of the pocket of a 1-tile-tall rock at half the push") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 1f))))
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(11f)

            step(0.2f)

            drifter.tileX() shouldBe ((11f - 0.5f * 5.5f * 0.2f) plusOrMinus TOLERANCE)
        }

        it("gives the full push to a body more than three quarters out of a pocket") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 1f))))
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(8.2f)

            step(0.2f)

            drifter.tileX() shouldBe ((8.2f - 5.5f * 0.2f) plusOrMinus TOLERANCE)
        }

        it("does not move a body whose center is outside the zone") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(25f)

            step(0.5f)

            drifter.tileX() shouldBe (25f plusOrMinus 0.0001f)
        }

        it("scales the push by the storm scale of the push component") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f, stormScale = 0.5f)

            step(0.5f)

            drifter.tileX() shouldBe ((10f - 1.375f) plusOrMinus TOLERANCE)
        }

        it("does not move a body that has not opted in, as X") {
            zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f, stormScale = null)

            step(0.5f)

            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
        }

        it("moves two players, each by its own push") {
            zone(offset = GUST_START + 0.3f)
            val first = drifter(10f)
            val second = drifter(10f, grounded = false)

            step(0.5f)

            first.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
            second.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
        }
    }

    describe("the push at a bounds, as a query") {

        fun tileBounds(x: Float) = GameRectangle(x * PPM, PPM, PPM, 1.5f * PPM)

        it("is the full push in a gust, the same as the push that a body there gets") {
            val zone = zone(offset = GUST_START + 0.3f)
            val drifter = drifter(10f)
            step(0.1f)

            val bodyPush = drifter.getComponent(PushComponent::class)!!.pushVelocityX(PushKind.STORM)
            zone.pushVelocityXAt(drifter.body.getBounds(GameRectangle())) shouldBe (bodyPush plusOrMinus 0.0001f)
            zone.pushVelocityXAt(tileBounds(10f)) shouldBe (-5.5f * PPM plusOrMinus 0.01f * PPM)
        }

        it("is half the push in the telegraph") {
            val zone = zone(offset = CALM)
            step(0.5f)

            zone.pushVelocityXAt(tileBounds(10f)) shouldBe (-2.75f * PPM plusOrMinus 0.01f * PPM)
        }

        it("is none in calm") {
            val zone = zone(offset = 1f)
            step(0.1f)

            zone.pushVelocityXAt(tileBounds(10f)) shouldBe 0f
        }

        it("fades from the full push at the gust end to half the push at the tail end, then is none") {
            val zone = zone(offset = GUST_START + 2.4f)
            val tail = StormLookTime.TAIL_DURATION
            fun tailPush() = -5.5f * PPM * (1f - 0.5f * zone.timeInPhase / tail)

            step(0.1f + STEP)
            withClue("just after the gust end") {
                zone.phase shouldBe StormPhase.CALM
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe (tailPush() plusOrMinus 0.01f * PPM)
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe (-5.5f * PPM plusOrMinus 0.05f * PPM)
            }

            step(tail / 2f - STEP)
            withClue("mid-tail") {
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe (tailPush() plusOrMinus 0.01f * PPM)
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe (-0.75f * 5.5f * PPM plusOrMinus 0.05f * PPM)
            }

            step(tail / 2f - 2f * STEP)
            withClue("at the tail end") {
                zone.inGustTail shouldBe true
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe (-2.75f * PPM plusOrMinus 0.05f * PPM)
            }

            step(3f * STEP)
            withClue("after the tail") {
                zone.inGustTail shouldBe false
                zone.phase shouldBe StormPhase.CALM
                zone.pushVelocityXAt(tileBounds(10f)) shouldBe 0f
            }
        }

        it("is none in a lee in the tail") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 2f))))
            val zone = zone(offset = GUST_START + 2.4f)
            step(0.3f)

            zone.inGustTail shouldBe true
            zone.pushVelocityXAt(tileBounds(10f)) shouldBe (0f plusOrMinus 0.0001f)
            zone.pushVelocityXAt(tileBounds(15f)) shouldNotBe 0f
        }

        it("is none in a lee and for a bounds whose center is outside the zone") {
            useMap(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(12f, 1f, 1f, 2f))))
            val zone = zone(offset = GUST_START + 0.3f)
            step(0.1f)

            zone.pushVelocityXAt(tileBounds(10f)) shouldBe (0f plusOrMinus 0.0001f)
            zone.pushVelocityXAt(tileBounds(25f)) shouldBe (0f plusOrMinus 0.0001f)
        }
    }

    describe("the rooms") {

        fun phases(recorder: PhaseRecorder) = recorder.events.map { it.getProperty(ConstKeys.PHASE) }

        fun runEvents() = services.events.run()

        it("throws at spawn without a room list, and with a spawn type other than spawn_now") {
            val noRoom = zoneProps(0f, STORM_TEST_ROOM, emptyArray<Pair<String, Any>>())
            noRoom.remove(ConstKeys.ROOM)
            shouldThrowAtSpawn(noRoom)

            shouldThrowAtSpawn(zoneProps(0f, STORM_TEST_ROOM, arrayOf(ConstKeys.SPAWN_TYPE to "spawn_room")))
        }

        it("sleeps until PLAYER_READY in one of its rooms: no event and no push before it") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            sleepingZone(offset = GUST_START + 0.3f, rooms = "a, b")
            val drifter = drifter(10f)

            wakeStormZones(services, stormTestRoom("other"))
            step(0.5f)
            runEvents()
            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)
            recorder.events.size shouldBe 0

            wakeStormZones(services, stormTestRoom("b"))
            runEvents()
            step(0.5f)
            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE)
            drifter.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
        }

        it("wakes at its offset at the end of a transition into one of its rooms") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            sleepingZone(offset = GUST_START + 0.3f, rooms = "a,b")
            val drifter = drifter(10f)
            wakeStormZones(services, stormTestRoom("other"))

            sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("a"))
            step(0.5f)
            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)

            sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("a"))
            runEvents()
            step(0.5f)
            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE)
            drifter.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
        }

        it("keeps its time through a transition between two of its rooms") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            sleepingZone(offset = 0f, rooms = "a,b")
            wakeStormZones(services, stormTestRoom("a"))
            runEvents()
            step(CALM + 0.5f)
            runEvents()

            sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("b"))
            sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("b"))
            step(TELEGRAPH)
            runEvents()

            phases(recorder) shouldBe listOf(PushHazardPhase.CLEAR, PushHazardPhase.WARNING, PushHazardPhase.ACTIVE)
        }

        describe("in a transition between two of its rooms") {

            fun beginTransition(room: String) {
                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom(room))
                services.levelState.roomTransition = true
            }

            fun endTransition(room: String) {
                services.levelState.roomTransition = false
                sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom(room))
            }

            it("runs a telegraph into its gust and the gust to its end, and plays the tail to its end") {
                val recorder = PhaseRecorder()
                services.events.addListener(recorder)
                val zone = sleepingZone(offset = GUST_START - 0.5f, rooms = "a,b")
                wakeStormZones(services, stormTestRoom("a"))
                runEvents()

                beginTransition("b")
                step(0.5f + 2.5f + 0.1f)
                runEvents()

                phases(recorder) shouldBe
                    listOf(PushHazardPhase.WARNING, PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
                zone.phase shouldBe StormPhase.CALM
                zone.inGustTail shouldBe true
                step(StormLookTime.TAIL_DURATION)
                zone.stormVisible shouldBe false
                services.levelState.roomTransition shouldBe true
            }

            it("holds a calm at its end until the transition ends, then telegraphs") {
                val recorder = PhaseRecorder()
                services.events.addListener(recorder)
                val zone = sleepingZone(offset = 0f, rooms = "a,b")
                wakeStormZones(services, stormTestRoom("a"))
                runEvents()
                step(CALM - 0.5f)

                beginTransition("b")
                step(2f)
                runEvents()
                zone.phase shouldBe StormPhase.CALM
                zone.timeInPhase shouldBe (CALM plusOrMinus 0.0001f)
                zone.stormVisible shouldBe false
                phases(recorder) shouldBe listOf(PushHazardPhase.CLEAR)

                endTransition("b")
                step(0.1f)
                runEvents()
                zone.phase shouldBe StormPhase.TELEGRAPH
                zone.timeInPhase shouldBe (0.1f plusOrMinus TOLERANCE)
                phases(recorder) shouldBe listOf(PushHazardPhase.CLEAR, PushHazardPhase.WARNING)
            }
        }

        it("goes calm at the start of a transition out of its rooms: the event, the sounds, the push") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            val player = ZoneTestPlayer(services)
            services.players.register(PlayerSlot(0), player)
            player.spawn(props(ConstKeys.POSITION pairTo Vector2(10f * PPM, 2f * PPM))) shouldBe true
            sleepingZone(offset = GUST_START + 0.5f, rooms = "a")
            wakeStormZones(services, stormTestRoom("a"))
            val drifter = drifter(10f)
            step(0.1f)
            runEvents()
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }
            val before = drifter.tileX()

            sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
            runEvents()
            step(0.5f)

            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
            verify(exactly = 1) { services.audio.stopSound(SoundAsset.STORM_GUST_LOOP_SOUND) }
            drifter.tileX() shouldBe (before plusOrMinus 0.0001f)
            drifter.getComponent(PushComponent::class)!!.pushVelocityX(PushKind.STORM) shouldBe 0f
        }

        describe("leaving its rooms") {

            fun SandstormZone.exposed() = GameRectangle(10f * PPM, PPM, PPM, 1.5f * PPM)

            fun fadingZone(offset: Float): SandstormZone {
                val zone = sleepingZone(offset = offset, rooms = "a")
                wakeStormZones(services, stormTestRoom("a"))
                runEvents()
                step(0.1f)
                return zone
            }

            it("in the gust stops the push at once") {
                val zone = fadingZone(GUST_START + 0.5f)
                zone.pushVelocityXAt(zone.exposed()) shouldNotBe 0f

                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))

                zone.pushVelocityXAt(zone.exposed()) shouldBe 0f
            }

            it("in the gust draws the tail, then goes dormant") {
                val zone = fadingZone(GUST_START + 0.5f)

                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(0.1f)
                zone.stormVisible shouldBe true
                zone.inGustTail shouldBe true
                zone.pushVelocityXAt(zone.exposed()) shouldBe 0f
                step(StormLookTime.TAIL_DURATION - 0.3f)
                zone.stormVisible shouldBe true

                step(0.4f)
                zone.stormVisible shouldBe false
                zone.phase shouldBe StormPhase.CALM
                zone.pushVelocityXAt(zone.exposed()) shouldBe 0f
                step(CALM + TELEGRAPH)
                zone.phase shouldBe StormPhase.CALM
            }

            it("in the telegraph also fades") {
                val recorder = PhaseRecorder()
                services.events.addListener(recorder)
                val zone = fadingZone(GUST_START - 1f)
                zone.stormVisible shouldBe true

                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(0.1f)
                zone.stormVisible shouldBe true
                zone.pushVelocityXAt(zone.exposed()) shouldBe 0f

                step(StormLookTime.TAIL_DURATION + 0.05f)
                zone.stormVisible shouldBe false
                phases(recorder) shouldBe listOf(PushHazardPhase.WARNING, PushHazardPhase.CLEAR)
            }

            it("in a clear calm goes dormant at once") {
                val zone = fadingZone(0f)
                zone.stormVisible shouldBe false

                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(CALM + TELEGRAPH + 0.5f)

                zone.phase shouldBe StormPhase.CALM
                zone.stormVisible shouldBe false
            }

            it("coming back during the fade restarts the cycle at calm") {
                val zone = fadingZone(GUST_START + 0.5f)
                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(0.3f)
                zone.stormVisible shouldBe true

                sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("a"))
                step(0.1f)

                zone.phase shouldBe StormPhase.CALM
                zone.stormVisible shouldBe false
                step(StormLookTime.TAIL_DURATION + 0.1f)
                zone.phase shouldBe StormPhase.CALM
                zone.stormVisible shouldBe false
            }

            it("keeps the debris in the air moving through the tail") {
                camera.viewportWidth = 16f * PPM
                camera.viewportHeight = 14f * PPM
                camera.position.set(8f * PPM, 7f * PPM, 0f)
                val zone = fadingZone(GUST_START - 0.05f)
                step(0.3f)
                val batch = mockk<Batch>(relaxed = true)
                val chipXs = mutableListOf<Float>()
                every {
                    batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
                } answers { chipXs.add(secondArg<Float>()) }
                zone.drawLayer(SandstormZone.DEBRIS_PRIORITY, batch)
                val before = chipXs.toList()
                before.isNotEmpty() shouldBe true

                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(0.1f)
                chipXs.clear()
                zone.drawLayer(SandstormZone.DEBRIS_PRIORITY, batch)

                zone.stormVisible shouldBe true
                chipXs.size shouldBe before.size
                chipXs[0] shouldNotBe before[0]
            }

            it("at a level reset during the fade goes dormant at once") {
                val zone = fadingZone(GUST_START + 0.5f)
                sendRoomEvent(services, EventType.BEGIN_ROOM_TRANS, stormTestRoom("other"))
                step(0.3f)
                zone.stormVisible shouldBe true

                sendRoomEvent(services, EventType.LEVEL_RESET, null)
                step(0.1f)

                zone.stormVisible shouldBe false
            }
        }

        it("wakes and sleeps on a room change with no transition") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            sleepingZone(offset = GUST_START + 0.3f, rooms = "a")
            wakeStormZones(services, stormTestRoom("other"))

            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom("a"))
            runEvents()
            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom("other"))
            runEvents()

            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
        }

        it("does not wake on a room event before PLAYER_READY, as while the player beams in") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            sleepingZone(offset = GUST_START + 0.3f, rooms = "a")
            val drifter = drifter(10f)

            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom("a"))
            sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("a"))
            step(0.5f)
            runEvents()
            recorder.events.size shouldBe 0
            drifter.tileX() shouldBe (10f plusOrMinus 0.0001f)

            wakeStormZones(services, stormTestRoom("a"))
            step(0.5f)
            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE)
            drifter.tileX() shouldBe ((10f - 2.75f) plusOrMinus TOLERANCE)
        }

        it("goes calm at LEVEL_RESET and stays asleep through the respawn's room event until PLAYER_READY") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            val player = ZoneTestPlayer(services)
            services.players.register(PlayerSlot(0), player)
            player.spawn(props(ConstKeys.POSITION pairTo Vector2(10f * PPM, 2f * PPM))) shouldBe true
            zone(offset = GUST_START + 0.5f)
            val drifter = drifter(10f)
            step(0.1f)
            runEvents()
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }

            sendRoomEvent(services, EventType.LEVEL_RESET, null)
            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom())
            val before = drifter.tileX()
            step(0.5f)
            runEvents()
            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
            verify(exactly = 1) { services.audio.stopSound(SoundAsset.STORM_GUST_LOOP_SOUND) }
            drifter.tileX() shouldBe (before plusOrMinus 0.0001f)

            wakeStormZones(services)
            step(0.5f)
            phases(recorder) shouldBe listOf(PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR, PushHazardPhase.ACTIVE)
            drifter.tileX() shouldBe ((before - 2.75f) plusOrMinus TOLERANCE)
        }

        it("restarts at its offset at PLAYER_READY, as after a death") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            zone(offset = 0f)
            runEvents()
            step(CALM + 0.5f)
            runEvents()

            wakeStormZones(services)
            runEvents()

            phases(recorder) shouldBe listOf(PushHazardPhase.CLEAR, PushHazardPhase.WARNING, PushHazardPhase.CLEAR)
        }

        it("takes the gust length of the room where the telegraph starts, not of a room it enters later") {
            val recorder = PhaseRecorder()
            services.events.addListener(recorder)
            val longGust = stormTestRoom("a")
            val shortGust = stormTestRoom("b", SandstormZone.ROOM_GUST_KEY to 1f)
            sleepingZone(offset = 0f, rooms = "a,b")
            wakeStormZones(services, longGust)
            runEvents()

            services.levelState.currentRoomSupplier = { shortGust }
            sendRoomEvent(services, EventType.END_ROOM_TRANS, shortGust)
            step(CALM + 0.5f)
            services.levelState.currentRoomSupplier = { longGust }
            sendRoomEvent(services, EventType.END_ROOM_TRANS, longGust)
            step(TELEGRAPH + 0.7f)
            runEvents()

            phases(recorder) shouldBe
                listOf(PushHazardPhase.CLEAR, PushHazardPhase.WARNING, PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
        }

        it("throws for a storm_gust that is not a float") {
            sleepingZone(offset = 0f)
            shouldThrow<IllegalArgumentException> {
                wakeStormZones(services, stormTestRoom(STORM_TEST_ROOM, SandstormZone.ROOM_GUST_KEY to "6"))
            }
        }
    }

    describe("the storm sounds") {

        fun playerAt(x: Float): ZoneTestPlayer {
            val player = ZoneTestPlayer(services)
            services.players.register(PlayerSlot(0), player)
            player.spawn(props(ConstKeys.POSITION pairTo Vector2(x * PPM, 2f * PPM))) shouldBe true
            return player
        }

        fun verifyStopped(times: Int) {
            verify(exactly = times) { services.audio.stopSound(SoundAsset.STORM_GUST_LOOP_SOUND) }
            verify(exactly = times) { services.audio.stopSound(SoundAsset.STORM_GUST_HIT_SOUND) }
            verify(exactly = times) { services.audio.stopSound(SoundAsset.STORM_TELEGRAPH_SOUND) }
        }

        it("plays the telegraph at its start, the hit and the loop at the gust start, and stops all at the gust end") {
            playerAt(10f)
            zone(offset = 0f)
            engine.update(0f)

            step(CALM + 0.1f)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_TELEGRAPH_SOUND, false) }
            verify(exactly = 0) { services.audio.playSound(SoundAsset.STORM_GUST_HIT_SOUND, any()) }
            verify(exactly = 0) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, any()) }

            step(TELEGRAPH)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_HIT_SOUND, false) }
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }
            verifyStopped(times = 0)

            step(2.5f)
            verifyStopped(times = 1)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }
        }

        it("starts the loop with no hit for a player in the zone in a gust, and stops it when the zone is destroyed") {
            playerAt(10f)
            val zone = zone(offset = GUST_START + 0.5f)
            engine.update(0f)
            step(0.1f)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }
            verify(exactly = 0) { services.audio.playSound(SoundAsset.STORM_GUST_HIT_SOUND, any()) }
            verifyStopped(times = 0)

            zone.destroy()
            engine.update(0f)

            verifyStopped(times = 1)
        }

        it("plays and stops no sound when no player is in the zone") {
            playerAt(25f)
            zone(offset = 0f)
            engine.update(0f)

            step(CALM + TELEGRAPH + 2.5f + 0.2f)

            verify(exactly = 0) { services.audio.playSound(any<SoundAsset>(), any()) }
            verify(exactly = 0) { services.audio.stopSound(any<SoundAsset>()) }
        }

        it("stops the storm sounds when the player leaves the zone in a gust, and starts the loop on the way back") {
            val player = playerAt(10f)
            zone(offset = GUST_START - 0.1f)
            engine.update(0f)
            step(0.2f)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }

            player.body.setCenter(25f * PPM, 2f * PPM)
            step(0.1f)
            verifyStopped(times = 1)

            player.body.setCenter(10f * PPM, 2f * PPM)
            step(0.1f)
            verify(exactly = 2) { services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true) }
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STORM_GUST_HIT_SOUND, false) }
        }

        it("plays the hit louder than the loop") {
            (SoundAsset.STORM_GUST_HIT_SOUND.volume > SoundAsset.STORM_GUST_LOOP_SOUND.volume) shouldBe true
        }
    }

    describe("the sheets on the screen") {

        val sheetPriorities = listOf(
            SandstormZone.VEIL_PRIORITY, SandstormZone.BACK_STRIPS_PRIORITY, SandstormZone.SHINE_PRIORITY,
            SandstormZone.FRONT_STRIPS_PRIORITY, SandstormZone.FRONT_PRIORITY
        )

        fun drawnQuads(zone: SandstormZone): List<GameRectangle> {
            val batch = mockk<Batch>(relaxed = true)
            val quads = mutableListOf<GameRectangle>()
            every {
                batch.draw(
                    any<Texture>(), any(), any(), any(), any(), any<Int>(), any<Int>(), any<Int>(), any<Int>(), any(), any()
                )
            } answers {
                val quad = GameRectangle(
                    x = arg(1),
                    y = arg(2),
                    width = arg(3),
                    height = arg(4)
                )
                quads.add(quad)
            }
            sheetPriorities.forEach { priority ->
                zone.drawLayer(
                    priority = priority,
                    batch = batch
                )
            }
            return quads
        }

        it("shows no quad in the calm, in a dormant zone and after the fade out of the rooms") {
            drawnQuads(sleepingZone(offset = GUST_START + 0.5f)).size shouldBe 0
            engine.reset()
            val calmZone = zone(offset = 0f)
            step(0.1f)
            drawnQuads(calmZone).size shouldBe 0
            engine.reset()

            val zone = zone(offset = GUST_START + 0.5f)
            step(0.1f)
            drawnQuads(zone).isNotEmpty() shouldBe true
            sendRoomEvent(
                services = services,
                type = EventType.BEGIN_ROOM_TRANS,
                room = stormTestRoom("other")
            )
            step(StormLookTime.TAIL_DURATION + 0.1f)
            drawnQuads(zone).size shouldBe 0
        }

        it("puts each quad on the NES pixel grid, also from a camera that is off it") {
            camera.viewportWidth = 16f * PPM
            camera.position.set(10f * PPM + 0.7f, 7f * PPM + 1.3f, 0f)
            val zone = zone(offset = GUST_START + 0.5f)
            step(0.1f)

            val quads = drawnQuads(zone)

            quads.isNotEmpty() shouldBe true
            quads.forEach { quad ->
                withClue("$quad") {
                    quad.getX() % 2f shouldBe 0f
                    quad.getY() % 2f shouldBe 0f
                }
            }
        }
    }

    describe("the calm dust") {

        fun SandstormZone.drawsCalmDust(): Boolean {
            val batch = mockk<Batch>(relaxed = true)
            var draws = 0
            every {
                batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
            } answers { draws++ }
            drawLayer(
                priority = SandstormZone.CALM_DUST_PRIORITY,
                batch = batch
            )
            return draws > 0
        }

        fun SandstormZone.drawsCalmDustAfter(type: EventType, room: String): Boolean {
            sendRoomEvent(
                services = services,
                type = type,
                room = stormTestRoom(room)
            )
            step(0.1f)
            return drawsCalmDust()
        }

        it("blows in every phase in the rooms of the zone, also before the first storm") {
            listOf(0f, CALM + 0.5f, GUST_START + 1f).forEach { offset ->
                val zone = zone(offset = offset)
                step(0.1f)
                withClue("offset $offset") { zone.drawsCalmDust() shouldBe true }
                engine.reset()
            }
        }

        it("starts with the transition into its rooms and stops at the end of the transition out of them") {
            val zone = sleepingZone(
                offset = 0f,
                rooms = "a,b"
            )
            wakeStormZones(
                services = services,
                room = stormTestRoom("other")
            )
            step(0.1f)
            zone.drawsCalmDust() shouldBe false

            zone.drawsCalmDustAfter(EventType.BEGIN_ROOM_TRANS, "a") shouldBe true
            zone.drawsCalmDustAfter(EventType.END_ROOM_TRANS, "a") shouldBe true
            zone.drawsCalmDustAfter(EventType.BEGIN_ROOM_TRANS, "b") shouldBe true
            zone.drawsCalmDustAfter(EventType.END_ROOM_TRANS, "b") shouldBe true
            zone.drawsCalmDustAfter(EventType.BEGIN_ROOM_TRANS, "other") shouldBe true
            zone.drawsCalmDustAfter(EventType.END_ROOM_TRANS, "other") shouldBe false
        }

        it("starts and stops at once at a room change with no transition") {
            val zone = sleepingZone(
                offset = 0f,
                rooms = "a"
            )
            zone.drawsCalmDustAfter(EventType.SET_TO_ROOM_NO_TRANS, "a") shouldBe true
            zone.drawsCalmDustAfter(EventType.SET_TO_ROOM_NO_TRANS, "other") shouldBe false
        }
    }

    describe("the draw order") {

        it("draws far and mid, the shine, the actors, near to grit, the debris and the front dust in this order") {
            val actors = getMegamanSpritePriority(DrawingPriority())
            val order = listOf(
                SandstormZone.BACK_STRIPS_PRIORITY, SandstormZone.SHINE_PRIORITY, SandTornado.BACK_PRIORITY, actors,
                SandTornado.FRONT_PRIORITY, SandstormZone.FRONT_STRIPS_PRIORITY, SandstormZone.DEBRIS_PRIORITY,
                SandTornado.PUFF_PRIORITY, SandstormZone.FRONT_PRIORITY
            )
            order.zipWithNext().forEach { (lower, higher) ->
                withClue("$lower before $higher") { (lower < higher) shouldBe true }
            }
        }
    }
})
