package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class BlackHoleOutletsTest : DescribeSpec({

    fun checkpoint(name: String) = RectangleMapObject().also { it.name = name }

    fun outlet(checkpoint: RectangleMapObject, x: Float) = BlackHoleOutlet(
        checkpoint = checkpoint,
        bounds = GameRectangle(
            x = x,
            y = 0f,
            width = 96f,
            height = 64f
        )
    )

    describe("closest") {
        it("gives the outlet whose center is closest to the point") {
            val checkpoint = checkpoint("1")
            val near = outlet(
                checkpoint = checkpoint,
                x = 0f
            )
            val far = outlet(
                checkpoint = checkpoint,
                x = 1000f
            )
            val outlets = BlackHoleOutlets(gdxArrayOf(near, far))

            outlets.closest(
                checkpoint = checkpoint,
                point = Vector2(100f, 500f)
            ) shouldBe near
            outlets.closest(
                checkpoint = checkpoint,
                point = Vector2(900f, 500f)
            ) shouldBe far
        }

        it("ignores a closer outlet of another checkpoint, also when both checkpoints have one name") {
            val current = checkpoint("9b")
            val own = outlet(
                checkpoint = current,
                x = 1000f
            )
            val outlets = BlackHoleOutlets(
                gdxArrayOf(
                    outlet(
                        checkpoint = checkpoint("2"),
                        x = 0f
                    ),
                    outlet(
                        checkpoint = checkpoint("9b"),
                        x = 100f
                    ),
                    own
                )
            )

            outlets.closest(
                checkpoint = current,
                point = Vector2()
            ) shouldBe own
        }

        it("gives none for a checkpoint with no outlet, and for a map with none") {
            val outlets = BlackHoleOutlets(
                gdxArrayOf(
                    outlet(
                        checkpoint = checkpoint("1"),
                        x = 0f
                    )
                )
            )

            outlets.closest(
                checkpoint = checkpoint("2"),
                point = Vector2()
            ) shouldBe null
            BlackHoleOutlets().closest(
                checkpoint = checkpoint("2"),
                point = Vector2()
            ) shouldBe null
        }
    }
})
