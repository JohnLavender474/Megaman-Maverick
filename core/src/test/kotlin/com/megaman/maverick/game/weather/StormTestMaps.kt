package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals

private const val PPM = ConstVals.PPM.toFloat()

internal fun tileRect(x: Float, y: Float, width: Float, height: Float, name: String? = null, stormCover: Boolean? = null) =
    RectangleMapObject(x * PPM, y * PPM, width * PPM, height * PPM).apply {
        this.name = name
        if (stormCover != null) properties.put(ConstKeys.STORM_COVER, stormCover)
    }

internal fun mapLayer(name: String, vararg objects: MapObject) = MapLayer().apply {
    this.name = name
    objects.forEach { this.objects.add(it) }
}

internal fun tiledMap(vararg layers: MapLayer) = TiledMap().apply { layers.forEach { this.layers.add(it) } }

internal const val FAR_COLOR = 0x111111FF
internal const val MID_COLOR = 0x222222FF
internal const val NEAR_COLOR = 0x333333FF
internal const val GUST_COLOR = 0x444444FF
internal const val GRIT_COLOR = 0x555555FF
internal const val SHEET_COLOR = 0x666666FF

internal fun stripArt(
    far: Int = StormLayerFill.CLEAR,
    mid: Int = StormLayerFill.CLEAR,
    near: Int = StormLayerFill.CLEAR,
    gust: Int = StormLayerFill.CLEAR,
    grit: Int = StormLayerFill.CLEAR,
    sheet: Int = StormLayerFill.CLEAR
): StormStripArt {
    fun strip(color: Int) = IntArray(StormStripArt.STRIP_WIDTH * StormStripArt.STRIP_HEIGHT) { color }
    return StormStripArt(
        strip(far), strip(mid), strip(near), strip(gust), strip(grit),
        IntArray(StormStripArt.SHEET_WIDTH * StormStripArt.SHEET_HEIGHT) { sheet }
    )
}
