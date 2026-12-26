package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleOutlet

/** Reads the rooms and the player spawns from the props, so the builders of those layers must run first. */
class BlackHoleOutletsLayerBuilder : ITiledMapLayerBuilder {

    companion object {
        const val TAG = "BlackHoleOutletsLayerBuilder"
    }

    override fun build(layer: MapLayer, returnProps: Properties) {
        val outlets = Array<BlackHoleOutlet>()
        layer.objects.forEach { if (it is RectangleMapObject) outlets.add(readOutlet(it, returnProps)) }
        GameLogger.debug(TAG, "build(): outlets=${outlets.size}")
        returnProps.put(ConstKeys.BLACK_HOLE_OUTLETS, outlets)
    }

    private fun readOutlet(outlet: RectangleMapObject, returnProps: Properties): BlackHoleOutlet {
        val id = outlet.properties.get(ConstKeys.ID)
        val link = outlet.properties.get(ConstKeys.CHECKPOINT) ?: throw InvalidBlackHoleOutletException(
            objectId = id,
            problem = "it has no checkpoint"
        )
        // Assumes that the player spawns are already built: `MegaMapLayerBuilders` builds the player layer first.
        val spawns = returnProps.objects("${ConstKeys.PLAYER}_${ConstKeys.SPAWNS}")
        val checkpoint = spawns.firstOrNull { it === link } ?: throw InvalidBlackHoleOutletException(
            objectId = id,
            problem = "its checkpoint is not a player spawn"
        )
        val rooms = returnProps.objects(ConstKeys.GAME_ROOMS)
        val room = roomOf(
            spot = outlet,
            rooms = rooms
        )
        val checkpointRoom = roomOf(
            spot = checkpoint,
            rooms = rooms
        )
        if (room == null || room !== checkpointRoom) throw InvalidBlackHoleOutletException(
            objectId = id,
            problem = "it is in room '${room?.name}', but its checkpoint '${checkpoint.name}' is in room " +
                "'${checkpointRoom?.name}'"
        )
        return BlackHoleOutlet(
            checkpoint = checkpoint,
            bounds = GameRectangle(outlet.rectangle)
        )
    }

    private fun roomOf(spot: RectangleMapObject, rooms: Array<RectangleMapObject>): RectangleMapObject? {
        val center = spot.rectangle.getCenter(Vector2())
        return rooms.firstOrNull { it.rectangle.contains(center) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Properties.objects(key: String) = get(key) as Array<RectangleMapObject>? ?: Array()
}
