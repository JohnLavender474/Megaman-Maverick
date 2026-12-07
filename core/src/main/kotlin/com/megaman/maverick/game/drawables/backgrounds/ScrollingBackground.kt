package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.UtilMethods.interpolate
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.utils.GameObjectPools

open class ScrollingBackground(
    game: MegamanMaverickGame,
    key: String,
    region: TextureRegion,
    private val start: Vector2,
    private val target: Vector2,
    duration: Float,
    width: Float,
    height: Float,
    rows: Int,
    cols: Int,
    initPos: Vector2 = Vector2(start).add(width / 2f, height / 2f),
    priority: DrawingPriority = DrawingPriority(DrawingSection.BACKGROUND, 0)
) : Background(game, key, start.x, start.y, region, width, height, rows, cols, priority, initPos = initPos) {

    private val timer = Timer(duration)

    override fun update(delta: Float) {
        super.update(delta)
        timer.update(delta)
        if (timer.isFinished()) {
            backgroundSprites.setPosition(start)
            timer.reset()
        } else {
            val position = interpolate(start, target, timer.getRatio(), GameObjectPools.fetch(Vector2::class))
            if (game.isPixelPerfect())
                position.set(MathUtils.round(position.x).toFloat(), MathUtils.round(position.y).toFloat())
            backgroundSprites.setPosition(position)
        }
    }
}
