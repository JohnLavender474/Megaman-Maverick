package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset

/** Rises by one texture height per [RISE_DUR] and starts again: the texture must stay seamless in y. */
class OceanBubbles(game: MegamanMaverickGame, it: RectangleMapObject) : ScrollingBackground(
    game = game,
    key = TAG,
    region = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_15.source, TAG),
    start = Vector2(it.rectangle.x, it.rectangle.y - SIZE * ConstVals.PPM),
    target = Vector2(it.rectangle.x, it.rectangle.y),
    duration = RISE_DUR,
    width = SIZE * ConstVals.PPM,
    height = SIZE * ConstVals.PPM,
    rows = 3,
    cols = 6,
    initPos = Vector2(it.rectangle.x + (SIZE / 2f + OFFSET_X) * ConstVals.PPM, 0f),
    priority = DrawingPriority(DrawingSection.BACKGROUND, 6)
) {

    companion object {
        const val TAG = "OceanBubbles"
        private const val SIZE = 16f
        private const val RISE_DUR = 12f
        private const val OFFSET_X = -140.875f
        private const val PARALLAX_X = 10f / 16f
        private const val PARALLAX_Y = 1f
    }

    init {
        parallaxX = PARALLAX_X
        parallaxY = PARALLAX_Y
    }
}
