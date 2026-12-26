package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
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
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.difficulty.DifficultyMode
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

    fun star(id: Int, hardModeOnly: Boolean) = RectangleMapObject(-16f, -16f, 32f, 32f).apply {
        name = Starkner.TAG
        properties.put(ConstKeys.ID, id)
        properties.put(ConstKeys.STATE, "blue")
        if (hardModeOnly) properties.put(ConstKeys.HARD_MODE_ONLY, true)
    }

    /** Runs a gauntlet whose first wave is one hard-mode star; returns the ids of the stars after 1.5 s. */
    fun starIdsIn(difficultyMode: DifficultyMode): List<Int?> {
        services.gameState.setDifficultyMode(difficultyMode)
        val gauntlet = GauntletMaster(services)
        gauntlet.spawn(
            props(
                ConstKeys.ROOM pairTo "mixed",
                ConstKeys.KEY pairTo "mixed_key",
                "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f,
                "${ConstKeys.WAVE}_1_1" pairTo star(id = 8, hardModeOnly = true),
                "${ConstKeys.WAVE}_2_1" pairTo star(id = 9, hardModeOnly = false)
            )
        ) shouldBe true
        engine.update(0f)
        val current = room("mixed")
        services.levelState.currentRoomSupplier = { current }
        gauntlet.onEvent(Event(EventType.PLAYER_READY))
        repeat(15) { engine.update(0.1f) }
        return MegaGameEntities.getOfTag(Starkner.TAG).map { it.mapObjectId }
    }

    describe("GauntletMaster with a hard mode wave") {
        it("skips it on normal and goes on to the next wave") {
            starIdsIn(DifficultyMode.NORMAL) shouldBe listOf(9)
        }

        it("spawns it on hard and waits for its end") {
            starIdsIn(DifficultyMode.HARD) shouldBe listOf(8)
        }
    }

    fun starsAfterReadyIn(roomName: String): Int {
        val current = room(roomName)
        services.levelState.currentRoomSupplier = { current }
        master.onEvent(Event(EventType.PLAYER_READY))
        engine.update(0.1f)
        engine.update(0f)
        return MegaGameEntities.getOfTag(Starkner.TAG).size
    }

    describe("GauntletMaster on a move to a room with no transition") {
        fun stars() = MegaGameEntities.getOfTag(Starkner.TAG).map { it }

        fun sendMoveTo(roomName: String, gauntlet: GauntletMaster = master) =
            gauntlet.onEvent(
                Event(
                    key = EventType.SET_TO_ROOM_NO_TRANS,
                    properties = props(ConstKeys.ROOM pairTo room(roomName))
                )
            )

        fun moveTo(roomName: String) {
            sendMoveTo(roomName)
            engine.update(0.1f)
            engine.update(0f)
        }

        fun countUnlocks(): () -> Int {
            var unlocks = 0
            services.events.addListener(object : IEventListener {
                override val eventKeyMask = objectSetOf<Any>(EventType.UNLOCK_GATE)

                override fun onEvent(event: Event) {
                    unlocks++
                }
            })
            return {
                services.events.run()
                unlocks
            }
        }

        it("ends the wave with no unlock when the room is another one, and starts at wave 1 again on the way back") {
            val unlocks = countUnlocks()
            moveTo("gauntlet")
            stars().size shouldBe 1

            moveTo("hall")
            stars().size shouldBe 0
            engine.update(0.1f)
            unlocks() shouldBe 0

            moveTo("gauntlet")
            stars().size shouldBe 1
        }

        it("keeps the wave when the room is its own") {
            val unlocks = countUnlocks()
            moveTo("gauntlet")
            val star = stars().first()

            sendMoveTo("gauntlet")

            star.existenceState shouldBe EntityExistenceState.LIVE
            engine.update(0.1f)
            engine.update(0f)
            unlocks() shouldBe 0
            star.destroy()
            engine.update(0f)
            engine.update(0f)
            unlocks() shouldBe 1
        }

        it("starts at wave 1 again after wave 2") {
            val gauntlet = GauntletMaster(services)
            gauntlet.spawn(
                props(
                    ConstKeys.ROOM pairTo "pair",
                    ConstKeys.KEY pairTo "pair_key",
                    "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f,
                    "${ConstKeys.WAVE}_1_1" pairTo star(
                        id = 8,
                        hardModeOnly = false
                    ),
                    "${ConstKeys.WAVE}_2_1" pairTo star(
                        id = 9,
                        hardModeOnly = false
                    )
                )
            ) shouldBe true
            engine.update(0f)
            fun ids() = stars().map { it.mapObjectId }
            fun run() = repeat(15) { engine.update(0.1f) }
            sendMoveTo(
                roomName = "pair",
                gauntlet = gauntlet
            )
            run()
            ids() shouldBe listOf(8)
            stars().first().destroy()
            run()
            ids() shouldBe listOf(9)

            sendMoveTo(
                roomName = "hall",
                gauntlet = gauntlet
            )
            run()
            ids() shouldBe emptyList()
            sendMoveTo(
                roomName = "pair",
                gauntlet = gauntlet
            )
            run()

            ids() shouldBe listOf(8)
        }

        it("stays cleared") {
            val unlocks = countUnlocks()
            moveTo("gauntlet")
            stars().first().destroy()
            engine.update(0f)
            engine.update(0f)
            unlocks() shouldBe 1

            moveTo("hall")
            moveTo("gauntlet")

            stars().size shouldBe 0
        }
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
