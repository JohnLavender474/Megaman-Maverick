package com.megaman.maverick.game.weather

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData
import com.megaman.maverick.game.assets.TextureAsset
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.io.File

class StormSheetTest : DescribeSpec({

    describe("the storm atlas") {

        val file = listOf("assets", "../assets").map { File(it, TextureAsset.STORM_SHEETS.source) }.first { it.exists() }
        val data = TextureAtlasData(FileHandle(file), FileHandle(file.parentFile), false)

        it("is one page of at most 2048 px on a side") {
            data.pages.size shouldBe 1
            (data.pages[0].width <= 2048f && data.pages[0].height <= 2048f) shouldBe true
        }

        it("holds each frame of each sheet, unrotated, in the size that the layout uses") {
            StormSheet.entries.forEach { sheet ->
                for (frame in 0 until sheet.frames) {
                    val name = sheet.regionOf(frame)
                    withClue(name) {
                        val region = data.regions.single { it.name == name }
                        region.width shouldBe sheet.width
                        region.height shouldBe sheet.height
                        region.rotate shouldBe false
                    }
                }
            }
        }
    }
})
