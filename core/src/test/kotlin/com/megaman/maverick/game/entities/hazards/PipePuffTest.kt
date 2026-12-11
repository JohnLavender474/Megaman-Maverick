package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val PPM = ConstVals.PPM.toFloat()

class PipePuffTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine()
        services = testServices(engine = engine)
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 96, 96)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    afterEach {
        engine.reset()
        unmockkAll()
    }

    fun spawnPuff(xTiles: Float): PipePuff {
        val puff = PipePuff(services)
        puff.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(xTiles * PPM, 0f, PPM / 2f, PPM / 2f),
                ConstKeys.DIRECTION pairTo "up",
                SpawnType.SPAWN_ROOM pairTo "puff_room"
            )
        ) shouldBe true
        engine.update(0f)
        return puff
    }

    describe("a PipePuff") {
        it("shares one steam clock with the other puffs and leaves it when it is destroyed") {
            val first = spawnPuff(xTiles = 1f)
            val clock = services.updatables.get(SteamClock.KEY)
            spawnPuff(xTiles = 4f)
            services.updatables.get(SteamClock.KEY) shouldBeSameInstanceAs clock

            first.destroy()
            engine.update(0f)
            services.updatables.containsKey(SteamClock.KEY) shouldBe true
        }

        it("removes the steam clock when the last puff is destroyed") {
            val puff = spawnPuff(xTiles = 1f)
            puff.destroy()
            engine.update(0f)
            services.updatables.containsKey(SteamClock.KEY) shouldBe false
        }
    }
})
