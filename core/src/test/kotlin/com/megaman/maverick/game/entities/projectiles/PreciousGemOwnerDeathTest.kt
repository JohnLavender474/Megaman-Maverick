package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.bosses.PreciousWoman.ShieldGemDef
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

class PreciousGemOwnerDeathTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var owner: TestHealthPlayer

    beforeEach {
        engine = GameEngine()
        val players = MegaPlayers(2)
        services = testServices(
            engine = engine,
            players = players,
            rules = GameMode.COOP.rules
        )
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        owner = TestHealthPlayer(services)
        players.register(PlayerSlot(0), owner)
        players.register(PlayerSlot(1), TestHealthPlayer(services))
    }

    afterEach { engine.reset() }

    fun deathOf(slot: Int) = Event(EventType.PLAYER_JUST_DIED, props(PlayerEventKeys.SLOT pairTo PlayerSlot(slot)))

    fun spawnGem(): PreciousGem {
        val gem = PreciousGem(services)
        gem.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.COLOR pairTo PreciousGem.PreciousGemColor.PURPLE
            )
        ) shouldBe true
        engine.update(0f)
        return gem
    }

    fun spawnCluster(gem: PreciousGem): PreciousGemCluster {
        val gems = OrderedMap<PreciousGem, ShieldGemDef>()
        gems.put(
            gem,
            ShieldGemDef(
                angle = 0f,
                distance = 0f,
                released = false
            )
        )
        val cluster = PreciousGemCluster(services)
        cluster.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.ORIGIN pairTo Vector2(),
                PreciousGem.TAG pairTo gems
            )
        ) shouldBe true
        engine.update(0f)
        return cluster
    }

    describe("a PreciousGem of slot 0") {
        it("stays at the death of slot 1, and goes at the death of slot 0") {
            val gem = spawnGem()

            gem.onEvent(deathOf(1))
            engine.update(0f)
            gem.existenceState shouldBe EntityExistenceState.LIVE

            gem.onEvent(deathOf(0))
            engine.update(0f)
            gem.existenceState shouldBe EntityExistenceState.UNSPAWNED
        }
    }

    describe("a PreciousGemCluster of slot 0") {
        it("stays at the death of slot 1, and goes at the death of slot 0") {
            val cluster = spawnCluster(spawnGem())

            cluster.onEvent(deathOf(1))
            engine.update(0f)
            cluster.existenceState shouldBe EntityExistenceState.LIVE

            cluster.onEvent(deathOf(0))
            engine.update(0f)
            cluster.existenceState shouldBe EntityExistenceState.UNSPAWNED
        }
    }
})
