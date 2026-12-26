package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TEXTURE_ASSET_PREFIX
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.drawables.backgrounds.AnimatedBackground
import com.megaman.maverick.game.drawables.backgrounds.AnimatedStars
import com.megaman.maverick.game.drawables.backgrounds.Background
import com.megaman.maverick.game.drawables.backgrounds.DesertCanyon
import com.megaman.maverick.game.drawables.backgrounds.DesertNoSunSky
import com.megaman.maverick.game.drawables.backgrounds.DesertSunSky
import com.megaman.maverick.game.drawables.backgrounds.EarthBackdrop
import com.megaman.maverick.game.drawables.backgrounds.HangarBackground
import com.megaman.maverick.game.drawables.backgrounds.Moon
import com.megaman.maverick.game.drawables.backgrounds.MoonComets
import com.megaman.maverick.game.drawables.backgrounds.MoonNebula
import com.megaman.maverick.game.drawables.backgrounds.MoonRidge
import com.megaman.maverick.game.drawables.backgrounds.MoonSky
import com.megaman.maverick.game.drawables.backgrounds.ScrollingStars
import com.megaman.maverick.game.drawables.backgrounds.Space
import com.megaman.maverick.game.drawables.backgrounds.StarfieldTest
import com.megaman.maverick.game.drawables.backgrounds.UndergroundPipes
import com.megaman.maverick.game.drawables.backgrounds.WindyClouds
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toProps

class BackgroundLayerBuilder(private val params: MegaMapLayerBuildersParams) : ITiledMapLayerBuilder {

    companion object {
        const val TAG = "BackgroundLayerBuilder"
        const val ANIMATED_BACKGROUND = "AnimatedBackground"

        private val PRESET_BACKGROUNDS: ObjectMap<String, (MegamanMaverickGame, RectangleMapObject) -> Background> = objectMapOf(
            "UndergroundPipes" pairTo { game, o -> UndergroundPipes(game, o) },
            "DesertCanyon" pairTo { game, o -> DesertCanyon(game, o) },
            "DesertNoSunSky" pairTo { game, o -> DesertNoSunSky(game, o) },
            "DesertSunSky" pairTo { game, o -> DesertSunSky(game, o) },
            "Space" pairTo { game, o -> Space(game, o) },
            "StarfieldTest" pairTo { game, o -> StarfieldTest(game, o) },
            "MoonNebula" pairTo { game, o -> MoonNebula(game, o) },
            "MoonSky" pairTo { game, o -> MoonSky(game, o) },
            "MoonComets" pairTo { game, o -> MoonComets(game, o) },
            "MoonRidge" pairTo { game, o -> MoonRidge(game, o) },
            "EarthBackdrop" pairTo { game, o -> EarthBackdrop(game, o) },
            "Moon" pairTo { game, o -> Moon(game, o) },
            "HangarBackground" pairTo { game, o ->
                HangarBackground(
                    game = game,
                    o = o
                )
            },
            "WindyClouds" pairTo { game, o ->
                WindyClouds(
                    game,
                    o.rectangle.getPosition(GameObjectPools.fetch(Vector2::class)),
                    o.rectangle.width,
                    o.rectangle.height
                )
            },
            "AnimatedStars" pairTo { game, o ->
                AnimatedStars(
                    game,
                    o.rectangle.getPosition(GameObjectPools.fetch(Vector2::class))
                )
            },
            "ScrollingStars" pairTo { game, o ->
                ScrollingStars(
                    game,
                    o.rectangle.getPosition(GameObjectPools.fetch(Vector2::class))
                )
            },
            "CrystalBKG" pairTo { game, o ->
                Background(
                    game = game,
                    key = o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_6.source, "CrystalBKG"),
                    modelWidth = o.rectangle.width,
                    modelHeight = o.rectangle.height,
                    rows = o.properties.get(ConstKeys.ROWS) as Int,
                    columns = o.properties.get(ConstKeys.COLUMNS) as Int,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 1)
                )
            },
            "InfernoBKG" pairTo { game, o ->
                AnimatedBackground(
                    game = game,
                    key = o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_6.source, "InfernoBKG_v2"),
                    modelWidth = o.rectangle.width,
                    modelHeight = o.rectangle.height,
                    rows = o.properties.get(ConstKeys.ROWS) as Int,
                    columns = o.properties.get(ConstKeys.COLUMNS) as Int,
                    animRows = 2,
                    animColumns = 1,
                    duration = 0.2f,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                )
            },
            "ForestBKG" pairTo { game, o ->
                Background(
                    game = game,
                    o.name,
                    o.rectangle.x,
                    o.rectangle.y,
                    game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_3.source, "ForestBKG"),
                    o.rectangle.width,
                    o.rectangle.height,
                    o.properties.get(ConstKeys.ROWS) as Int,
                    o.properties.get(ConstKeys.COLUMNS) as Int,
                    DrawingPriority(DrawingSection.BACKGROUND, 1)
                )
            },
            "ForestBKG_v2" pairTo { game, o ->
                Background(
                    game = game,
                    key = o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_3.source, "ForestBKG_v2"),
                    modelWidth = o.rectangle.width,
                    modelHeight = o.rectangle.height,
                    rows = o.properties.get(ConstKeys.ROWS) as Int,
                    columns = o.properties.get(ConstKeys.COLUMNS) as Int,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                    parallaxX = 5f / 16f,
                    parallaxY = 0f
                )
            },
            "GlacierBKG" pairTo { game, o ->
                AnimatedBackground(
                    game = game,
                    o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_4.source, "GlacierBKG_v2"),
                    modelWidth = (300f / 32f) * 2f * ConstVals.PPM,
                    modelHeight = (225f / 32f) * 2f * ConstVals.PPM,
                    rows = 1,
                    columns = 30,
                    animRows = 2,
                    animColumns = 2,
                    duration = 0.2f,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                    initPos = Vector2(o.rectangle.getCenter().x, o.rectangle.getCenter().y - 2f * ConstVals.PPM),
                    parallaxX = 5f / 16f,
                    parallaxY = 0f
                )
            },
            "GlacierCloudsBKG" pairTo { game, o ->
                Background(
                    game = game,
                    o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y + ConstVals.PPM,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_5.source, "GlacierCloudsBKG"),
                    modelWidth = (300f / 32f) * 2f * ConstVals.PPM,
                    modelHeight = (225f / 32f) * 2f * ConstVals.PPM,
                    rows = 1,
                    columns = 30,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
                    initPos = Vector2(o.rectangle.getCenter().x, o.rectangle.getCenter().y),
                    parallaxX = 5f / 32f,
                    parallaxY = 0f
                )
            },
            "BKG12" pairTo { game, o ->
                Background(
                    game = game,
                    o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_2.source, "BKG12"),
                    modelWidth = o.rectangle.width,
                    modelHeight = o.rectangle.height,
                    rows = 10,
                    columns = 50,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
                    initPos = Vector2(
                        o.rectangle.getCenter().x + 5f * ConstVals.PPM,
                        o.rectangle.getCenter().y + 5f * ConstVals.PPM
                    ),
                    parallaxX = 0.1f,
                    parallaxY = 0f
                )
            },
            "SunriseHills" pairTo { game, o ->
                AnimatedBackground(
                    game = game,
                    o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_7.source, "SunriseHills"),
                    modelWidth = 16f * ConstVals.PPM,
                    modelHeight = 32f * ConstVals.PPM,
                    rows = 1,
                    columns = 50,
                    animRows = 2,
                    animColumns = 4,
                    duration = 0.2f,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 2),
                    parallaxX = 5f / 16f,
                    parallaxY = 0f
                )
            },
            "SunsetHills" pairTo { game, o ->
                Background(
                    game = game,
                    o.name,
                    startX = o.rectangle.x,
                    startY = o.rectangle.y,
                    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_7.source, "SunsetHills"),
                    modelWidth = 16f * ConstVals.PPM,
                    modelHeight = 32f * ConstVals.PPM,
                    rows = 1,
                    columns = 50,
                    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                    parallaxX = 5f / 16f,
                    parallaxY = 0f
                )
            }
        )
    }

    override fun build(layer: MapLayer, returnProps: Properties) {
        val backgrounds = Array<Background>()
        val iter = layer.objects.iterator()
        while (iter.hasNext()) {
            val o = iter.next()
            if (o !is RectangleMapObject) continue

            if (o.name != null && PRESET_BACKGROUNDS.containsKey(o.name)) {
                GameLogger.debug(TAG, "build(): building preset background ${o.name}")
                val supplier = PRESET_BACKGROUNDS[o.name]!!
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

