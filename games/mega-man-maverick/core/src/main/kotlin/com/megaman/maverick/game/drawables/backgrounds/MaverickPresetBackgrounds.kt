package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.utils.GameObjectPools
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.drawables.backgrounds.AnimatedBackground
import com.maverick.game.engine.drawables.backgrounds.Background

object MaverickPresetBackgrounds {

    val BY_NAME: ObjectMap<String, (MegamanMaverickGame, RectangleMapObject) -> Background> = objectMapOf(
        "UndergroundPipes" pairTo { game, o -> UndergroundPipes(game, o) },
        "DesertCanyon" pairTo { game, o -> DesertCanyon(game, o) },
        "DesertNoSunSky" pairTo { game, o -> DesertNoSunSky(game, o) },
        "DesertSunSky" pairTo { game, o -> DesertSunSky(game, o) },
        "Space" pairTo { game, o -> Space(game, o) },
        "MoonNebula" pairTo { game, o -> MoonNebula(game, o) },
        "MoonSky" pairTo { game, o -> MoonSky(game, o) },
        "MoonComets" pairTo { game, o -> MoonComets(game, o) },
        "MoonRidge" pairTo { game, o -> MoonRidge(game, o) },
        "EarthBackdrop" pairTo { game, o -> EarthBackdrop(game, o) },
        "Moon" pairTo { game, o -> Moon(game, o) },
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
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_6.source, "CrystalBKG"),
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
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_6.source, "InfernoBKG_v2"),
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
                game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_3.source, "ForestBKG"),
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
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_3.source, "ForestBKG_v2"),
                modelWidth = o.rectangle.width,
                modelHeight = o.rectangle.height,
                rows = o.properties.get(ConstKeys.ROWS) as Int,
                columns = o.properties.get(ConstKeys.COLUMNS) as Int,
                priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                parallaxX = 0.075f,
                parallaxY = 0f
            )
        },
        "GlacierBKG" pairTo { game, o ->
            AnimatedBackground(
                game = game,
                o.name,
                startX = o.rectangle.x,
                startY = o.rectangle.y,
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_4.source, "GlacierBKG_v2"),
                modelWidth = (300f / 32f) * 2f * ConstVals.PPM,
                modelHeight = (225f / 32f) * 2f * ConstVals.PPM,
                rows = 1,
                columns = 30,
                animRows = 2,
                animColumns = 2,
                duration = 0.2f,
                priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                initPos = Vector2(o.rectangle.getCenter().x, o.rectangle.getCenter().y - 2f * ConstVals.PPM),
                parallaxX = 0.075f,
                parallaxY = 0f
            )
        },
        "GlacierCloudsBKG" pairTo { game, o ->
            Background(
                game = game,
                o.name,
                startX = o.rectangle.x,
                startY = o.rectangle.y + ConstVals.PPM,
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_5.source, "GlacierCloudsBKG"),
                modelWidth = (300f / 32f) * 2f * ConstVals.PPM,
                modelHeight = (225f / 32f) * 2f * ConstVals.PPM,
                rows = 1,
                columns = 30,
                priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
                initPos = Vector2(o.rectangle.getCenter().x, o.rectangle.getCenter().y),
                parallaxX = 0.05f,
                parallaxY = 0f
            )
        },
        "BKG12" pairTo { game, o ->
            Background(
                game = game,
                o.name,
                startX = o.rectangle.x,
                startY = o.rectangle.y,
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_2.source, "BKG12"),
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
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_7.source, "SunriseHills"),
                modelWidth = 16f * ConstVals.PPM,
                modelHeight = 32f * ConstVals.PPM,
                rows = 1,
                columns = 50,
                animRows = 2,
                animColumns = 4,
                duration = 0.2f,
                priority = DrawingPriority(DrawingSection.BACKGROUND, 2),
                parallaxX = 0.1f,
                parallaxY = 0f
            )
        },
        "SunsetHills" pairTo { game, o ->
            Background(
                game = game,
                o.name,
                startX = o.rectangle.x,
                startY = o.rectangle.y,
                model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_7.source, "SunsetHills"),
                modelWidth = 16f * ConstVals.PPM,
                modelHeight = 32f * ConstVals.PPM,
                rows = 1,
                columns = 50,
                priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
                parallaxX = 0.1f,
                parallaxY = 0f
            )
        }
    )
}
