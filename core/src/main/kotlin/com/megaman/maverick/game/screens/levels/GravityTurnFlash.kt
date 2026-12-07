package com.megaman.maverick.game.screens.levels

import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.camera.CameraRotation.Part
import com.maverick.game.engine.common.objects.InsertionOrderPriorityQueue
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sorting.IComparableDrawable
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.ConstVals
import kotlin.math.floor
import kotlin.math.sqrt

class GravityTurnFlash(private val rotation: CameraRotation, region: TextureRegion) {

    companion object {
        const val FLASH_PRIORITY = 100
        const val ABOVE_FLASH_PRIORITY = FLASH_PRIORITY + 1
        private const val ALPHA_STEPS = 10
    }

    val alpha: Float
        get() {
            val time = rotation.partTime
            return when (rotation.part) {
                null -> 0f
                Part.HOLD_BEFORE -> stepped((time - ConstVals.GRAVITY_TURN_DELAY) / ConstVals.GRAVITY_TURN_FADE_IN)
                Part.TURN -> 1f
                Part.HOLD_AFTER -> 1f - stepped(time / ConstVals.GRAVITY_TURN_FADE_OUT)
            }
        }

    private val sprite = GameSprite(region, DrawingPriority(DrawingSection.FOREGROUND, FLASH_PRIORITY))

    fun addTo(queue: InsertionOrderPriorityQueue<IComparableDrawable<Batch>>, camera: Camera) {
        val alpha = alpha
        if (alpha <= 0f) return
        val width = camera.viewportWidth
        val height = camera.viewportHeight
        val size = sqrt(width * width + height * height)
        sprite.setSize(size, size)
        sprite.setCenter(camera.position.x, camera.position.y)
        sprite.setAlpha(alpha)
        queue.add(sprite)
    }

    private fun stepped(ratio: Float) = floor(ratio.coerceIn(0f, 1f) * ALPHA_STEPS) / ALPHA_STEPS
}
