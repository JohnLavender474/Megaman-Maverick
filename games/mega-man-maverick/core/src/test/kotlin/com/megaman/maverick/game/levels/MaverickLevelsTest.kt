package com.megaman.maverick.game.levels

import com.megaman.maverick.game.levels.MaverickLevelRegistry
import com.megaman.maverick.game.state.GameState
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class MaverickLevelsTest : DescribeSpec({

    describe("MaverickLevels") {
        it("lists the levels in the order of the old level enum") {
            MaverickLevels.all.keys().toList() shouldBe listOf(
                "INTRO_STAGE", "TIMBER_WOMAN", "MOON_MAN", "RODENT_MAN", "DESERT_MAN", "INFERNO_MAN", "REACTOR_MAN",
                "GLACIER_MAN", "PRECIOUS_WOMAN", "WILY_STAGE_1", "WILY_STAGE_2", "WILY_STAGE_3", "TEST_1", "TEST_2",
                "REFACTOR_TEST_029", "REFACTOR_TEST_031", "REFACTOR_TEST_084", "REFACTOR_TEST_016",
                "REFACTOR_TEST_051", "REFACTOR_TEST_038", "REFACTOR_TEST_047", "REFACTOR_TEST_127",
                "REFACTOR_TEST_068", "REFACTOR_TEST_081", "REFACTOR_TEST_060", "REFACTOR_TEST_134",
                "REFACTOR_TEST_137", "REFACTOR_TEST_079", "REFACTOR_TEST_045", "REFACTOR_TEST_077",
                "REFACTOR_TEST_078", "REFACTOR_TEST_109", "REFACTOR_TEST_178", "REFACTOR_TEST_182",
                "REFACTOR_TEST_183", "REFACTOR_TEST_191", "FIX_TEST_SPAWNER_REARM",
                "FIX_TEST_LAVA_DROP_CULL", "SMB3_1", "GAUNTLET_1", "X6_INTRO"
            )
        }

        it("keys each level by its name") {
            MaverickLevels.all.forEach { entry -> entry.value.name shouldBe entry.key }
        }

        it("gives the levels of a type in the list order") {
            MaverickLevels.ofType(MaverickLevelTypes.WILY_LEVEL).toList() shouldBe listOf(
                MaverickLevels.WILY_STAGE_1, MaverickLevels.WILY_STAGE_2, MaverickLevels.WILY_STAGE_3
            )
        }

        it("rejects a type with no levels") {
            shouldThrow<IllegalArgumentException> { MaverickLevels.ofType("NO_SUCH_TYPE") }
        }

        it("gives low gravity and no air only to the Moon Man level") {
            MaverickLevels.all.values().filter { it.hasLowGravity }.map { it.name } shouldBe listOf("MOON_MAN")
            MaverickLevels.all.values().filter { it.isAirless }.map { it.name } shouldBe listOf("MOON_MAN")
        }

        it("makes heart tanks give light only in the Desert Man level") {
            MaverickLevels.all.values().filter { it.heartTanksGiveLight }.map { it.name } shouldBe listOf("DESERT_MAN")
        }
    }

    describe("levelsByName") {
        it("rejects two levels with the same name") {
            shouldThrow<IllegalArgumentException> { levelsByName(MaverickLevels.TEST_1, MaverickLevels.TEST_1) }
        }
    }

    describe("the next Wily stage") {
        it("is none until every robot master level is completed") {
            val state = GameState(MaverickLevelRegistry)
            state.getNextWilyStage() shouldBe null
        }

        it("is the first Wily stage that is not completed") {
            val state = GameState(MaverickLevelRegistry)
            MaverickLevels.ofType(MaverickLevelTypes.ROBOT_MASTER_LEVEL).forEach { state.addLevelCompleted(it) }
            state.allRobotMasterLevelsCompleted() shouldBe true
            state.getNextWilyStage() shouldBe MaverickLevels.WILY_STAGE_1
            state.addLevelCompleted(MaverickLevels.WILY_STAGE_1)
            state.getNextWilyStage() shouldBe MaverickLevels.WILY_STAGE_2
        }
    }

    describe("the Maverick title") {
        it("reads the level types of its levels") {
            MaverickLevelRegistry.isExtraLevel(MaverickLevels.GAUNTLET_1) shouldBe true
            MaverickLevelRegistry.isExtraLevel(MaverickLevels.X6_INTRO) shouldBe true
            MaverickLevelRegistry.isExtraLevel(MaverickLevels.MOON_MAN) shouldBe false
            MaverickLevelRegistry.isTestLevel(MaverickLevels.TEST_1) shouldBe true
            MaverickLevelRegistry.usesMarioRules(MaverickLevels.SMB3_1) shouldBe true
            MaverickLevelRegistry.usesMarioRules(MaverickLevels.DESERT_MAN) shouldBe false
        }
    }
})
