package com.megaman.maverick.game.state

import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.megaman.maverick.game.levels.MaverickLevelRegistry
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.players.MaverickCharacter
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import com.maverick.game.engine.state.GameState

class GameStateWeaponsTest : DescribeSpec({

    lateinit var state: GameState

    fun owned() = MEGAMAN_LOADOUT.weapons.filter { state.ownsWeapon(MaverickCharacter.MEGAMAN, it) }.toSet()

    beforeEach { state = GameState(MaverickLevelRegistry) }

    describe("owned weapons") {
        it("are only the buster in a new state") {
            owned() shouldBe setOf(MegamanWeapons.MEGA_BUSTER)
        }

        it("get the reward weapons when a level is completed, and lose them when it is removed") {
            state.addLevelCompleted(MaverickLevels.MOON_MAN)
            owned() shouldBe setOf(MegamanWeapons.MEGA_BUSTER, MegamanWeapons.MOON_SCYTHES, MegamanWeapons.RUSH_JET)

            state.removeLevelCompleted(MaverickLevels.MOON_MAN)
            owned() shouldBe setOf(MegamanWeapons.MEGA_BUSTER)
        }

        it("give each robot master level its reward") {
            val rewards = MaverickLevels.all.values().associateWith { MEGAMAN_LOADOUT.rewardsFor(it).toList() }
                .filterValues { it.isNotEmpty() }
            rewards shouldBe mapOf(
                MaverickLevels.MOON_MAN to listOf(MegamanWeapons.MOON_SCYTHES, MegamanWeapons.RUSH_JET),
                MaverickLevels.PRECIOUS_WOMAN to listOf(MegamanWeapons.PRECIOUS_GUARD),
                MaverickLevels.INFERNO_MAN to listOf(MegamanWeapons.INFERNAL_BARRAGE),
                MaverickLevels.GLACIER_MAN to listOf(MegamanWeapons.FRIGID_SHOT),
                MaverickLevels.TIMBER_WOMAN to listOf(MegamanWeapons.AXE_SWINGER),
                MaverickLevels.DESERT_MAN to listOf(MegamanWeapons.NEEDLE_SPIN),
                MaverickLevels.RODENT_MAN to listOf(MegamanWeapons.RODENT_CLAWS),
                MaverickLevels.REACTOR_MAN to listOf(MegamanWeapons.REACTOR_SHOT)
            )
        }

        it("keep the weapons that a level override added when reset removes the levels") {
            state.addWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.FRIGID_SHOT)
            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            state.reset()

            owned() shouldBe setOf(MegamanWeapons.MEGA_BUSTER, MegamanWeapons.FRIGID_SHOT)
        }

        it("keep only the buster and the level rewards after clearWeapons") {
            state.addWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.FRIGID_SHOT)
            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            state.clearWeapons()

            owned() shouldBe setOf(MegamanWeapons.MEGA_BUSTER, MegamanWeapons.NEEDLE_SPIN)
            state.ownsWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.MEGA_BUSTER) shouldBe true
        }

        it("give a completed level's reward only to the character whose loadout has it") {
            state.addLevelCompleted(MaverickLevels.DESERT_MAN)

            state.ownsWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.NEEDLE_SPIN) shouldBe true
            state.ownsWeapon(MegamanXCharacter, MegamanWeapons.NEEDLE_SPIN) shouldBe false
            state.ownsWeapon(MaverickCharacter.PROTOMAN, MegamanWeapons.NEEDLE_SPIN) shouldBe false
        }

        it("count alwaysOwned only in the loadout that lists the weapon") {
            state.ownsWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.MEGA_BUSTER) shouldBe true
            state.ownsWeapon(MegamanXCharacter, MegamanWeapons.MEGA_BUSTER) shouldBe false
            state.ownsWeapon(MaverickCharacter.PROTOMAN, MegamanWeapons.MEGA_BUSTER) shouldBe false
        }

        it("reject a given weapon that is not in the character's loadout") {
            shouldThrow<IllegalArgumentException> { state.addWeapon(MegamanXCharacter, MegamanWeapons.AXE_SWINGER) }
        }

        it("give a weapon to each character whose loadout lists it, and to no other") {
            state.addWeaponToEachLoadout(MaverickTitle.playerCharacters, MegamanWeapons.AXE_SWINGER)

            state.ownsWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.AXE_SWINGER) shouldBe true
            state.ownsWeapon(MegamanXCharacter, MegamanWeapons.AXE_SWINGER) shouldBe false
            state.ownsWeapon(MaverickCharacter.PROTOMAN, MegamanWeapons.AXE_SWINGER) shouldBe false
        }

        it("come back from the save string through the levels completed, and are not in it") {
            state.addLevelCompleted(MaverickLevels.GLACIER_MAN)
            state.addWeapon(MaverickCharacter.MEGAMAN, MegamanWeapons.AXE_SWINGER)
            val saved = state.toString()
            saved shouldBe "GLACIER_MAN;;;;0;NORMAL"

            val loaded = GameState(MaverickLevelRegistry)
            loaded.fromString(saved)

            MEGAMAN_LOADOUT.weapons.filter { loaded.ownsWeapon(MaverickCharacter.MEGAMAN, it) }.toSet() shouldBe
                setOf(MegamanWeapons.MEGA_BUSTER, MegamanWeapons.FRIGID_SHOT)
        }
    }
})
