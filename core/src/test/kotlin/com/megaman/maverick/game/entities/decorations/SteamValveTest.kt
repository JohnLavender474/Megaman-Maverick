package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.events.Event
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.hazards.SteamClock
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()
private const val SPAWN_ROOM = "valve_room"

class SteamValveTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine()
        services = testServices(engine = engine)
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 96, 32)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    afterEach {
        engine.reset()
        unmockkAll()
    }

    fun spawnValve(): SteamValve {
        val valve = SteamValve(services)
        valve.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, PPM, PPM),
                SpawnType.SPAWN_ROOM pairTo SPAWN_ROOM
            )
        ) shouldBe true
        engine.update(0f)
        return valve
    }

    fun roomEvent(type: EventType, roomName: String): Event {
        val event = Event(type)
        event.properties.put(ConstKeys.ROOM, RectangleMapObject().apply { name = roomName })
        return event
    }

    fun SteamValve.culledOn(event: Event): Boolean {
        val cullables = getComponent(CullablesComponent::class)!!.cullables
        services.events.submitEvent(event)
        services.events.run()
        return cullables.values().any { it.shouldBeCulled(0f) }
    }

    describe("a SteamValve") {
        it("joins the steam clock when it spawns and leaves it when it is destroyed") {
            val valve = spawnValve()
            services.updatables.containsKey(SteamClock.KEY) shouldBe true

            valve.destroy()
            engine.update(0f)
            services.updatables.containsKey(SteamClock.KEY) shouldBe false
        }

        it("stays on screen at the start of a room transition") {
            spawnValve().culledOn(roomEvent(EventType.BEGIN_ROOM_TRANS, "other_room")) shouldBe false
        }

        it("is culled at the end of a transition into another room") {
            spawnValve().culledOn(roomEvent(EventType.END_ROOM_TRANS, "other_room")) shouldBe true
        }

        it("is not culled at the end of a transition into its spawn room") {
            spawnValve().culledOn(roomEvent(EventType.END_ROOM_TRANS, SPAWN_ROOM)) shouldBe false
        }
    }
})
