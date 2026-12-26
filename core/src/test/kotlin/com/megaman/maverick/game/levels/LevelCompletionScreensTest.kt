package com.megaman.maverick.game.levels

import com.badlogic.gdx.utils.OrderedSet
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.weapons.WeaponDef
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private fun completionScreen(level: LevelDefinition, levelState: LevelState) =
    level.screenOnCompletion.invoke(levelState)

class LevelCompletionScreensTest : DescribeSpec({

    val robotMasterLevels = setOf(
        MaverickLevels.INTRO_STAGE,
        MaverickLevels.TIMBER_WOMAN,
        MaverickLevels.MOON_MAN,
        MaverickLevels.RODENT_MAN,
        MaverickLevels.DESERT_MAN,
        MaverickLevels.INFERNO_MAN,
        MaverickLevels.REACTOR_MAN,
        MaverickLevels.GLACIER_MAN,
        MaverickLevels.PRECIOUS_WOMAN
    )

    val constantScreens = mapOf(
        MaverickLevels.WILY_STAGE_1 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.WILY_STAGE_2 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.WILY_STAGE_3 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.TEST_1 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.TEST_2 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_029 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_031 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_084 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_016 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_051 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_038 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_047 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_127 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_068 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_081 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_060 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_134 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_137 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_079 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_045 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_077 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_078 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_109 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_178 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_182 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_183 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_191 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_204 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_017 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_078J to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.REFACTOR_TEST_205 to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.FIX_TEST_SPAWNER_REARM to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.FIX_TEST_LAVA_DROP_CULL to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.FIX_TEST_GRAVITY_OFFSETS to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.FIX_TEST_GRAVITY_TURN to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.FIX_TEST_BLOCK_SEAMS to ScreenEnum.SAVE_GAME_SCREEN.name,
        MaverickLevels.SMB3_1 to ScreenEnum.LEVEL_SCREEN.name,
        MaverickLevels.GAUNTLET_1 to ScreenEnum.EXTRAS_SCREEN.name,
        MaverickLevels.X6_INTRO to ScreenEnum.EXTRAS_SCREEN.name,
        MaverickLevels.CHRISTMAS_STAGE to ScreenEnum.EXTRAS_SCREEN.name
    )

    fun noWeapons() = LevelState()

    fun withWeapons() = LevelState().apply {
        weaponsAttained = OrderedSet<WeaponDef<*>>().apply { add(MegamanWeapons.NEEDLE_SPIN) }
    }

    describe("screenOnCompletion") {
        it("has an expected screen for every level") {
            (robotMasterLevels + constantScreens.keys) shouldBe MaverickLevels.all.values().toSet()
            robotMasterLevels.intersect(constantScreens.keys) shouldBe emptySet()
        }

        it("gives the save screen with no weapons attained and the get-weapons screen with weapons attained for a robot master level") {
            robotMasterLevels.forEach { level ->
                completionScreen(level, noWeapons()) shouldBe ScreenEnum.SAVE_GAME_SCREEN.name
                completionScreen(level, withWeapons()) shouldBe ScreenEnum.GET_WEAPONS_SCREEN.name
            }
        }

        it("gives the same screen with and without weapons attained for every other level") {
            constantScreens.forEach { (level, screen) ->
                completionScreen(level, noWeapons()) shouldBe screen
                completionScreen(level, withWeapons()) shouldBe screen
            }
        }
    }
})
