package com.megaman.maverick.game.screens.levels.events

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.MegamanMaverickGameParams
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.SecondPlayerEntity
import com.megaman.maverick.game.screens.levels.PlayerBeamValues
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.titles.TestGameTitle
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class EndLevelEventHandlerTest : DescribeSpec({

    describe("init()") {
        it("loads the no-weapons beam atlas for a title whose characters have no loadout weapons") {
            val texture = mockk<Texture>(relaxed = true)
            every { texture.width } returns 1024
            every { texture.height } returns 1024
            val atlas = mockk<TextureAtlas>()
            every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 7 * 32, 32)
            val assets = mockk<AssetManager>(relaxed = true)
            every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas

            val players = MegaPlayers(capacity = 2)
            val services = testServices(engine = mockk<GameEngine>(relaxed = true), players = players)
            SecondPlayerEntity(services).also {
                it.addComponent(LocksComponent(MegaLockGroup.entries.size))
                it.existenceState = EntityExistenceState.LIVE
                players.register(PlayerSlot(0), it)
            }

            val params = MegamanMaverickGameParams().also { it.title = TestGameTitle }
            val game = mockk<MegamanMaverickGame>(relaxed = true)
            every { game.params } returns params
            every { game.assets } returns assets
            every { game.players } returns players

            EndLevelEventHandler(game).init()

            verify { assets.get(PlayerBeamValues.NO_WEAPONS_BEAM_ATLAS.source, TextureAtlas::class.java) }
        }
    }
})
