package com.maverick.game.engine.drawables.sprites

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val X = 0
private const val Y = 1
private const val C = 2
private const val U = 3
private const val V = 4
private const val STRIDE = 5

private fun FloatArray.minOf(field: Int) = (0 until 4).minOf { this[it * STRIDE + field] }

private fun FloatArray.maxOf(field: Int) = (0 until 4).maxOf { this[it * STRIDE + field] }

class SpriteSliceOffsetsTest : DescribeSpec({

    lateinit var draws: ArrayList<FloatArray>
    lateinit var batch: Batch
    lateinit var sprite: GameSprite
    lateinit var slices: SpriteSliceOffsets

    beforeEach {
        draws = ArrayList()
        batch = mockk {
            every { draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
                draws.add(secondArg<FloatArray>().copyOf(4 * STRIDE))
            }
        }
        val texture = mockk<Texture> {
            every { width } returns 4
            every { height } returns 4
        }
        sprite = GameSprite()
        slices = SpriteSliceOffsets()
        sprite.sliceOffsets = slices
        sprite.setRegion(TextureRegion(texture, 0, 0, 4, 4))
        sprite.setBounds(10f, 20f, 8f, 8f)
        sprite.setOriginCenter()
        slices.sliceSize = 2f
    }

    it("draws one quad with no offsets, and with no slice object") {
        sprite.sliceOffsets = null
        sprite.draw(batch)
        draws.size shouldBe 1
        sprite.sliceOffsets = slices
        draws.clear()
        sprite.draw(batch)
        draws.size shouldBe 1
        draws[0].minOf(X) shouldBe 10f
        draws[0].maxOf(Y) shouldBe 28f
    }

    it("draws rows from the bottom up, each moved along x by its offset, and the rest unmoved") {
        slices.offsets.addAll(0f, 2f, -4f)
        sprite.draw(batch)
        draws.size shouldBe 4
        val shifts = floatArrayOf(0f, 2f, -4f, 0f)
        for (i in 0 until 4) {
            draws[i].minOf(Y) shouldBe 20f + i * 2f
            draws[i].maxOf(Y) shouldBe 22f + i * 2f
            draws[i].minOf(X) shouldBe 10f + shifts[i]
            draws[i].maxOf(X) shouldBe 18f + shifts[i]
            draws[i].minOf(U) shouldBe 0f
            draws[i].maxOf(U) shouldBe 1f
            draws[i].maxOf(V) shouldBe (1f - i * 0.25f plusOrMinus 0.0001f)
            draws[i].minOf(V) shouldBe (0.75f - i * 0.25f plusOrMinus 0.0001f)
            draws[i][C] shouldBe sprite.vertices[C]
        }
    }

    it("draws columns from the left, each moved along y") {
        slices.axis = SliceAxis.COLUMNS
        slices.offsets.addAll(6f, 0f, 0f, -2f)
        sprite.draw(batch)
        draws.size shouldBe 4
        draws[0].minOf(X) shouldBe 10f
        draws[0].minOf(Y) shouldBe 26f
        draws[0].maxOf(U) shouldBe (0.25f plusOrMinus 0.0001f)
        draws[3].maxOf(X) shouldBe 18f
        draws[3].minOf(Y) shouldBe 18f
        draws[3].minOf(U) shouldBe (0.75f plusOrMinus 0.0001f)
    }

    it("moves each slice across itself by its across offset, rows along y and columns along x") {
        slices.offsets.addAll(2f, 0f, 0f, 0f)
        slices.acrossOffsets.addAll(4f, 0f, -6f)
        val shifts = floatArrayOf(4f, 0f, -6f, 0f)
        sprite.draw(batch)
        draws.size shouldBe 4
        for (i in 0 until 4) {
            draws[i].minOf(Y) shouldBe 20f + i * 2f + shifts[i]
            draws[i].maxOf(Y) shouldBe 22f + i * 2f + shifts[i]
            draws[i].minOf(X) shouldBe if (i == 0) 12f else 10f
        }

        draws.clear()
        slices.axis = SliceAxis.COLUMNS
        sprite.draw(batch)
        draws.size shouldBe 4
        for (i in 0 until 4) {
            draws[i].minOf(X) shouldBe 10f + i * 2f + shifts[i]
            draws[i].maxOf(X) shouldBe 12f + i * 2f + shifts[i]
            draws[i].minOf(Y) shouldBe if (i == 0) 22f else 20f
        }
    }

    it("maps the texture through a flip") {
        sprite.setFlip(true, false)
        slices.axis = SliceAxis.COLUMNS
        slices.offsets.add(0f)
        sprite.draw(batch)
        draws[0].minOf(U) shouldBe (0.75f plusOrMinus 0.0001f)
        draws[0].maxOf(U) shouldBe (1f plusOrMinus 0.0001f)
    }

    it("maps the texture through a 90-degree turn") {
        sprite.rotation = 90f
        slices.offsets.add(0f)
        sprite.draw(batch)
        draws.size shouldBe 4
        draws[0].minOf(U) shouldBe (0f plusOrMinus 0.0001f)
        draws[0].maxOf(U) shouldBe (0.25f plusOrMinus 0.0001f)
        draws[0].minOf(V) shouldBe (0f plusOrMinus 0.0001f)
        draws[0].maxOf(V) shouldBe (1f plusOrMinus 0.0001f)
    }

    it("keeps the draw offset and draws the far half a second time") {
        slices.offsets.add(2f)
        sprite.drawOffsetX = 1f
        sprite.drawOffsetY = -2f
        sprite.wrapOffsetX = 100f
        sprite.draw(batch)
        draws.size shouldBe 8
        draws[0].minOf(X) shouldBe 13f
        draws[0].minOf(Y) shouldBe 18f
        draws[4].minOf(X) shouldBe 113f
        draws[5].minOf(X) shouldBe 111f
    }

    it("draws nothing when hidden") {
        slices.offsets.add(2f)
        sprite.hidden = true
        sprite.draw(batch)
        draws.size shouldBe 0
    }

    it("lets two sprites share one object") {
        val other = GameSprite()
        other.set(sprite)
        other.sliceOffsets = slices
        slices.offsets.add(2f)
        sprite.draw(batch)
        other.draw(batch)
        draws.size shouldBe 8
        draws[4].minOf(X) shouldBe draws[0].minOf(X)
    }

    it("throws off a 90-degree step") {
        sprite.rotation = 45f
        slices.offsets.add(2f)
        shouldThrow<SpriteSliceRotationException> { sprite.draw(batch) }
    }
})
