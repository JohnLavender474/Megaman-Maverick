package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.TextureAtlas

class StormStripArt(
    val far: IntArray,
    val mid: IntArray,
    val near: IntArray,
    val gust: IntArray,
    val grit: IntArray,
    val sandSheet: IntArray
) {

    companion object {
        const val STRIP_WIDTH = 256
        const val STRIP_HEIGHT = 112
        const val SHEET_WIDTH = 64
        const val SHEET_HEIGHT = 8
        const val FAR_REGION = "Storm/Far"
        const val MID_REGION = "Storm/Mid"
        const val NEAR_REGION = "Storm/Near"
        const val GUST_REGION = "Storm/Gust"
        const val GRIT_REGION = "Storm/Grit"
        const val SAND_SHEET_REGION = "Storm/SandSheet"
        private const val ALPHA_MASK = 0xFF

        fun fromAtlas(atlas: TextureAtlas): StormStripArt {
            val data = atlas.findRegion(FAR_REGION)!!.texture.textureData
            if (!data.isPrepared) data.prepare()
            val pixmap = data.consumePixmap()
            try {
                fun strip(name: String, width: Int, height: Int): IntArray {
                    val region = atlas.findRegion(name)
                        ?: throw IllegalStateException("The storm atlas has no region $name")
                    check(region.regionWidth == width && region.regionHeight == height) {
                        "The storm region $name is ${region.regionWidth}x${region.regionHeight}; it must be " +
                            "${width}x$height"
                    }
                    return readPixels(pixmap, region.regionX, region.regionY, width, height)
                }
                return StormStripArt(
                    far = strip(FAR_REGION, STRIP_WIDTH, STRIP_HEIGHT),
                    mid = strip(MID_REGION, STRIP_WIDTH, STRIP_HEIGHT),
                    near = strip(NEAR_REGION, STRIP_WIDTH, STRIP_HEIGHT),
                    gust = strip(GUST_REGION, STRIP_WIDTH, STRIP_HEIGHT),
                    grit = strip(GRIT_REGION, STRIP_WIDTH, STRIP_HEIGHT),
                    sandSheet = strip(SAND_SHEET_REGION, SHEET_WIDTH, SHEET_HEIGHT)
                )
            } finally {
                if (data.disposePixmap()) pixmap.dispose()
            }
        }

        private fun readPixels(pixmap: Pixmap, left: Int, top: Int, width: Int, height: Int) =
            IntArray(width * height) { i ->
                val rgba = pixmap.getPixel(left + i % width, top + i / width)
                if (rgba and ALPHA_MASK == 0) StormLayerFill.CLEAR else rgba
            }
    }

    init {
        val strips = arrayOf(far, mid, near, gust, grit)
        for (strip in strips) require(strip.size == STRIP_WIDTH * STRIP_HEIGHT) {
            "A storm strip needs ${STRIP_WIDTH * STRIP_HEIGHT} pixels, not ${strip.size}"
        }
        require(sandSheet.size == SHEET_WIDTH * SHEET_HEIGHT) {
            "The sand sheet needs ${SHEET_WIDTH * SHEET_HEIGHT} pixels, not ${sandSheet.size}"
        }
    }
}
