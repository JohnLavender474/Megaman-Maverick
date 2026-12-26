package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.TEST_TEXTURE_SIZE
import com.megaman.maverick.game.testTexture
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class WilyPlayerSilhouetteTest : DescribeSpec({
    fun sprite(priority: Int): GameSprite {
        return GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = priority
        )).apply {
            setRegion(TextureRegion(testTexture(), 0, 0, 2, 2))
            setBounds(0f, 0f, 2f, 2f)
        }
    }

    // The mask must have the size of the hull's texture page. Only the 2 x 2 pixels of the sprite's region are set.
    val mask = ByteArray(TEST_TEXTURE_SIZE * TEST_TEXTURE_SIZE).let {
        it[0] = 255.toByte()
        it[TEST_TEXTURE_SIZE + 1] = 128.toByte()
        WilyHullAlpha(
            width = TEST_TEXTURE_SIZE,
            height = TEST_TEXTURE_SIZE,
            opaqueBits = ByteArray(0),
            partialPixels = it
        )
    }

    fun draw(hull: GameSprite, player: GameSprite): List<FloatArray> {
        val quads = ArrayList<FloatArray>()
        val batch = mockk<Batch>(relaxed = true)
        every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
            quads.add(secondArg<FloatArray>().copyOf())
        }
        WilyPlayerSilhouette { mask }.draw(
            batch = batch,
            hull = hull,
            player = player
        )
        return quads
    }

    fun minX(quad: FloatArray) = minOf(quad[0], quad[5], quad[10], quad[15])
    fun minY(quad: FloatArray) = minOf(quad[1], quad[6], quad[11], quad[16])

    it("reads packed alpha across byte boundaries") {
        val mask = WilyHullAlpha(
            width = 9,
            height = 1,
            opaqueBits = byteArrayOf(0x80.toByte(), 1),
            partialPixels = null
        )
        mask.at(
            u = 0.5f / 9f,
            v = 0.5f
        ) shouldBe 0
        mask.at(
            u = 7.5f / 9f,
            v = 0.5f
        ) shouldBe 255
        mask.at(
            u = 8.5f / 9f,
            v = 0.5f
        ) shouldBe 255
    }

    it("clips to the current alpha pixels and preserves both alphas") {
        val hull = sprite(3).apply { setAlpha(0.5f) }
        val player = sprite(1).apply { setAlpha(0.5f) }
        val quads = draw(
            hull = hull,
            player = player
        )
        quads.shouldHaveSize(2)
        minX(quads[0]) shouldBe 1f
        minY(quads[0]) shouldBe 0f
        quads[0][2] shouldBe Color.toFloatBits(0f, 0f, 0f, 0.5f * 0.5f * 128f / 255f)
        minX(quads[1]) shouldBe 0f
        minY(quads[1]) shouldBe 1f
    }

    it("tracks hull flip and both draw offsets") {
        val hull = sprite(3).apply { flip(true, false); drawOffsetX = 3f; drawOffsetY = 4f }
        val player = sprite(1).apply { drawOffsetX = 3f; drawOffsetY = 4f }
        val quads = draw(
            hull = hull,
            player = player
        )
        quads.shouldHaveSize(2)
        minX(quads[0]) shouldBe 3f
        minY(quads[0]) shouldBe 4f
        minX(quads[1]) shouldBe 4f
        minY(quads[1]) shouldBe 5f
    }

    it("skips hidden, transparent, behind and nonoverlapping sprites") {
        val hull = sprite(3)
        val player = sprite(1)
        hull.hidden = true
        draw(
            hull = hull,
            player = player
        ).shouldBeEmpty()
        hull.hidden = false
        hull.setAlpha(0f)
        draw(
            hull = hull,
            player = player
        ).shouldBeEmpty()
        hull.setAlpha(1f)
        hull.priority.value = -1
        draw(
            hull = hull,
            player = player
        ).shouldBeEmpty()
        hull.priority.section = DrawingSection.FOREGROUND
        draw(
            hull = hull,
            player = player
        ).shouldHaveSize(2)
        player.drawOffsetX = 10f
        draw(
            hull = hull,
            player = player
        ).shouldBeEmpty()
    }
})
