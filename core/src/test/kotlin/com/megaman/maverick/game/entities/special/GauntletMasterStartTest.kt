package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.enemies.Starkner
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class GauntletMasterStartTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var master: GauntletMaster

    fun room(name: String) = RectangleMapObject(-1000f, -1000f, 2000f, 2000f).also { it.name = name }

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        services = testServices(engine = engine, players = mockk<MegaPlayers>(relaxed = true))
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(Body(BodyType.ABSTRACT))
        every { target.existenceState } returns EntityExistenceState.UNSPAWNED
        every { services.players.targetFor(any()) } returns target
        MegaEntityFactory.init(services)

        val starObject = RectangleMapObject(-16f, -16f, 32f, 32f).apply {
            name = Starkner.TAG
            properties.put(ConstKeys.ID, 7)
            properties.put(ConstKeys.STATE, "blue")
        }
        master = GauntletMaster(services)
        master.spawn(
            props(
                ConstKeys.ROOM pairTo "gauntlet",
                ConstKeys.KEY pairTo "key",
                "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f,
                "${ConstKeys.WAVE}_1_1" pairTo starObject
            )
        ) shouldBe true
        engine.update(0f)
    }

    afterEach {
        services.levelState.currentRoomSupplier = null
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun starsAfterReadyIn(roomName: String): Int {
        val current = room(roomName)
        services.levelState.currentRoomSupplier = { current }
        master.onEvent(Event(EventType.PLAYER_READY))
        engine.update(0.1f)
        engine.update(0f)
        return MegaGameEntities.getOfTag(Starkner.TAG).size
    }

    describe("GauntletMaster on PLAYER_READY") {
        it("starts wave 1 when the player spawns in its room, which gets no room event") {
            starsAfterReadyIn("gauntlet") shouldBe 1
        }

        it("does not start when the player spawns in another room") {
            starsAfterReadyIn("hall") shouldBe 0
        }

        it("does not start the wave again on a second PLAYER_READY") {
            starsAfterReadyIn("gauntlet") shouldBe 1
            starsAfterReadyIn("gauntlet") shouldBe 1
        }
    }
})
