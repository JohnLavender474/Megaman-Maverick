package com.maverick.game.engine.spawns

import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.utils.extensions.getShape

object SpawnerShapeFactory {

    fun getSpawnShape(entityType: EntityType, mapObject: MapObject): IGameShape2D {
        /*
        if (entityType == EntityType.DECORATION && mapObject.name == Lantern.TAG) {
            val bounds = GameCircle()
                .setRadius(Lantern.RADIUS * ConstVals.PPM.toFloat())
                .setCenter(mapObject.getShape().getCenter())
            return bounds
        }
         */
        return mapObject.getShape()
    }
}
