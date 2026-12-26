package com.megaman.maverick.game.entities

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesSystem
import com.maverick.game.engine.cullables.GameEntityCuller
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.systems.GameSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.enemies.DemonMet
import com.megaman.maverick.game.entities.hazards.Spike
import com.megaman.maverick.game.entities.items.HeartTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

class StaleSpawnStateTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    fun step() = engine.update(STEP)

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(CullablesSystem(object : GameEntityCuller {
                override fun cull(entity: IGameEntity) {
                    entity.destroy()
                }
            }))
        })
        services = testServices(engine = engine)
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun blockCount() = MegaGameEntities.getOfTag(Block.TAG).size

    describe("a pooled HeartTank") {
        fun contactSpawn() = RectangleMapObject(0f, 0f, PPM, PPM).apply {
            name = "Block"
            properties.put(ConstKeys.ENTITY_TYPE, "block")
        }

        fun tankProps() = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, PPM, PPM),
            ConstKeys.VALUE pairTo MegaHeartTank.C
        )

        fun liveTwice(secondLifeSpawns: Boolean): Int {
            val tank = HeartTank(services)
            tank.spawn(tankProps().apply { put("${ConstKeys.SPAWN}0", contactSpawn()) }) shouldBe true
            step()
            tank.destroy()
            step()

            val props = tankProps()
            if (secondLifeSpawns) props.put("${ConstKeys.SPAWN}0", contactSpawn())
            tank.spawn(props) shouldBe true
            step()
            val before = blockCount()

            tank.contactWithPlayer(mockk<IPlayer>(relaxed = true))
            step()

            return blockCount() - before
        }

        it("runs no contact spawn of its last life") {
            liveTwice(secondLifeSpawns = false) shouldBe 0
        }

        it("runs its own contact spawn once") {
            liveTwice(secondLifeSpawns = true) shouldBe 1
        }
    }

    describe("a DemonMet with no target property") {
        it("fails with a message that names the property") {
            val error = shouldThrow<IllegalStateException> {
                DemonMet(services).spawn(
                    props(ConstKeys.ID pairTo 7, ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, PPM, PPM))
                )
                step()
            }

            error.message!! shouldContain "'${ConstKeys.TARGET}'"
        }
    }

    describe("a Spike with cull_events") {
        fun spikeProps(events: String) = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, PPM, PPM),
            ConstKeys.REGION pairTo "Spike",
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
            ConstKeys.CULL_EVENTS pairTo events,
            "${ConstKeys.HAS}_${ConstKeys.BLOCK}" pairTo false
        )

        fun send(type: EventType) {
            services.events.submitEvent(Event(type))
            services.events.run()
            step()
            step()
        }

        fun spikeCount() = MegaGameEntities.getOfTag(Spike.TAG).size

        it("is culled on a listed event, in each life") {
            val spike = Spike(services)

            repeat(2) {
                spike.spawn(spikeProps("player_ready")) shouldBe true
                step()
                spikeCount() shouldBe 1

                send(EventType.PLAYER_READY)

                spikeCount() shouldBe 0
            }
        }

        it("takes the standard events for an empty list") {
            Spike(services).spawn(spikeProps("")) shouldBe true
            step()

            send(EventType.BEGIN_ROOM_TRANS)

            spikeCount() shouldBe 0
        }

        it("does not keep the events of its last life") {
            val spike = Spike(services)
            spike.spawn(spikeProps("player_ready")) shouldBe true
            step()
            spike.destroy()
            step()
            spike.spawn(spikeProps("level_reset")) shouldBe true
            step()

            send(EventType.PLAYER_READY)

            spikeCount() shouldBe 1
        }
    }
})
