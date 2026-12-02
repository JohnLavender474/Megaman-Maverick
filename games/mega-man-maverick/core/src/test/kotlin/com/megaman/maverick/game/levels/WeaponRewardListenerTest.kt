package com.megaman.maverick.game.levels

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.MegaServices
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.megaman.maverick.game.levels.MaverickLevelRegistry
import com.maverick.game.engine.players.IPlayerCharacter
import com.megaman.maverick.game.players.MaverickCharacter
import com.maverick.game.engine.players.MegaPlayers
import com.maverick.game.engine.players.TestMegaPlayer
import com.maverick.game.engine.state.GameState
import com.maverick.game.engine.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.unmockkAll
import io.mockk.verify
import com.maverick.game.engine.levels.LevelState
import com.maverick.game.engine.levels.WeaponRewardListener

private class RewardTestPlayer(services: MegaServices, override val character: IPlayerCharacter) :
    TestMegaPlayer(services)

class WeaponRewardListenerTest : DescribeSpec({

    lateinit var state: GameState
    lateinit var levelState: LevelState
    lateinit var players: MegaPlayers

    fun register(slot: Int, character: IPlayerCharacter) {
        val services = testServices(engine = mockk<GameEngine>(relaxed = true))
        players.register(PlayerSlot(slot), RewardTestPlayer(services, character))
    }

    beforeEach {
        state = GameState(MaverickLevelRegistry)
        levelState = spyk(LevelState(MaverickLevelRegistry))
        players = MegaPlayers(capacity = 2)
        state.addListener(WeaponRewardListener(levelState, players))
    }

    afterEach { unmockkAll() }

    describe("a newly completed level") {
        it("sets exactly the rewards of the slot-0 character") {
            register(0, MaverickCharacter.MEGAMAN)

            state.addLevelCompleted(MaverickLevels.MOON_MAN)

            levelState.weaponsAttained!!.toList() shouldBe listOf(MegamanWeapons.MOON_SCYTHES, MegamanWeapons.RUSH_JET)
        }

        it("sets the rewards once, with the same value, when 2 Megamans play") {
            register(0, MaverickCharacter.MEGAMAN)
            register(1, MaverickCharacter.MEGAMAN)

            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            verify(exactly = 1) { levelState.weaponsAttained = any() }
            levelState.weaponsAttained!!.toList() shouldBe listOf(MegamanWeapons.NEEDLE_SPIN)
        }

        it("sets no reward when the slot-0 character's loadout has none for the level") {
            register(0, MegamanXCharacter)

            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            levelState.weaponsAttained shouldBe null
        }

        it("does not set them again for a level that is already completed") {
            register(0, MaverickCharacter.MEGAMAN)
            state.addLevelCompleted(MaverickLevels.DESERT_MAN)
            levelState.weaponsAttained = null

            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            levelState.weaponsAttained shouldBe null
        }
    }
})
