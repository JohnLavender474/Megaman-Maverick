package com.maverick.game.engine.screens.levels.camera

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.MegamanMaverickGameParams
import com.maverick.game.engine.titles.TestGameTitle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class GameCameraFieldTest : DescribeSpec({

    describe("the game camera field") {
        it("exists when the game is made and is the same instance on each read") {
            val game = MegamanMaverickGame(MegamanMaverickGameParams().apply { title = TestGameTitle })
            game.gameCamera shouldBeSameInstanceAs game.gameCamera
        }

        it("starts with direction UP") {
            MegamanMaverickGame(MegamanMaverickGameParams().apply { title = TestGameTitle }).cameraView.direction shouldBe Direction.UP
        }
    }
})
