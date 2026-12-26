package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.extensions.loadStrip
import kotlin.math.abs

/**
 * The Wily ship's flight telegraph: a horizontal arrow along its path ([showLine]), or a "toward the viewer" sign for a
 * swoop ([showSwoop]). The line is pieces of [PIECE_WIDTH] game px on one step from its tail: a tail, shafts, then a
 * head, or a stop marker centered on the far end. Every piece plays the same frame, so the chevrons run across the
 * seams. The art points right; a line to the left flips each piece.
 */
class WilyFlightArrow(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "WilyFlightArrow"

        private const val ART_PX = 2
        private const val FRAMES = 8
        private const val FRAME_DUR = 0.08f

        private const val PIECE_ART_WIDTH = 16
        private const val PIECE_ART_HEIGHT = 24
        private const val PIECE_WIDTH = PIECE_ART_WIDTH * ART_PX
        private const val STOP_ART_SIZE = 32
        private const val SWOOP_ART_SIZE = 64

        /** Under every playground sprite (the ship's lowest is -1, in its swoop), over the tiles. */
        private const val PIECE_PRIORITY = -3
        private const val MARKER_PRIORITY = -2

        /** A full fly-by is 14 pieces (448 game px); one spare. */
        private const val MAX_PIECES = 15

        private val frames = ObjectMap<String, Array<TextureRegion>>()
    }

    private enum class Mode { OFF, LINE, SWOOP }

    private var mode = Mode.OFF
    private var tailX = 0f
    private var pieceCount = 0
    private var pointsLeft = false
    private var endsAtStop = false
    private val center = Vector2()
    private var time = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            fun load(key: String, width: Int, height: Int) {
                val out = Array<TextureRegion>()
                atlas.loadStrip(
                    name = "$TAG/$key",
                    tag = TAG,
                    frames = FRAMES,
                    width = width,
                    height = height,
                    out = out
                )
                frames.put(key, out)
            }
            load(
                key = "tail",
                width = PIECE_ART_WIDTH,
                height = PIECE_ART_HEIGHT
            )
            load(
                key = "shaft",
                width = PIECE_ART_WIDTH,
                height = PIECE_ART_HEIGHT
            )
            load(
                key = "head",
                width = PIECE_ART_WIDTH,
                height = PIECE_ART_HEIGHT
            )
            load(
                key = "stop",
                width = STOP_ART_SIZE,
                height = STOP_ART_SIZE
            )
            load(
                key = "swoop",
                width = SWOOP_ART_SIZE,
                height = SWOOP_ART_SIZE
            )
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> time = (time + delta) % (FRAMES * FRAME_DUR) }))
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        hide()
        time = 0f
    }

    /**
     * An arrow from [tailX] to [endX] (the head tip, or the stop center when [endsAtStop]) on the row [y] (game px).
     * The length is cut to whole pieces.
     */
    fun showLine(tailX: Float, endX: Float, y: Float, endsAtStop: Boolean) {
        mode = Mode.LINE
        this.tailX = tailX
        pointsLeft = endX < tailX
        pieceCount = (abs(endX - tailX) / PIECE_WIDTH).toInt().coerceAtMost(MAX_PIECES)
        this.endsAtStop = endsAtStop
        center.set(endX, y)
    }

    fun showSwoop(center: Vector2) {
        mode = Mode.SWOOP
        this.center.set(center)
    }

    fun hide() {
        mode = Mode.OFF
    }

    private fun frame(key: String) = frames[key][(time / FRAME_DUR).toInt() % FRAMES]

    private fun defineSpritesComponent(): SpritesComponent {
        val sprites = OrderedMap<Any, GameSprite>()
        val preProcessFuncs = OrderedMap<Any, UpdateFunction<GameSprite>>()

        for (i in 0 until MAX_PIECES) {
            val sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = PIECE_PRIORITY
            ))
            sprite.setSize(PIECE_WIDTH.toFloat(), (PIECE_ART_HEIGHT * ART_PX).toFloat())
            sprites.put(i, sprite)
            preProcessFuncs.put(i) { _, _ ->
                placePiece(
                    sprite = sprite,
                    index = i
                )
            }
        }

        val stopSprite = GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = MARKER_PRIORITY
        ))
        stopSprite.setSize((STOP_ART_SIZE * ART_PX).toFloat())
        sprites.put("stop", stopSprite)
        preProcessFuncs.put("stop") { _, _ ->
            stopSprite.hidden = mode != Mode.LINE || !endsAtStop
            if (!stopSprite.hidden) {
                stopSprite.setRegion(frame("stop"))
                stopSprite.setCenter(center.x, center.y)
            }
        }

        val swoopSprite = GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = MARKER_PRIORITY
        ))
        swoopSprite.setSize((SWOOP_ART_SIZE * ART_PX).toFloat())
        sprites.put("swoop", swoopSprite)
        preProcessFuncs.put("swoop") { _, _ ->
            swoopSprite.hidden = mode != Mode.SWOOP
            if (!swoopSprite.hidden) {
                swoopSprite.setRegion(frame("swoop"))
                swoopSprite.setCenter(center.x, center.y)
            }
        }

        return SpritesComponent(
            sprites = sprites,
            preProcessFuncs = preProcessFuncs
        )
    }

    private fun placePiece(sprite: GameSprite, index: Int) {
        sprite.hidden = mode != Mode.LINE || index >= pieceCount
        if (sprite.hidden) return

        val key = when {
            index == 0 -> "tail"
            index == pieceCount - 1 && !endsAtStop -> "head"
            else -> "shaft"
        }
        sprite.setRegion(frame(key))
        sprite.setFlip(pointsLeft, false)
        val left = if (pointsLeft) tailX - (index + 1) * PIECE_WIDTH else tailX + index * PIECE_WIDTH
        sprite.setPosition(left, center.y - sprite.height / 2f)
    }

    override fun getType() = EntityType.DECORATION
}
