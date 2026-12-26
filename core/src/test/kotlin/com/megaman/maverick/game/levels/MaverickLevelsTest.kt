package com.megaman.maverick.game.levels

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
                "REFACTOR_TEST_183", "REFACTOR_TEST_191", "REFACTOR_TEST_204", "REFACTOR_TEST_017",
                "REFACTOR_TEST_078J", "REFACTOR_TEST_205", "FIX_TEST_SPAWNER_REARM", "FIX_TEST_LAVA_DROP_CULL",
                "FIX_TEST_GRAVITY_OFFSETS", "FIX_TEST_GRAVITY_TURN", "FIX_TEST_BLOCK_SEAMS", "SMB3_1", "GAUNTLET_1",
                "X6_INTRO", "CHRISTMAS_STAGE"
            )
        }

        it("keys each level by its name") {
            MaverickLevels.all.forEach { entry -> entry.value.name shouldBe entry.key }
        }

        it("gives the levels of a type in the list order") {
            MaverickLevels.ofType(LevelType.WILY_LEVEL).toList() shouldBe listOf(
                MaverickLevels.WILY_STAGE_1, MaverickLevels.WILY_STAGE_2, MaverickLevels.WILY_STAGE_3
            )
        }
    }

    describe("levelsByName") {
        it("rejects two levels with the same name") {
            shouldThrow<IllegalArgumentException> { levelsByName(MaverickLevels.TEST_1, MaverickLevels.TEST_1) }
        }
    }

    describe("the next Wily stage") {
        it("is none until every robot master level is completed") {
            val state = GameState()
            state.getNextWilyStage() shouldBe null
        }

        it("is the first Wily stage that is not completed") {
            val state = GameState()
            MaverickLevels.ofType(LevelType.ROBOT_MASTER_LEVEL).forEach { state.addLevelCompleted(it) }
            state.allRobotMasterLevelsCompleted() shouldBe true
            state.getNextWilyStage() shouldBe MaverickLevels.WILY_STAGE_1
            state.addLevelCompleted(MaverickLevels.WILY_STAGE_1)
            state.getNextWilyStage() shouldBe MaverickLevels.WILY_STAGE_2
        }
    }

    describe("the level types") {
        it("mark the extra, test and Mario levels") {
            MaverickLevels.GAUNTLET_1.type shouldBe LevelType.EXTRA_LEVEL
            MaverickLevels.X6_INTRO.type shouldBe LevelType.EXTRA_LEVEL
            MaverickLevels.CHRISTMAS_STAGE.type shouldBe LevelType.EXTRA_LEVEL
            MaverickLevels.MOON_MAN.type shouldBe LevelType.ROBOT_MASTER_LEVEL
            MaverickLevels.TEST_1.type shouldBe LevelType.TEST_LEVEL
            MaverickLevels.SMB3_1.type shouldBe LevelType.MARIO_LEVEL
        }
    }
})
