package com.maverick.game.engine.state

import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.MegamanMaverickGameParams
import com.maverick.game.engine.titles.TestGameTitle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class GameClockTest : DescribeSpec({

    describe("GameClock") {
        it("starts not paused") {
            GameClock().paused shouldBe false
        }
    }

    describe("the pause and resume actions of the game") {
        it("set and clear the pause flag of the game clock") {
            val game = MegamanMaverickGame(MegamanMaverickGameParams().apply { title = TestGameTitle })
            game.clock.paused shouldBe false

            game.pause()
            game.clock.paused shouldBe true

            game.pause()
            game.clock.paused shouldBe true

            game.resume()
            game.clock.paused shouldBe false

            game.resume()
            game.clock.paused shouldBe false
        }
    }
})
