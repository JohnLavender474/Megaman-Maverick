package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder.Companion.TAG
import com.megaman.maverick.game.utils.extensions.toProps
import kotlin.reflect.KClass

class SensorsLayerBuilder(private val params: MegaMapLayerBuildersParams) : ITiledMapLayerBuilder {

    override fun build(layer: MapLayer, returnProps: Properties) {
        val entityType = MegaMapLayerBuilders.getEntityTypeOfLayer(layer.name)
            ?: throw IllegalArgumentException("Unknown sensor layer: ${layer.name}")
        layer.objects.forEach { mapObject ->
            if (mapObject is RectangleMapObject) {
                val name = mapObject.name

                val props = mapObject.toProps()
                props.put(ConstKeys.BOUNDS, GameRectangle(mapObject.rectangle))

                val clazz: KClass<out MegaGameEntity>

                try {
                    clazz = params.game.services.entityClassResolver.resolve(entityType, name)
                } catch (e: Exception) {
                    GameLogger.error(
                        TAG, "Failed to create spawner for entity: name=${name}, layer.name=${layer.name}", e
                    )
                    return@forEach
                }

                val entity = MegaEntityFactory.fetch(clazz)!!
                entity.spawn(props)
            }
        }
    }
}
