package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.drawables.backgrounds.AnimatedBackground

class MoonNebula(game: MegamanMaverickGame, it: RectangleMapObject) : AnimatedBackground(
    game = game,
    key = TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_14.source, TAG),
    modelWidth = 16f * ConstVals.PPM,
    modelHeight = 14f * ConstVals.PPM,
    rows = 3,
    columns = 4,
    animRows = 2,
    animColumns = 2,
    duration = 0.3f,
    priority = DrawingPriority(DrawingSection.BACKGROUND, 1),
    parallaxX = 0.08f,
    parallaxY = 0.08f
) {

    companion object {
        const val TAG = "MoonNebula"
    }
}
