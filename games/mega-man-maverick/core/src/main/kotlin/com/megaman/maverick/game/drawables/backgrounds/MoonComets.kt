package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegamanMaverickGame
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.drawables.backgrounds.Background

class MoonComets(game: MegamanMaverickGame, it: RectangleMapObject) : Background(
    game = game,
    key = TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    model = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_14.source, TAG),
    modelWidth = 32f * ConstVals.PPM,
    modelHeight = 14f * ConstVals.PPM,
    rows = 3,
    columns = 4,
    priority = DrawingPriority(DrawingSection.BACKGROUND, 3),
    parallaxX = 0.12f,
    parallaxY = 0.08f
) {

    companion object {
        const val TAG = "MoonComets"
        private const val ANIM_ROWS = 8
        private const val ANIM_COLUMNS = 2
        private const val IDLE_1_DUR = 1.4f
        private const val IDLE_2_DUR = 2.3f
        private const val FLY_DUR = 0.06f
        private const val FLY_FRAMES = 7
    }

    private val animation = Animation(
        region = game.assets.getTextureRegion(MaverickTextureAsset.BACKGROUNDS_14.source, TAG),
        rows = ANIM_ROWS,
        columns = ANIM_COLUMNS,
        durations = gdxArrayOf(IDLE_1_DUR).apply {
            repeat(FLY_FRAMES) { add(FLY_DUR) }
            add(IDLE_2_DUR)
            repeat(FLY_FRAMES) { add(FLY_DUR) }
        }
    )

    override fun update(delta: Float) {
        super.update(delta)
        animation.update(delta)
        val region = animation.getCurrentRegion()
        backgroundSprites.forEach { _, _, sprite -> sprite?.setRegion(region) }
    }
}
