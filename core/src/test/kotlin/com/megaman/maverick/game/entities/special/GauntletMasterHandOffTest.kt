package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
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
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class GauntletMasterHandOffTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var master: GauntletMaster
    var unlocks = 0

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        services = testServices(engine = engine, players = mockk<MegaPlayers>(relaxed = true))
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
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
                ConstKeys.ROOM pairTo "room",
                ConstKeys.KEY pairTo "key",
                "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f,
                "${ConstKeys.WAVE}_1_1" pairTo starObject
            )
        ) shouldBe true
        unlocks = 0
        services.events.addListener(object : IEventListener {
            override val eventKeyMask = objectSetOf<Any>(EventType.UNLOCK_GATE)

            override fun onEvent(event: Event) {
                unlocks++
            }
        })
        engine.update(0f)
        val room = RectangleMapObject(-1000f, -1000f, 2000f, 2000f).apply { name = "room" }
        master.onEvent(Event(EventType.END_ROOM_TRANS, props(ConstKeys.ROOM pairTo room)))
        engine.update(0.1f)
        engine.update(0f)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun waveStar() = MegaGameEntities.getOfTag(Starkner.TAG).first() as Starkner

    fun spawnStar(id: Int): Starkner {
        val star = Starkner(services)
        star.spawn(props(ConstKeys.ID pairTo id, ConstKeys.POSITION pairTo Vector2())) shouldBe true
        return star
    }

    fun runAndCountUnlocks(): Int {
        engine.update(0f)
        engine.update(0f)
        services.events.run()
        return unlocks
    }

    describe("GauntletMaster.handOff") {
        it("does not end the wave on the destroy of from, and ends it on the destroy of to") {
            val from = waveStar()
            val to = spawnStar(50)

            master.handOff(
                from = from,
                to = to
            )
            from.destroy()

            runAndCountUnlocks() shouldBe 0
            to.destroy()
            runAndCountUnlocks() shouldBe 1
        }

        it("watches nothing new when from is not in the wave") {
            val child = waveStar()
            val stranger = spawnStar(60)
            val to = spawnStar(61)
            engine.update(0f)

            master.handOff(
                from = stranger,
                to = to
            )
            child.destroy()

            runAndCountUnlocks() shouldBe 1
            to.existenceState shouldBe EntityExistenceState.LIVE
        }
    }
})
