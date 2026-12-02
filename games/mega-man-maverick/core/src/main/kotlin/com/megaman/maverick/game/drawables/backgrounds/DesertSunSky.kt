package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.drawables.backgrounds.AnimatedBackground

class DesertSunSky(game: MegamanMaverickGame, it: RectangleMapObject) : AnimatedBackground(
    game,
    "DesertSunSky",
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_7.source, "Desert/SunSky"),
    modelWidth = 16f * ConstVals.PPM,
    modelHeight = 14f * ConstVals.PPM,
    rows = 1,
    columns = 1,
    animRows = 2,
    animColumns = 4,
    duration = 0.15f,
    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
    parallaxX = 0f,
    parallaxY = 0f
)
