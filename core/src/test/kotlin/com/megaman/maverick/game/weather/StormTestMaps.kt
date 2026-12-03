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
