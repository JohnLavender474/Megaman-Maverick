package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.TEXTURE_ASSET_PREFIX
import com.megaman.maverick.game.drawables.backgrounds.AnimatedBackground
import com.megaman.maverick.game.drawables.backgrounds.Background
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toProps

class BackgroundLayerBuilder(private val params: MegaMapLayerBuildersParams) : ITiledMapLayerBuilder {

    companion object {
        const val TAG = "BackgroundLayerBuilder"
        const val ANIMATED_BACKGROUND = "AnimatedBackground"
    }

    private val presetBKGMap = params.game.params.title.presetBackgrounds

    override fun build(layer: MapLayer, returnProps: Properties) {
        val backgrounds = Array<Background>()
        val iter = layer.objects.iterator()
        while (iter.hasNext()) {
            val o = iter.next()
            if (o !is RectangleMapObject) continue

            if (o.name != null && presetBKGMap.containsKey(o.name)) {
                GameLogger.debug(TAG, "build(): building preset background ${o.name}")
                val supplier = presetBKGMap[o.name]!!
                val background = supplier.invoke(params.game, o)
                backgrounds.add(background)
                continue
            }

            GameLogger.debug(TAG, "build(): building custom background ${o.name}")

            val props = o.properties.toProps()

            val atlasKey = TEXTURE_ASSET_PREFIX + props.get(ConstKeys.ATLAS, String::class)!!
            val regionKey = props.get(ConstKeys.REGION, String::class)!!
            val backgroundRegion = params.game.assets.getTextureRegion(atlasKey, regionKey)

            val rows = props.get(ConstKeys.ROWS, Int::class)!!
            val columns = props.get(ConstKeys.COLUMNS, Int::class)!!

            val offsetX = props.getOrDefault(ConstKeys.OFFSET_X, 0f, Float::class) * ConstVals.PPM
            val offsetY = props.getOrDefault(ConstKeys.OFFSET_Y, 0f, Float::class) * ConstVals.PPM

            val parallaxX =
                props.getOrDefault("${ConstKeys.PARALLAX}_${ConstKeys.X}", ConstVals.DEFAULT_PARALLAX_X, Float::class)
            val parallaxY =
                props.getOrDefault("${ConstKeys.PARALLAX}_${ConstKeys.Y}", ConstVals.DEFAULT_PARALLAX_Y, Float::class)

            val rotatable = props.getOrDefault(ConstKeys.ROTATION, true, Boolean::class)

            val section = DrawingSection.valueOf(
                props.getOrDefault(
                    ConstKeys.SECTION,
                    DrawingSection.BACKGROUND.name,
                    String::class
                )
            )
            val priority = props.getOrDefault(ConstKeys.PRIORITY, 0, Int::class)

            val animRowsKey = "${ConstKeys.ANIMATION}_${ConstKeys.ROWS}"
            val background = if (o.name == ANIMATED_BACKGROUND || props.containsKey(animRowsKey)) {
                val animRows = props.get(animRowsKey, Int::class)!!
                val animColumns = props.get("${ConstKeys.ANIMATION}_${ConstKeys.COLUMNS}", Int::class)!!
                val duration = props.get(ConstKeys.DURATION, Float::class)!!
                AnimatedBackground(
                    game = params.game,
                    o.name,
                    o.rectangle.x,
                    o.rectangle.y,
                    backgroundRegion,
                    o.rectangle.width,
                    o.rectangle.height,
                    rows,
                    columns,
                    animRows,
                    animColumns,
                    duration,
                    initPos = Vector2(o.rectangle.getCenter().x + offsetX, o.rectangle.getCenter().y + offsetY),
                    parallaxX = parallaxX,
                    parallaxY = parallaxY,
                    rotatable = rotatable,
                    priority = DrawingPriority(section, priority)
                )
            } else Background(
                game = params.game,
                o.name,
                o.rectangle.x,
                o.rectangle.y,
                backgroundRegion,
                o.rectangle.width,
                o.rectangle.height,
                rows,
                columns,
                initPos = Vector2(o.rectangle.getCenter().x + offsetX, o.rectangle.getCenter().y + offsetY),
                parallaxX = parallaxX,
                parallaxY = parallaxY,
                rotatable = rotatable,
                priority = DrawingPriority(section, priority)
            )
            backgrounds.add(background)
        }
        returnProps.put(ConstKeys.BACKGROUNDS, backgrounds)

        val backgroundsToHide = ObjectSet<String>()
        layer.properties.get("${ConstKeys.HIDDEN}_${ConstKeys.BACKGROUNDS}", String::class.java)
            ?.split(",")
            ?.forEach { backgroundsToHide.add(it) }
        returnProps.put("${ConstKeys.HIDDEN}_${ConstKeys.BACKGROUNDS}", backgroundsToHide)
        GameLogger.debug(TAG, "build(): backgroundsToHide=$backgroundsToHide")
    }
}

