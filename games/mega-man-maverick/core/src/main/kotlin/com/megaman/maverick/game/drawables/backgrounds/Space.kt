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
import com.maverick.game.engine.drawables.backgrounds.AnimatedBackground

class Space(game: MegamanMaverickGame, it: RectangleMapObject) : AnimatedBackground(
    game,
    TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    modelWidth = MODEL_WIDTH * ConstVals.PPM,
    modelHeight = MODEL_HEIGHT * ConstVals.PPM,
    rows = ROWS,
    columns = COLS,
    parallaxX = 0.02f,
    parallaxY = 0.02f,
    animRows = ANIM_ROWS,
    animColumns = ANIM_COLS,
    duration = ANIM_DUR,
    model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_6.source, TAG),
    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
    initPos = Vector2(it.rectangle.getCenter().x + 15f * ConstVals.PPM, it.rectangle.getCenter().y + 5f * ConstVals.PPM)
) {

    companion object {
        const val TAG = "Space"
        private const val ROWS = 100
        private const val COLS = 100
        private const val ANIM_ROWS = 2
        private const val ANIM_COLS = 1
        private const val ANIM_DUR = 0.5f
        private const val MODEL_WIDTH = 16f
        private const val MODEL_HEIGHT = 14f
    }
}
