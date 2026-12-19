package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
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
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.special.GauntletMaster
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class StarknerStageChainTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    val killer = mockk<IGameEntity>(relaxed = true)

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
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun spawnBlueStar(): Starkner {
        val starkner = Starkner(services)
        starkner.spawn(
            props(
                ConstKeys.ID pairTo 101,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.STATE pairTo StarknerState.BLUE
            )
        ) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun endStage(starkner: Starkner) {
        starkner.depleteHealth(killer)
        engine.update(0f)
    }

    fun liveStarkners() = MegaGameEntities.getOfTag(Starkner.TAG).size

    describe("the Starkner stage chain") {
        it("goes blue, yellow, red, black hole as one entity") {
            val starkner = spawnBlueStar()
            val visited = Array<StarknerState>()
            visited.add(starkner.state)

            repeat(3) {
                endStage(starkner)
                visited.add(starkner.state)
                starkner.existenceState shouldBe EntityExistenceState.LIVE
                starkner.hasMaxHealth() shouldBe true
                liveStarkners() shouldBe 1
            }

            visited.toList() shouldBe listOf(
                StarknerState.BLUE,
                StarknerState.YELLOW,
                StarknerState.RED,
                StarknerState.BLACKHOLE
            )
        }

        it("runs no destroy runnable until the black hole ends") {
            val starkner = spawnBlueStar()
            var destroyQueuedRuns = 0
            var destroyRuns = 0
            starkner.runnablesOnDestroyQueued.put("probe") { destroyQueuedRuns++ }
            starkner.runnablesOnDestroy.put("probe") { destroyRuns++ }

            repeat(3) { endStage(starkner) }
            destroyQueuedRuns shouldBe 0
            destroyRuns shouldBe 0

            engine.update(2.1f)
            engine.update(0f)
            destroyQueuedRuns shouldBe 1
            destroyRuns shouldBe 1
        }

        it("cannot be damaged at once after a stage change, and can be after the damage time") {
            val starkner = spawnBlueStar()
            engine.update(0.3f)
            starkner.invincible shouldBe false

            endStage(starkner)

            starkner.invincible shouldBe true
            engine.update(0.3f)
            starkner.invincible shouldBe false
        }

        it("is invincible as a black hole and destroys itself after its time") {
            val starkner = spawnBlueStar()
            repeat(3) { endStage(starkner) }

            engine.update(1.9f)
            starkner.invincible shouldBe true
            starkner.existenceState shouldBe EntityExistenceState.LIVE

            engine.update(0.2f)
            engine.update(0f)
            starkner.existenceState.liveAfterUpdate shouldBe false
            liveStarkners() shouldBe 0
        }
    }

    describe("a GauntletMaster wave with one Starkner") {
        it("stays active until the black hole ends") {
            val starObject = RectangleMapObject(-16f, -16f, 32f, 32f).apply {
                name = Starkner.TAG
                properties.put(ConstKeys.ID, 7)
            }
            val master = GauntletMaster(services)
            master.spawn(
                props(
                    ConstKeys.ROOM pairTo "room",
                    ConstKeys.KEY pairTo "key",
                    "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f,
                    "${ConstKeys.WAVE}_1_1" pairTo starObject
                )
            ) shouldBe true
            var unlocks = 0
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
            val starkner = MegaGameEntities.getOfTag(Starkner.TAG).first() as Starkner

            repeat(3) { endStage(starkner) }
            engine.update(1.9f)
            services.events.run()
            starkner.state shouldBe StarknerState.BLACKHOLE
            unlocks shouldBe 0

            engine.update(0.2f)
            engine.update(0f)
            engine.update(0f)
            services.events.run()
            unlocks shouldBe 1
        }
    }
})
