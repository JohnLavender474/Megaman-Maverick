package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.maverick.game.engine.common.enums.Facing
import com.megaman.maverick.game.TEST_TEXTURE_SIZE
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.testTexture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val REGION_X = 100
private const val REGION_Y = 40

class StormQuadVerticesTest : DescribeSpec({

    val regions = StormSheetRegions(TestAtlas(AtlasRegion(testTexture(), REGION_X, REGION_Y, 64, 64)))

    /** The corners in the order of a sprite batch: x, y and the px of the texture, from the bottom left clockwise. */
    fun corners(sheet: StormSheet, wind: Facing): List<List<Float>> {
        val quads = StormQuads()
        quads.add(sheet = sheet, frame = 0, sheetX = 3, sheetY = 5, left = 10, top = -50, width = 20, height = 8)
        val values = StormQuadVertices().apply { set(quads = quads, regions = regions, wind = wind) }.values
        return (0 until 4).map { i ->
            val at = i * StormQuadVertices.FLOATS_PER_VERTEX
            values[at + 2] shouldBe Color.WHITE_FLOAT_BITS
            listOf(values[at], values[at + 1], values[at + 3] * TEST_TEXTURE_SIZE, values[at + 4] * TEST_TEXTURE_SIZE)
        }
    }

    it("puts a quad at its place in the world, 2 game px per NES px, with its part of the sheet upright") {
        corners(StormSheet.FAR_STRIP, Facing.LEFT) shouldBe listOf(
            listOf(20f, 84f, 103f, 53f), listOf(20f, 100f, 103f, 45f),
            listOf(60f, 100f, 123f, 45f), listOf(60f, 84f, 123f, 53f)
        )
    }

    it("mirrors the place and the sheet in a wind to the right") {
        corners(StormSheet.FAR_STRIP, Facing.RIGHT) shouldBe listOf(
            listOf(-60f, 84f, 123f, 53f), listOf(-60f, 100f, 123f, 45f),
            listOf(-20f, 100f, 103f, 45f), listOf(-20f, 84f, 103f, 53f)
        )
    }

    it("stretches the one-color sheet of the dark veil over its quad") {
        corners(StormSheet.VEIL_DARK, Facing.LEFT).map { it[2] to it[3] } shouldBe
            listOf(103f to 53f, 103f to 45f, 111f to 45f, 111f to 53f)
    }

    it("keeps every quad past its first capacity") {
        val quads = StormQuads()
        for (i in 0 until 3000) quads.add(
            sheet = StormSheet.FAR_STRIP, frame = 0, sheetX = 0, sheetY = 0, left = i, top = 0, width = 1, height = 1
        )
        val values = StormQuadVertices().apply { set(quads = quads, regions = regions, wind = Facing.LEFT) }.values
        values[2999 * StormQuadVertices.FLOATS_PER_QUAD] shouldBe 2 * 2999f
    }

    it("throws for an atlas of more than one page, because one draw takes one texture") {
        shouldThrow<IllegalStateException> { StormSheetRegions(TestAtlas { AtlasRegion(testTexture(), 0, 0, 64, 64) }) }
    }
})
