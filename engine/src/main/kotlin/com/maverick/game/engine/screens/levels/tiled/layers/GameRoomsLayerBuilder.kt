package com.maverick.game.engine.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.world.wrap.checkWrapRoomWidths

class GameRoomsLayerBuilder : ITiledMapLayerBuilder {

    companion object {
        const val TAG = "GameRoomsLayerBuilder"
    }

    override fun build(layer: MapLayer, returnProps: Properties) {
        val gameRooms = Array<RectangleMapObject>()
        layer.objects.forEach { if (it is RectangleMapObject) gameRooms.add(it) }
        checkWrapRoomWidths(gameRooms)

        val printedGameRooms = gameRooms.map { "[${it.name}, ${it.rectangle}]" }
        GameLogger.debug(TAG, "build(): Game rooms: $printedGameRooms")

        returnProps.put(ConstKeys.GAME_ROOMS, gameRooms)
    }
}
