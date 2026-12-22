package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset

class LunarMeteorShower(game: MegamanMaverickGame, it: RectangleMapObject) : AnimatedBackground(
    game = game,
    key = TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y - ConstVals.VIEW_HEIGHT * ConstVals.PPM,
    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_16.source, TAG),
    modelWidth = ConstVals.VIEW_WIDTH * ConstVals.PPM,
    modelHeight = ConstVals.VIEW_HEIGHT * ConstVals.PPM,
    rows = 3,
    columns = 4,
    animRows = 2,
    animColumns = 4,
    duration = 0.1f,
    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
    parallaxX = 1f / 32f,
    parallaxY = 1f / 32f,
    initPos = Vector2(
        it.rectangle.x + ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f,
        it.rectangle.y + ConstVals.VIEW_HEIGHT * ConstVals.PPM / 2f
    )
) {

    companion object {
        const val TAG = "LunarMeteorShower"
    }
}
