package com.megaman.maverick.game.players

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SliceAxis
import com.maverick.game.engine.drawables.sprites.SpriteSliceOffsets
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The look of a black hole's pull on a player's sprite: the rows (or the columns, when the hole is more above or below)
 * slide straight toward the hole, diagonally when it is off the axes, by whole NES pixels, most where they are level
 * with it, with a tug that flickers between bands of slices. Faint, shrinking copies of the sprite (its "soul") stream
 * from the player into the hole. The shift grows with the square of the strength and the tug and the stream with the
 * strength, so the look is mild at the edge of the pull and violent near the core. The strength eases in while a hole
 * records a pull and eases out when none does.
 */
class BlackHolePullLookComponent(private val body: IBody) : IGameComponent {

    companion object {
        const val EASE_IN_TIME = 0.15f
        const val EASE_OUT_TIME = 0.3f
        const val MAX_SHIFT = 16
        const val SHIFT_FALLOFF = 3f
        const val MAX_TUG = 4
        const val TUG_STEPS_PER_SEC = 15f
        const val TUG_BAND = 2
        const val SOUL_COPIES = 3
        const val SOUL_SLOW_CYCLE_TIME = 1f
        const val SOUL_FAST_CYCLE_TIME = 0.3f
        const val SOUL_REACH = 0.9f
        const val SOUL_END_SCALE = 0.4f
        const val SOUL_MAX_ALPHA = 0.55f
        private val SOUL_TINT = Color(0.7f, 0.9f, 1f, 1f)
    }

    var strength = 0f
        private set

    /** The player's main sprite as last drawn; a black hole that holds the player copies it into torn copies. */
    var drawnSprite: GameSprite? = null

    private val center = Vector2()
    private var recordedStrength = 0f
    private var recordedStep = Body.NO_STEP
    private var pullTime = 0f
    private var soulPhase = 0f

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
        pullTime = if (strength > 0f) pullTime + delta else 0f
        soulPhase = if (strength > 0f)
            (soulPhase + delta / MathUtils.lerp(SOUL_SLOW_CYCLE_TIME, SOUL_FAST_CYCLE_TIME, strength)) % 1f
        else 0f
    }

    /** Sets [slices] for a sprite drawn in [box], so pass the box after the sprite has its place for the frame. */
    fun layOutSlices(box: Rectangle, slices: SpriteSliceOffsets) {
        slices.offsets.clear()
        slices.acrossOffsets.clear()
        if (strength <= 0f) return
        val toHoleX = center.x - (box.x + box.width / 2f)
        val toHoleY = center.y - (box.y + box.height / 2f)
        val distance = Vector2.len(toHoleX, toHoleY)
        if (distance == 0f) return
        val rows = abs(toHoleX) >= abs(toHoleY)
        val alongShare = (if (rows) toHoleX else toHoleY) / distance
        val acrossShare = (if (rows) toHoleY else toHoleX) / distance
        val holeAcross = if (rows) center.y else center.x
        val start = if (rows) box.y else box.x
        val count = MathUtils.ceil((if (rows) box.height else box.width) / NesPixelGrid.PIXEL)
        val tugStep = MathUtils.floor(pullTime * TUG_STEPS_PER_SEC)
        var moved = false
        slices.sliceSize = NesPixelGrid.PIXEL
        slices.axis = if (rows) SliceAxis.ROWS else SliceAxis.COLUMNS
        for (i in 0 until count) {
            val fromHole = abs(start + (i + 0.5f) * NesPixelGrid.PIXEL - holeAcross)
            val weight = MathUtils.clamp(1f - fromHole / (SHIFT_FALLOFF * ConstVals.PPM), 0f, 1f)
            var pixels = MathUtils.round(strength * strength * weight * MAX_SHIFT)
            if (pixels > 0 && (i / TUG_BAND + tugStep) % 2 == 0) pixels += MathUtils.ceil(strength * MAX_TUG)
            val along = MathUtils.round(pixels * alongShare)
            val across = MathUtils.round(pixels * acrossShare)
            moved = moved || along != 0 || across != 0
            slices.offsets.add(along * NesPixelGrid.PIXEL)
            slices.acrossOffsets.add(across * NesPixelGrid.PIXEL)
        }
        if (!moved) {
            slices.offsets.clear()
            slices.acrossOffsets.clear()
        }
    }

    /**
     * Makes [copy] the [index]th of [SOUL_COPIES] soul copies of [player], so call it after the player sprite has its
     * place, flip and hide for the frame. Each copy loops, from every [SOUL_SLOW_CYCLE_TIME] at the edge of the pull
     * to every [SOUL_FAST_CYCLE_TIME] at full strength: it leaves the player and moves
     * [SOUL_REACH] of the way to the hole by whole NES pixels, shrinking to [SOUL_END_SCALE] and fading out.
     */
    fun placeSoulCopy(index: Int, player: GameSprite, copy: GameSprite) {
        copy.hidden = strength <= 0f || player.hidden
        if (copy.hidden) return
        val progress = (soulPhase + index.toFloat() / SOUL_COPIES) % 1f
        copy.set(player)
        val box = player.boundingRectangle
        val reach = progress * SOUL_REACH
        val stepX = MathUtils.round((center.x - (box.x + box.width / 2f)) * reach / NesPixelGrid.PIXEL)
        val stepY = MathUtils.round((center.y - (box.y + box.height / 2f)) * reach / NesPixelGrid.PIXEL)
        copy.translate(stepX * NesPixelGrid.PIXEL, stepY * NesPixelGrid.PIXEL)
        copy.setScale(1f - progress * (1f - SOUL_END_SCALE))
        copy.setColor(SOUL_TINT.r, SOUL_TINT.g, SOUL_TINT.b, strength * SOUL_MAX_ALPHA * (1f - progress))
    }

    override fun reset() {
        strength = 0f
        recordedStrength = 0f
        recordedStep = Body.NO_STEP
        pullTime = 0f
        soulPhase = 0f
    }
}
