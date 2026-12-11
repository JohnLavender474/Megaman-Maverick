package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class KoopaGravityTest : DescribeSpec({

    lateinit var engine: GameEngine

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun spawn(make: (MegaServices) -> AbstractEnemy): AbstractEnemy {
        val players = MegaPlayers()
        engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
        val services = testServices(
            engine = engine,
            players = players
        )
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        val player = TestBodyPlayer(services)
        players.register(
            slot = PlayerSlot(0),
            entity = player
        )
        engine.spawn(
            entity = player,
            spawnProps = props()
        ) shouldBe true
        val koopa = make(services)
        engine.spawn(
            entity = koopa,
            spawnProps = props(
                ConstKeys.ID pairTo 1,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = 64f,
                    y = 0f,
                    width = 32f,
                    height = 32f
                )
            )
        ) shouldBe true
        return koopa
    }

    for ((name, make) in listOf<Pair<String, (MegaServices) -> AbstractEnemy>>(
        "GreenKoopa" to { s -> GreenKoopa(s) },
        "RedKoopa" to { s -> RedKoopa(s) }
    )) {
        describe("a $name in the air") {
            it("gets its air gravity on its first preProcess") {
                val koopa = spawn(make)
                koopa.body.physics.gravity.y shouldBe 0f

                koopa.body.preProcess()

                koopa.body.physics.gravity.y shouldBe -22.5f * ConstVals.PPM
            }
        }
    }
})
