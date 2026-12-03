package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.drawables.backgrounds.Background

class EarthBackdrop(game: MegamanMaverickGame, it: RectangleMapObject) : Background(
    game,
    TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    modelWidth = it.rectangle.width,
    modelHeight = it.rectangle.height,
    rows = ROWS,
    columns = COLS,
    parallaxX = 0.25f,
    parallaxY = 0.1f,
    model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_6.source, TAG),
    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
    initPos = Vector2(it.rectangle.getCenter().x, it.rectangle.getCenter().y + 3f * ConstVals.PPM)
) {

    companion object {
        const val TAG = "EarthBackdrop"
        private const val ROWS = 1
        private const val COLS = 1
    }
}

