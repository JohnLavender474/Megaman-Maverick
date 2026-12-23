package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Bubbles that each rise, sway and pop on their own. They fill a field a little wider than the view, which wraps around
 * the background camera, so that few bubbles cover a room of any width. The field is as high as the map object, and
 * the number of bubbles grows with that height, so that the density is the same for each height.
 */
class OceanBubbles(game: MegamanMaverickGame, it: RectangleMapObject) : Background(
    game = game,
    key = TAG,
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_15.source, TAG),
    modelWidth = CELL_SIZE.toFloat(),
    modelHeight = CELL_SIZE.toFloat(),
    rows = 1,
    columns = bubbleCount(it.rectangle.height),
    priority = DrawingPriority(DrawingSection.BACKGROUND, 6),
    parallaxX = PARALLAX_X,
    parallaxY = PARALLAX_Y,
    initPos = Vector2(it.rectangle.x, 0f)
) {

    companion object {
        const val TAG = "OceanBubbles"

        private const val CELL_SIZE = 16
        private const val BUBBLES_PER_ROW = 130f / 27f
        private const val FIELD_WIDTH = (ConstVals.VIEW_WIDTH + 2f) * ConstVals.PPM

        private const val PARALLAX_X = 10f / 16f
        private const val PARALLAX_Y = 1f

        private const val MIN_RISE = 4f
        private const val MAX_RISE = 14f

        private const val RISE_FRAMES = 4
        private const val RISE_FRAME_DUR = 0.15f
        private const val POP_FRAMES = 2
        private const val POP_FRAME_DUR = 0.1f

        private fun bubbleCount(fieldHeight: Float) = (BUBBLES_PER_ROW * fieldHeight / ConstVals.PPM).roundToInt()
    }

    /** In the order of the texture rows. [speed] is in tiles per second, [sway] in pixels, [share] is out of 1. */
    private enum class BubbleSize(val speed: Float, val sway: Float, val swayDur: Float, val share: Float) {
        LARGE(2.2f, 5f, 1.9f, 0.08f),
        MEDIUM(1.8f, 4f, 1.6f, 0.17f),
        SMALL(1.4f, 3f, 1.3f, 0.3f),
        DOT(1.2f, 2f, 1.1f, 0.45f)
    }

    private class Bubble(val size: BubbleSize) {
        var x = 0f
        var y = 0f
        var popY = 0f
        var speed = 0f
        var time = 0f
        var popTime = 0f
    }

    private val random = game.services.random
    private val bottom = it.rectangle.y
    private val top = it.rectangle.y + it.rectangle.height

    private val frames: Array<Array<TextureRegion>> =
        game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_15.source, TAG).split(CELL_SIZE, CELL_SIZE)

    private val bubbles = Array(backgroundSprites.columns) { index ->
        Bubble(sizeAt((index + 0.5f) / backgroundSprites.columns)).also { bubble ->
            start(bubble)
            bubble.y = random.nextFloat(bubble.y, bubble.popY)
        }
    }

    init {
        placeAll()
    }

    private fun sizeAt(ratio: Float): BubbleSize {
        var end = 0f
        return BubbleSize.entries.firstOrNull { size ->
            end += size.share
            ratio < end
        } ?: BubbleSize.DOT
    }

    private fun start(bubble: Bubble) {
        bubble.x = random.nextFloat(0f, FIELD_WIDTH)
        bubble.y = random.nextFloat(bottom, top - MIN_RISE * ConstVals.PPM)
        bubble.popY = min(top, bubble.y + random.nextFloat(MIN_RISE, MAX_RISE) * ConstVals.PPM)
        bubble.speed = bubble.size.speed * random.nextFloat(0.8f, 1.2f) * ConstVals.PPM
        bubble.time = random.nextFloat(0f, bubble.size.swayDur)
        bubble.popTime = 0f
    }

    override fun update(delta: Float) {
        super.update(delta)
        bubbles.forEach { bubble -> rise(bubble, delta) }
        placeAll()
    }

    private fun placeAll() {
        val left = viewport.camera.position.x - FIELD_WIDTH / 2f
        bubbles.forEachIndexed { index, bubble -> place(bubble, index, left) }
    }

    private fun rise(bubble: Bubble, delta: Float) {
        bubble.time += delta
        if (bubble.y < bubble.popY) {
            bubble.y += bubble.speed * delta
            return
        }
        bubble.popTime += delta
        if (bubble.popTime >= POP_FRAMES * POP_FRAME_DUR) start(bubble)
    }

    private fun place(bubble: Bubble, index: Int, left: Float) {
        val size = bubble.size
        val column = when {
            bubble.y < bubble.popY -> (bubble.time / RISE_FRAME_DUR).toInt() % RISE_FRAMES
            else -> RISE_FRAMES + min(POP_FRAMES - 1, (bubble.popTime / POP_FRAME_DUR).toInt())
        }
        val sway = size.sway * MathUtils.sin(MathUtils.PI2 * bubble.time / size.swayDur)
        var x = left + (bubble.x - left).mod(FIELD_WIDTH) + sway
        var y = bubble.y
        if (game.isPixelPerfect()) {
            x = MathUtils.round(x).toFloat()
            y = MathUtils.round(y).toFloat()
        }
        val sprite = backgroundSprites[index, 0]!!
        sprite.setRegion(frames[size.ordinal][column])
        sprite.setPosition(x, y)
    }
}
