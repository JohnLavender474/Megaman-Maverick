package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas

/** Where each frame of each [StormSheet] is in [texture]. It does not change, so that any thread can read it. */
class StormSheetRegions(atlas: TextureAtlas) {

    val texture: Texture
    val texelWidth: Float
    val texelHeight: Float

    private val lefts = Array(StormSheet.entries.size) { IntArray(StormSheet.entries[it].frames) }
    private val tops = Array(StormSheet.entries.size) { IntArray(StormSheet.entries[it].frames) }

    init {
        var page: Texture? = null
        StormSheet.entries.forEach { sheet ->
            for (frame in 0 until sheet.frames) {
                val name = sheet.regionOf(frame)
                val region = atlas.findRegion(name)
                    ?: throw IllegalStateException("The storm atlas has no region $name")
                if (page != null && region.texture !== page)
                    throw IllegalStateException("The storm atlas has more than one page. Pack StormSheets.tps on one.")
                page = region.texture
                lefts[sheet.ordinal][frame] = region.regionX
                tops[sheet.ordinal][frame] = region.regionY
            }
        }
        texture = page!!
        texelWidth = 1f / texture.width
        texelHeight = 1f / texture.height
    }

    fun left(sheetOrdinal: Int, frame: Int) = lefts[sheetOrdinal][frame]

    fun top(sheetOrdinal: Int, frame: Int) = tops[sheetOrdinal][frame]
}
