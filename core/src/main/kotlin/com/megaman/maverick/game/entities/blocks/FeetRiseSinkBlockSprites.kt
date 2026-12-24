package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
import kotlin.math.min

/** The first middle piece has the animator; the other middle pieces copy its region. */
class FeetRiseSinkBlockSprites(private val atlas: TextureAtlas, private val body: Body, plateState: () -> String) {

    companion object {
        const val IDLE = "middle_idle"
        const val SINK = "middle_sink"
        const val RISE = "middle_rise"

        private const val LEFT = "left"
        private const val RIGHT = "right"
        private const val RAIL = "rail"
        private const val RAIL_STOP = "rail_stop"

        private const val SINK_FRAME_DUR = 0.15f
        private const val RISE_FRAME_DUR = 0.1f

        private const val CAP_WIDTH = 0.5f
        private const val RAIL_STOP_HEIGHT = 0.5f

        private const val PLATE_PRIORITY = 1
        private const val RAIL_PRIORITY = -1
    }

    val sprites = SpritesComponent()
    val animations = AnimationsComponent()

    private val left = region(LEFT)
    private val right = region(RIGHT)
    private val idle = region(IDLE)
    private val rail = region(RAIL)
    private val railStop = region(RAIL_STOP)

    private val plateSprites = OwnedArray {
        GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = PLATE_PRIORITY
            )
        )
    }
    private val railSprites = OwnedArray {
        GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = RAIL_PRIORITY
            )
        )
    }

    private val animator = Animator(
        keySupplier = { plateState() },
        animations = objectMapOf<String, IAnimation>(
            IDLE pairTo Animation(idle),
            SINK pairTo Animation(
                region = region(SINK),
                rows = 1,
                columns = 2,
                frameDuration = SINK_FRAME_DUR,
                loop = true
            ),
            RISE pairTo Animation(
                region = region(RISE),
                rows = 1,
                columns = 2,
                frameDuration = RISE_FRAME_DUR,
                loop = true
            )
        )
    )

    init {
        sprites.putPreProcess(0) { _, _ -> placePlate() }
    }

    fun show(plate: Boolean, rail: Boolean, minY: Float, maxY: Float) {
        plateSprites.clear()
        railSprites.clear()
        sprites.sprites.clear()
        animations.removeAnimator(AnimationsComponent.DEFAULT_KEY)
        if (plate) showPlate()
        // TODO: the rail gets the draw offset of the moving plate, so it can shift by 1 px while the plate moves, as
        //  the ripple of SinkingLog does (item 210a)
        if (rail) {
            showRail(x = body.getX(), minY = minY, maxY = maxY)
            showRail(x = body.getMaxX() - CAP_WIDTH * ConstVals.PPM, minY = minY, maxY = maxY)
        }
    }

    private fun showPlate() {
        val middles = MathUtils.round(body.getWidth() / ConstVals.PPM) - 1
        check(middles >= 0 && MathUtils.isEqual(body.getWidth(), (middles + 1f) * ConstVals.PPM)) {
            "The plate sprite of a ${FeetRiseSinkBlock.TAG} needs a width of whole tiles: width=${body.getWidth()}"
        }

        addPlateSprite(left)
        repeat(middles) { addPlateSprite(idle) }
        addPlateSprite(right)
        if (middles > 0) animations.putAnimator(
            sprite = plateSprites[1],
            animator = animator
        )
    }

    private fun addPlateSprite(region: TextureRegion) {
        val sprite = plateSprites.add()
        sprite.setRegion(region)
        sprites.putSprite(
            key = sprites.sprites.size,
            sprite = sprite
        )
    }

    private fun placePlate() {
        var x = body.getX()
        for (i in 0 until plateSprites.size) {
            val isCap = i == 0 || i == plateSprites.size - 1
            if (!isCap && i > 1) plateSprites[i].setRegion(plateSprites[1])
            val width = (if (isCap) CAP_WIDTH else 1f) * ConstVals.PPM
            plateSprites[i].setBounds(x, body.getY(), width, body.getHeight())
            x += width
        }
    }

    private fun showRail(x: Float, minY: Float, maxY: Float) {
        val stop = RAIL_STOP_HEIGHT * ConstVals.PPM
        check(maxY - minY >= 2f * stop) {
            "The rail of a ${FeetRiseSinkBlock.TAG} needs a height of ${2f * stop} px or more: height=${maxY - minY}"
        }

        addRailSprite(region = railStop, x = x, top = maxY, height = stop).flip(false, true)
        var top = maxY - stop
        while (top - minY - stop > MathUtils.FLOAT_ROUNDING_ERROR) {
            val height = min(ConstVals.PPM.toFloat(), top - minY - stop)
            addRailSprite(region = rail, x = x, top = top, height = height)
            top -= height
        }
        addRailSprite(region = railStop, x = x, top = minY + stop, height = stop)
    }

    private fun addRailSprite(region: TextureRegion, x: Float, top: Float, height: Float): GameSprite {
        val sprite = railSprites.add()
        sprite.setRegion(region, 0, 0, region.regionWidth, MathUtils.round(height))
        sprite.setBounds(x, top - height, CAP_WIDTH * ConstVals.PPM, height)
        sprites.putSprite(
            key = sprites.sprites.size,
            sprite = sprite
        )
        return sprite
    }

    private fun region(name: String): TextureRegion = atlas.findRegion("${FeetRiseSinkBlock.TAG}/$name")
        ?: throw IllegalStateException("Missing region ${FeetRiseSinkBlock.TAG}/$name")
}
