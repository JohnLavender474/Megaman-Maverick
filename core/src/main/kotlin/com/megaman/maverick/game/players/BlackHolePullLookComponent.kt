package com.megaman.maverick.game.players

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.drawables.sprites.SliceAxis
import com.maverick.game.engine.drawables.sprites.SlicedGameSprite
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The look of a black hole's pull on a player's sprite: the rows (or the columns, when the hole is more above or below)
 * slide toward the hole by whole NES pixels, most where they are level with it, with a small tug that flickers between
 * bands of slices. The strength eases in while a hole records a pull and eases out when none does.
 */
class BlackHolePullLookComponent(private val body: IBody) : IGameComponent {

    companion object {
        const val EASE_IN_TIME = 0.15f
        const val EASE_OUT_TIME = 0.3f
        const val MAX_SHIFT = 4
        const val SHIFT_FALLOFF = 2f
        const val TUG = 1
        const val TUG_STEPS_PER_SEC = 15f
        const val TUG_BAND = 2
    }

    var strength = 0f
        private set

    private val center = Vector2()
    private var recordedStrength = 0f
    private var recordedStep = Body.NO_STEP
    private var tugTime = 0f

    /** Keeps the strongest record of the body's current step; a record of an earlier step counts as none. */
    fun record(center: Vector2, strength: Float) {
        if (recordedStep != body.stepSerial) {
            recordedStep = body.stepSerial
            recordedStrength = 0f
        }
        if (strength <= recordedStrength) return
        recordedStrength = strength
        this.center.set(center)
    }

    fun update(delta: Float) {
        val target = if (recordedStep == body.stepSerial) recordedStrength else 0f
        strength = if (target > strength) min(target, strength + delta / EASE_IN_TIME)
        else max(target, strength - delta / EASE_OUT_TIME)
        tugTime = if (strength > 0f) tugTime + delta else 0f
    }

    /** Sets the slices of [sprite] from its drawn box, so call it after the sprite has its place for the frame. */
    fun layOutSlices(sprite: SlicedGameSprite) {
        sprite.sliceOffsets.clear()
        if (strength <= 0f) return
        val box = sprite.boundingRectangle
        val toHoleX = center.x - (box.x + box.width / 2f)
        val toHoleY = center.y - (box.y + box.height / 2f)
        val rows = abs(toHoleX) >= abs(toHoleY)
        val sign = Math.signum(if (rows) toHoleX else toHoleY)
        if (sign == 0f) return
        val holeAcross = if (rows) center.y else center.x
        val start = if (rows) box.y else box.x
        val count = MathUtils.ceil((if (rows) box.height else box.width) / NesPixelGrid.PIXEL)
        val tugStep = MathUtils.floor(tugTime * TUG_STEPS_PER_SEC)
        var moved = false
        sprite.sliceSize = NesPixelGrid.PIXEL
        sprite.sliceAxis = if (rows) SliceAxis.ROWS else SliceAxis.COLUMNS
        for (i in 0 until count) {
            val across = abs(start + (i + 0.5f) * NesPixelGrid.PIXEL - holeAcross)
            val weight = MathUtils.clamp(1f - across / (SHIFT_FALLOFF * ConstVals.PPM), 0f, 1f)
            var pixels = MathUtils.round(strength * weight * MAX_SHIFT)
            if (pixels > 0 && (i / TUG_BAND + tugStep) % 2 == 0) pixels += TUG
            moved = moved || pixels > 0
            sprite.sliceOffsets.add(sign * pixels * NesPixelGrid.PIXEL)
        }
        if (!moved) sprite.sliceOffsets.clear()
    }

    override fun reset() {
        strength = 0f
        recordedStrength = 0f
        recordedStep = Body.NO_STEP
        tugTime = 0f
    }
}
