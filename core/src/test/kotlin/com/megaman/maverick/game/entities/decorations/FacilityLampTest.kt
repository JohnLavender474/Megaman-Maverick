package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.decorations.FacilityLamp.LampState
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.receiver
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()
private const val FRAME = 1f / 60f
private const val SPAWN_ROOM = "lamp_room"

class FacilityLampTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine()
        services = testServices(engine = engine)
        val atlas = oneRegionAtlas(192, 48)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    afterEach {
        engine.reset()
        unmockkAll()
    }

    fun FacilityLamp.spawnLamp(type: String = "small"): FacilityLamp {
        val width = if (type == "strip") 4f else 3f
        spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, width * PPM, 3f * PPM),
                ConstKeys.TYPE pairTo type,
                SpawnType.SPAWN_ROOM pairTo SPAWN_ROOM
            )
        ) shouldBe true
        engine.update(0f)
        return this
    }

    fun FacilityLamp.sensor(): IFixture {
        var sensor: IFixture? = null
        body.forEachFixture { if (it.getType() == FixtureType.CONSUMER) sensor = it }
        return sensor!!
    }

    fun projectileFixture(type: FixtureType = FixtureType.PROJECTILE): IFixture {
        val fixture = Fixture(Body(BodyType.DYNAMIC), type, GameRectangle())
        fixture.putProperty(ConstKeys.ENTITY, FacilityLamp(services))
        return fixture
    }

    fun FacilityLamp.contact(state: ProcessState) = sensor().receiver(Receivers.CONSUMER)!!(state, projectileFixture())

    fun FacilityLamp.step(seconds: Float) {
        val updatables = getComponent(UpdatablesComponent::class)!!.updatables
        repeat((seconds / FRAME).toInt() + 1) { updatables.values().forEach { it.update(FRAME) } }
    }

    fun FacilityLamp.culledOn(type: EventType, roomName: String? = null): Boolean {
        val event = Event(type)
        roomName?.let { event.properties.put(ConstKeys.ROOM, RectangleMapObject().apply { name = it }) }
        services.events.submitEvent(event)
        services.events.run()
        return getComponent(CullablesComponent::class)!!.cullables.values().any { it.shouldBeCulled(0f) }
    }

    describe("the hits of a FacilityLamp") {
        it("cracks on the first projectile and goes out on the second") {
            val lamp = FacilityLamp(services).spawnLamp()
            lamp.state shouldBe LampState.LIT

            lamp.contact(ProcessState.BEGIN)
            lamp.state shouldBe LampState.CRACK_HIT
            lamp.step(1f)
            lamp.state shouldBe LampState.CRACKED

            lamp.contact(ProcessState.BEGIN)
            lamp.state shouldBe LampState.BREAK_HIT
            lamp.step(1f)
            lamp.state shouldBe LampState.OUT
        }

        it("counts one projectile once while it stays in the lamp") {
            val lamp = FacilityLamp(services).spawnLamp()
            lamp.contact(ProcessState.BEGIN)
            lamp.contact(ProcessState.CONTINUE)
            lamp.contact(ProcessState.END)
            lamp.state shouldBe LampState.CRACK_HIT
        }

        it("stays out after more projectiles") {
            val lamp = FacilityLamp(services).spawnLamp()
            repeat(2) { lamp.contact(ProcessState.BEGIN) }
            lamp.step(1f)
            lamp.contact(ProcessState.BEGIN)
            lamp.state shouldBe LampState.OUT
        }

        it("senses projectiles and nothing else") {
            val filter = FacilityLamp(services).spawnLamp().sensor().receiver(Receivers.FILTER)!!
            filter(projectileFixture()) shouldBe true
            filter(projectileFixture(FixtureType.BODY)) shouldBe false
            filter(projectileFixture(FixtureType.BLOCK)) shouldBe false
        }

        it("senses below the ceiling, as wide as the lamp") {
            FacilityLamp(services).spawnLamp().body.getBounds() shouldBe
                GameRectangle(1f * PPM, 1.25f * PPM, PPM, PPM)
            FacilityLamp(services).spawnLamp("strip").body.getBounds() shouldBe
                GameRectangle(1f * PPM, 1.25f * PPM, 2f * PPM, PPM)
        }
    }

    describe("the light of a FacilityLamp") {
        it("flickers now and then and is lit again after it") {
            val lamp = FacilityLamp(services).spawnLamp()
            val seen = ArrayList<LampState>()
            repeat(20 * 60) {
                lamp.step(0f)
                if (seen.lastOrNull() != lamp.state) seen.add(lamp.state)
            }
            seen.take(3) shouldBe listOf(LampState.LIT, LampState.FLICKER, LampState.LIT)
        }
    }

    describe("the life of a FacilityLamp") {
        it("is whole again when it spawns anew") {
            val lamp = FacilityLamp(services).spawnLamp()
            repeat(2) { lamp.contact(ProcessState.BEGIN) }
            lamp.destroy()
            engine.update(0f)
            lamp.spawnLamp().state shouldBe LampState.LIT
        }

        it("leaves with its room, at the end of the transition") {
            FacilityLamp(services).spawnLamp().culledOn(EventType.BEGIN_ROOM_TRANS, "other") shouldBe false
            FacilityLamp(services).spawnLamp().culledOn(EventType.END_ROOM_TRANS, SPAWN_ROOM) shouldBe false
            FacilityLamp(services).spawnLamp().culledOn(EventType.END_ROOM_TRANS, "other") shouldBe true
            FacilityLamp(services).spawnLamp().culledOn(EventType.SET_TO_ROOM_NO_TRANS, "other") shouldBe true
        }

        it("is whole again after a level reset, and stays") {
            val lamp = FacilityLamp(services).spawnLamp()
            repeat(2) { lamp.contact(ProcessState.BEGIN) }
            lamp.culledOn(EventType.LEVEL_RESET) shouldBe false
            lamp.state shouldBe LampState.LIT
        }

        it("leaves when the player is ready in another room") {
            services.levelState.currentRoomSupplier = { RectangleMapObject().apply { name = SPAWN_ROOM } }
            FacilityLamp(services).spawnLamp().culledOn(EventType.PLAYER_READY) shouldBe false
            services.levelState.currentRoomSupplier = { RectangleMapObject().apply { name = "other" } }
            FacilityLamp(services).spawnLamp().culledOn(EventType.PLAYER_READY) shouldBe true
        }
    }
})
