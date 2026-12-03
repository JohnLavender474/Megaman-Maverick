package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.utils.OwnedArray

class ShelterField {

    companion object {
        const val LEE = "StormLee"
        const val EXPOSED = "StormExposed"
        const val PROBE_LENGTH = 3f
        const val PROBE_HEIGHT = 0.25f
        const val LOW_PROBE_BOTTOM = 0.25f
        const val HIGH_PROBE_BOTTOM = 1.25f
        const val BLOCK_MARGIN = ShelterSeeker.REACH + 1f
    }

    private val covers = OwnedArray { GameRectangle() }
    private val blocks = OwnedArray { GameRectangle() }
    private val lees = OwnedArray { GameRectangle() }
    private val exposed = OwnedArray { GameRectangle() }

    val coverBounds: OwnedArray<GameRectangle>
        get() = covers
    val blockBounds: OwnedArray<GameRectangle>
        get() = blocks
    val leeBounds: OwnedArray<GameRectangle>
        get() = lees
    val exposedBounds: OwnedArray<GameRectangle>
        get() = exposed

    private var wind = Facing.LEFT

    private val coverArea = GameRectangle()
    private val blockArea = GameRectangle()
    private val objectBounds = GameRectangle()
    private val lowProbe = GameRectangle()
    private val highProbe = GameRectangle()

    fun load(map: TiledMap, zone: GameRectangle, wind: Facing) {
        covers.clear()
        blocks.clear()
        lees.clear()
        exposed.clear()
        this.wind = wind

        val reach = PROBE_LENGTH * ConstVals.PPM
        coverArea.set(zone).translateSize(reach, 0f)
        if (wind == Facing.RIGHT) coverArea.translate(-reach, 0f)
        val margin = BLOCK_MARGIN * ConstVals.PPM
        blockArea.set(zone).translate(-margin, -margin).translateSize(2f * margin, 2f * margin)

        val layers = map.layers
        for (i in 0 until layers.count) {
            val layer = layers.get(i)
            if (!layer.isVisible) continue
            when {
                MegaMapLayerBuilders.getLayerKey(layer.name) == ConstKeys.BLOCKS -> loadCovers(layer)
                layer.name == ConstKeys.STORM_SHELTER -> loadOverrides(layer, zone)
            }
        }
    }

    fun isSheltered(bounds: GameRectangle): Boolean {
        if (exposed.any { it.overlaps(bounds) }) return false
        if (lees.any { it.overlaps(bounds) }) return true

        // TODO: the probes take the bottom edge as the feet, so a body under another gravity direction gets a wrong
        //  shelter; no storm room has another gravity (item 078i, #480)
        val length = PROBE_LENGTH * ConstVals.PPM
        val height = PROBE_HEIGHT * ConstVals.PPM
        val x = if (wind == Facing.LEFT) bounds.getMaxX() else bounds.getX() - length
        lowProbe.set(x, bounds.getY() + LOW_PROBE_BOTTOM * ConstVals.PPM, length, height)
        highProbe.set(x, bounds.getY() + HIGH_PROBE_BOTTOM * ConstVals.PPM, length, height)
        return covers.any { it.overlaps(lowProbe) } && covers.any { it.overlaps(highProbe) }
    }

    fun overlapsBlock(bounds: GameRectangle) = blocks.any { it.overlaps(bounds) }

    private fun loadCovers(layer: MapLayer) {
        val objects = layer.objects
        for (i in 0 until objects.count) {
            val mapObject = objects.get(i)
            loadBlock(mapObject)
            val stormCover = stormCoverOf(mapObject, layer)
            val isCover = when (mapObject.name) {
                null, Block.TAG -> stormCover != false
                else -> stormCover == true
            }
            if (!isCover) continue
            if (mapObject !is RectangleMapObject) throw IllegalArgumentException(
                "Map object ${describe(mapObject, layer)} has ${ConstKeys.STORM_COVER}=true, but only a rectangle " +
                    "can be storm cover. Remove the property or draw the cover as a rectangle."
            )
            objectBounds.set(mapObject.rectangle)
            if (objectBounds.overlaps(coverArea)) covers.add().set(objectBounds)
        }
    }

    // TODO: only rectangles are blocks here, so a slope (a polygon) is no floor for the shelter seeker and a moving
    //  block counts at its map place; no storm room has either (item 078i, #480)
    private fun loadBlock(mapObject: MapObject) {
        if (mapObject !is RectangleMapObject) return
        objectBounds.set(mapObject.rectangle)
        if (objectBounds.overlaps(blockArea)) blocks.add().set(objectBounds)
    }

    private fun loadOverrides(layer: MapLayer, zone: GameRectangle) {
        val objects = layer.objects
        for (i in 0 until objects.count) {
            val mapObject = objects.get(i)
            val target = when (mapObject.name) {
                LEE -> lees
                EXPOSED -> exposed
                else -> throw IllegalArgumentException(
                    "Map object ${describe(mapObject, layer)} is in the layer ${ConstKeys.STORM_SHELTER}, which " +
                        "takes only rectangles named $LEE or $EXPOSED. Rename it or move it to another layer."
                )
            }
            if (mapObject !is RectangleMapObject) throw IllegalArgumentException(
                "Map object ${describe(mapObject, layer)} must be a rectangle. Draw it as a rectangle."
            )
            objectBounds.set(mapObject.rectangle)
            if (objectBounds.overlaps(zone)) target.add().set(objectBounds)
        }
    }

    private fun stormCoverOf(mapObject: MapObject, layer: MapLayer): Boolean? {
        val value = mapObject.properties.get(ConstKeys.STORM_COVER) ?: return null
        if (value !is Boolean) throw IllegalArgumentException(
            "Map object ${describe(mapObject, layer)} has ${ConstKeys.STORM_COVER}=$value. " +
                "Make it a bool property (true or false)."
        )
        return value
    }

    private fun describe(mapObject: MapObject, layer: MapLayer) =
        "${mapObject.name} (id=${mapObject.properties.get(ConstKeys.ID)}, layer=${layer.name})"
}
