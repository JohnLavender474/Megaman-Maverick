package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.CLOSE_TIME
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.FLICKER_TIME
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.FRAMES
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.HOLD_TIME
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.OPEN_FRAMES
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.OPEN_TIME
import com.megaman.maverick.game.entities.decorations.BlackHoleTear.Companion.frameAt
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

class BlackHoleTearTest : DescribeSpec({

    describe("the frames of the tear") {
        it("open one by one, flicker while it is open, and close in the reverse order") {
            val openStep = OPEN_TIME / OPEN_FRAMES
            (0 until OPEN_FRAMES).map { frameAt((it + 0.5f) * openStep) } shouldBe listOf(0, 1, 2, 3, 4)
            (0..3).map { frameAt(OPEN_TIME + (it + 0.5f) * FLICKER_TIME) } shouldBe listOf(5, 6, 7, 5)
            val closeStep = CLOSE_TIME / OPEN_FRAMES
            (0 until OPEN_FRAMES).map { frameAt(OPEN_TIME + HOLD_TIME + (it + 0.5f) * closeStep) } shouldBe
                listOf(4, 3, 2, 1, 0)
        }

        it("stay in the sheet at every time, also at the end") {
            var time = 0f
            while (time <= OPEN_TIME + HOLD_TIME + CLOSE_TIME) {
                (frameAt(time) in 0 until FRAMES) shouldBe true
                time += 0.005f
            }
            frameAt(OPEN_TIME + HOLD_TIME + CLOSE_TIME) shouldBe 0
        }
    }

    describe("the tear") {
        it("is gone after it closed") {
            val engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
            val services = testServices(engine = engine)
            val atlas = oneRegionAtlas()
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
            val tear = BlackHoleTear(services)
            tear.spawn(props(ConstKeys.POSITION pairTo Vector2(100f, 100f)))
            engine.update(0f)

            engine.update(OPEN_TIME + HOLD_TIME + CLOSE_TIME - 0.05f)
            tear.existenceState shouldBe EntityExistenceState.LIVE

            engine.update(0.1f)
            engine.update(0f)
            tear.existenceState shouldBe EntityExistenceState.UNSPAWNED
            engine.reset()
        }
    }
})
