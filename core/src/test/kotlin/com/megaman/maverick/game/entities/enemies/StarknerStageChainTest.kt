package com.megaman.maverick.game.entities.enemies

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
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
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
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerPhase
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.enemies.starkner.StarknerMove
import com.megaman.maverick.game.entities.special.GauntletMaster
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

class StarknerStageChainTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var target: IPlayer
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
        target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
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

    fun spawnBlueStar(extra: Properties = props()): Starkner {
        val starkner = Starkner(services)
        val spawnProps = props(
            ConstKeys.ID pairTo 101,
            ConstKeys.POSITION pairTo Vector2(),
            ConstKeys.STATE pairTo StarknerState.BLUE
        )
        spawnProps.putAll(extra)
        starkner.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun starWithId(id: Int): Starkner {
        val stars = MegaGameEntities.getOfTag(Starkner.TAG)
        var found: Starkner? = null
        for (star in stars) if (star.mapObjectId == id) {
            found shouldBe null
            found = star as Starkner
        }
        return found!!
    }

    fun endStage(starkner: Starkner): Starkner {
        starkner.depleteHealth(killer)
        engine.update(0f)
        engine.update(0f)
        val next = starWithId(starkner.mapObjectId!!)
        next shouldNotBe starkner
        starkner.existenceState shouldBe EntityExistenceState.UNSPAWNED
        return next
    }

    fun canMapSpawn(id: Int) = Starkner(services).canSpawn(props(ConstKeys.ID pairTo id))

    describe("the Starkner stage chain") {
        it("spawns a new Starkner of the next stage at the old one's spot, and destroys the old one") {
            var starkner = spawnBlueStar(
                props(ConstKeys.BOUNDS pairTo GameRectangle(-16f, -16f, 32f, 32f))
            )
            val visited = Array<StarknerState>()
            visited.add(starkner.state)

            repeat(3) { stage ->
                val spot = Vector2(100f * (stage + 1), -40f * (stage + 1))
                starkner.body.setCenter(spot)
                starkner = endStage(starkner)
                visited.add(starkner.state)
                starkner.body.getCenter() shouldBe spot
                starkner.mapObjectId shouldBe 101
                MegaGameEntities.getOfTag(Starkner.TAG).size shouldBe 1
            }

            visited.toList() shouldBe listOf(
                StarknerState.BLUE,
                StarknerState.YELLOW,
                StarknerState.RED,
                StarknerState.BLACKHOLE
            )
        }

        it("forwards the moves to each next stage") {
            every { target.existenceState } returns EntityExistenceState.LIVE
            var starkner = spawnBlueStar(props(ConstKeys.MOVES pairTo "orbit,twinkle,supernova"))

            fun firstMove(star: Starkner): StarknerMove {
                var steps = 0
                while (star.phase != StarknerPhase.TELEGRAPH) {
                    engine.update(0.05f)
                    steps++
                    (steps < 1000) shouldBe true
                }
                return star.move!!
            }

            firstMove(starkner) shouldBe StarknerMove.ORBIT
            starkner = endStage(starkner)
            firstMove(starkner) shouldBe StarknerMove.TWINKLE
            starkner = endStage(starkner)
            firstMove(starkner) shouldBe StarknerMove.SUPERNOVA
        }

        it("cannot be damaged at once after a stage change, and can be after the damage time") {
            val starkner = spawnBlueStar()
            engine.update(0.3f)
            starkner.invincible shouldBe false

            val next = endStage(starkner)

            next.invincible shouldBe true
            engine.update(0.3f)
            next.invincible shouldBe false
        }

        it("is invincible as a black hole and destroys itself after its time") {
            var starkner = spawnBlueStar()
            repeat(3) { starkner = endStage(starkner) }

            engine.update(2.9f)
            starkner.invincible shouldBe true
            starkner.existenceState shouldBe EntityExistenceState.LIVE

            engine.update(0.2f)
            engine.update(0f)
            starkner.existenceState shouldBe EntityExistenceState.UNSPAWNED
            MegaGameEntities.getOfTag(Starkner.TAG).size shouldBe 0
        }

        it("keeps the map from spawning the first star while a next stage lives") {
            var starkner = spawnBlueStar()
            canMapSpawn(101) shouldBe false

            repeat(3) {
                starkner = endStage(starkner)
                canMapSpawn(101) shouldBe false
            }

            engine.update(3.1f)
            engine.update(0f)
            canMapSpawn(101) shouldBe true
        }
    }

    describe("a GauntletMaster wave of Starkners") {
        var unlocks = 0

        fun starObject(id: Int) = RectangleMapObject(-16f, -16f, 32f, 32f).apply {
            name = Starkner.TAG
            properties.put(ConstKeys.ID, id)
            properties.put(ConstKeys.STATE, "blue")
        }

        fun startGauntlet(vararg ids: Int) {
            val master = GauntletMaster(services)
            val masterProps = props(
                ConstKeys.ROOM pairTo "room",
                ConstKeys.KEY pairTo "key",
                "${ConstKeys.START}_${ConstKeys.DELAY}" pairTo 0f
            )
            ids.forEachIndexed { index, id -> masterProps.put("${ConstKeys.WAVE}_1_${index + 1}", starObject(id)) }
            master.spawn(masterProps) shouldBe true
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
            MegaGameEntities.getOfTag(Starkner.TAG).size shouldBe ids.size
        }

        fun runAndCountUnlocks(delta: Float): Int {
            engine.update(delta)
            engine.update(0f)
            services.events.run()
            return unlocks
        }

        fun killThroughRed(id: Int): Starkner {
            var starkner = starWithId(id)
            repeat(3) {
                starkner = endStage(starkner)
                runAndCountUnlocks(0f) shouldBe 0
            }
            starkner.state shouldBe StarknerState.BLACKHOLE
            return starkner
        }

        it("stays active through blue, yellow and red, and unlocks the gate when the black hole ends") {
            startGauntlet(7)

            killThroughRed(7)
            runAndCountUnlocks(2.9f) shouldBe 0

            runAndCountUnlocks(0.2f) shouldBe 1
        }

        it("with two Starkners, unlocks the gate only when the second one's black hole ends") {
            startGauntlet(7, 8)

            killThroughRed(7)
            runAndCountUnlocks(3.1f) shouldBe 0
            MegaGameEntities.getOfTag(Starkner.TAG).size shouldBe 1

            killThroughRed(8)
            runAndCountUnlocks(2.9f) shouldBe 0
            runAndCountUnlocks(0.2f) shouldBe 1
        }

        it("keeps a next stage whose spawn is still queued, even when its pooled body is outside the room") {
            startGauntlet(7)
            val stale = MegaEntityFactory.fetch(Starkner::class)!!
            stale.init()
            stale.initialized = true
            stale.body.setCenter(50000f, 50000f)
            MegaEntityFactory.free(stale)

            val next = endStage(starWithId(7))

            next shouldBe stale
            next.existenceState shouldBe EntityExistenceState.LIVE
            next.body.getCenter() shouldBe Vector2()
            runAndCountUnlocks(0f) shouldBe 0
        }
    }
})
