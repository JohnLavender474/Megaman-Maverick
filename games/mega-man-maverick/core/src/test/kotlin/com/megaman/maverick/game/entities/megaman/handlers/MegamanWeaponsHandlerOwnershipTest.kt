package com.megaman.maverick.game.entities.megaman.handlers

import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.levels.MaverickLevelRegistry
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.players.PlayerCharacter
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

class MegamanWeaponsHandlerOwnershipTest : DescribeSpec({

    lateinit var state: GameState
    lateinit var handler: MegamanWeaponsHandler

    beforeEach {
        state = GameState(MaverickLevelRegistry)
        val services = testServices(gameState = state)
        val megaman = mockk<Megaman>(relaxed = true)
        every { megaman.services } returns services
        every { megaman.character } returns PlayerCharacter.MEGAMAN
        handler = MegamanWeaponsHandler(megaman)
    }

    afterEach { unmockkAll() }

    describe("hasWeapon") {
        it("reads the owned weapons in the game state") {
            handler.hasWeapon(MegamanWeapons.MEGA_BUSTER) shouldBe true
            handler.hasWeapon(MegamanWeapons.FRIGID_SHOT) shouldBe false

            state.addLevelCompleted(MaverickLevels.GLACIER_MAN)
            handler.hasWeapon(MegamanWeapons.FRIGID_SHOT) shouldBe true

            state.removeLevelCompleted(MaverickLevels.GLACIER_MAN)
            handler.hasWeapon(MegamanWeapons.FRIGID_SHOT) shouldBe false
        }

        it("gives a gained weapon full ammo") {
            state.addWeapon(PlayerCharacter.MEGAMAN, MegamanWeapons.AXE_SWINGER)
            handler.getAmmo(MegamanWeapons.AXE_SWINGER) shouldBe MegamanValues.MAX_WEAPON_AMMO
        }

        it("gives no ammo for a weapon that is not owned") {
            handler.getAmmo(MegamanWeapons.AXE_SWINGER) shouldBe 0
        }
    }
})
