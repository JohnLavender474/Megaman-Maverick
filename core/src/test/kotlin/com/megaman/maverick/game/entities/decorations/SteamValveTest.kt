package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.events.Event
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.hazards.SteamClock
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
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
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 96
        every { texture.height } returns 32
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 96, 32)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    afterEach {
        engine.reset()
        unmockkAll()
    }

    fun valveProps(vararg extra: Pair<String, Any>): Properties {
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, PPM, PPM),
            SpawnType.SPAWN_ROOM pairTo SPAWN_ROOM,
            ConstKeys.ID pairTo 7
        )
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        return spawnProps
    }

    fun spawnValve(vararg extra: Pair<String, Any>): SteamValve {
        val valve = SteamValve(services)
        valve.spawn(valveProps(*extra)) shouldBe true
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

    fun SteamValve.drawnFrame(): Int {
        val sprites = getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        return sprites.sprites.values().first().regionX / 32
    }

    fun midTurn() {
        val clock = services.updatables.get(SteamClock.KEY) as SteamClock
        val midTurnTime = SteamClock.REST_DUR + SteamClock.VALVE_TURN_DUR * 0.75f
        clock.update((midTurnTime - clock.time + SteamClock.CYCLE_DUR) % SteamClock.CYCLE_DUR)
    }

    fun submit(type: EventType) {
        services.events.submitEvent(Event(type))
        services.events.run()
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

    describe("a SteamValve with on and off events") {
        val toggles = arrayOf("off_events" to "boss_defeated", "on_events" to "level_reset")

        it("turns with the clock until an off event") {
            val valve = spawnValve(*toggles)
            midTurn()
            valve.drawnFrame() shouldBe 2
        }

        it("stands still on its first frame after an off event") {
            val valve = spawnValve(*toggles)
            submit(EventType.BOSS_DEFEATED)
            midTurn()
            valve.drawnFrame() shouldBe 0
        }

        it("turns again after an on event") {
            val valve = spawnValve(*toggles)
            submit(EventType.BOSS_DEFEATED)
            submit(EventType.LEVEL_RESET)
            midTurn()
            valve.drawnFrame() shouldBe 2
        }

        it("ignores events it does not list") {
            val valve = spawnValve(*toggles)
            submit(EventType.BOSS_DEFEATED)
            submit(EventType.PLAYER_READY)
            midTurn()
            valve.drawnFrame() shouldBe 0
        }

        it("turns again when it spawns anew") {
            val valve = spawnValve(*toggles)
            submit(EventType.BOSS_DEFEATED)
            valve.destroy()
            engine.update(0f)
            valve.spawn(valveProps(*toggles)) shouldBe true
            engine.update(0f)
            midTurn()
            valve.drawnFrame() shouldBe 2
        }

        it("does not react to an off event when it has none") {
            val valve = spawnValve()
            submit(EventType.BOSS_DEFEATED)
            midTurn()
            valve.drawnFrame() shouldBe 2
        }

        it("fails to spawn with an unknown event name") {
            SteamValve(services).spawn(valveProps("off_events" to "boss_defeatd"))
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
        }

        it("fails to spawn with an event in both lists") {
            SteamValve(services).spawn(valveProps("off_events" to "boss_defeated", "on_events" to "boss_defeated"))
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
        }
    }
})
