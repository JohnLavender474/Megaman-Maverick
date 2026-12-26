package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.utils.misc.NesPixelGrid

class BlackHoleShaftView(private val assets: AssetManager) {

    private class ShaftBeam(val variant: Int, val x: Float, val speed: Float)

    private class ShaftBook(val row: Int, val x: Float, val speed: Float, val start: Float, val framesPerSec: Float)

    companion object {
        const val BLACK_IN_TIME = 0.15f
        const val BLACK_OUT_TIME = 0.2f
        const val ENTER_TIME = 0.8f
        const val EXIT_TIME = 0.8f
        const val TUMBLE_STEP = 0.3f

        private const val VIEW_WIDTH = ConstVals.VIEW_WIDTH * ConstVals.PPM
        private const val VIEW_HEIGHT = ConstVals.VIEW_HEIGHT * ConstVals.PPM
        private const val DRIFT_CENTER = 7.5f
        private const val DRIFT_REACH = 0.5f
        private const val DRIFT_DEGREES_PER_SEC = 150f
        private const val OUT_OF_VIEW = 2f
        private const val PLAYER_GAP = 2.5f

        private const val BACK_SPEED = 4f
        private const val SHELF_SPEED = 18f
        private const val SHELF_WIDTH = 48f
        private const val BEAM_WIDTH = 16f
        private const val BEAM_VARIANTS = 3
        private const val BOOK_SIZE = 24f
        private const val BOOK_FRAMES = 4
        private const val BOOK_ROWS = 4
        private val BEAMS = gdxArrayOf(
            ShaftBeam(
                variant = 2,
                x = 60f,
                speed = 9f
            ),
            ShaftBeam(
                variant = 0,
                x = 84f,
                speed = 12f
            ),
            ShaftBeam(
                variant = 1,
                x = 150f,
                speed = 14f
            ),
            ShaftBeam(
                variant = 2,
                x = 168f,
                speed = 10f
            ),
            ShaftBeam(
                variant = 0,
                x = 190f,
                speed = 8f
            )
        )
        private val BOOKS = gdxArrayOf(
            ShaftBook(
                row = 0,
                x = 62f,
                speed = 6f,
                start = 0.1f,
                framesPerSec = 5f
            ),
            ShaftBook(
                row = 3,
                x = 152f,
                speed = 7f,
                start = 0.35f,
                framesPerSec = 6f
            ),
            ShaftBook(
                row = 1,
                x = 80f,
                speed = 9f,
                start = 0.55f,
                framesPerSec = 7f
            ),
            ShaftBook(
                row = 2,
                x = 172f,
                speed = 5f,
                start = 0.7f,
                framesPerSec = 4f
            ),
            ShaftBook(
                row = 3,
                x = 96f,
                speed = 11f,
                start = 0.85f,
                framesPerSec = 8f
            ),
            ShaftBook(
                row = 0,
                x = 134f,
                speed = 13f,
                start = 0.2f,
                framesPerSec = 9f
            )
        )

        fun isBlack(time: Float) = time < BLACK_IN_TIME || time >= BlackHoleFall.FALL_TIME - BLACK_OUT_TIME

        fun playerHeight(time: Float): Float {
            val drift = DRIFT_CENTER + DRIFT_REACH * MathUtils.sinDeg(time * DRIFT_DEGREES_PER_SEC)
            val exitStart = BlackHoleFall.FALL_TIME - BLACK_OUT_TIME - EXIT_TIME
            return when {
                time < ENTER_TIME ->
                    Interpolation.pow2Out.apply(ConstVals.VIEW_HEIGHT + OUT_OF_VIEW, drift, time / ENTER_TIME)
                time < exitStart -> drift
                else -> Interpolation.pow2In.apply(drift, -OUT_OF_VIEW, minOf((time - exitStart) / EXIT_TIME, 1f))
            }
        }

        fun playerDegrees(time: Float) = -90f * (MathUtils.floor(time / TUMBLE_STEP) % 4)
    }

    private lateinit var black: TextureRegion
    private lateinit var back: TextureRegion
    private lateinit var shelf: TextureRegion
    private val beams = Array<TextureRegion>()
    private val books = Array<TextureRegion>()
    private val playerSprite = GameSprite()
    private var loaded = false

    fun draw(drawer: Batch, fall: BlackHoleFall, players: MegaPlayers) {
        load()
        val time = fall.shaftTime
        if (isBlack(time)) {
            drawer.draw(black, 0f, 0f, VIEW_WIDTH, VIEW_HEIGHT)
            return
        }

        drawColumn(
            drawer = drawer,
            region = back,
            x = 0f,
            width = VIEW_WIDTH,
            offset = offsetOf(
                time = time,
                speed = BACK_SPEED
            )
        )
        for (i in 0 until BEAMS.size) {
            val beam = BEAMS[i]
            drawColumn(
                drawer = drawer,
                region = beams[beam.variant],
                x = beam.x * NesPixelGrid.PIXEL,
                width = BEAM_WIDTH * NesPixelGrid.PIXEL,
                offset = offsetOf(
                    time = time,
                    speed = beam.speed
                )
            )
        }
        val shelfOffset = offsetOf(
            time = time,
            speed = SHELF_SPEED
        )
        drawColumn(
            drawer = drawer,
            region = shelf,
            x = 0f,
            width = SHELF_WIDTH * NesPixelGrid.PIXEL,
            offset = shelfOffset
        )
        drawColumn(
            drawer = drawer,
            region = shelf,
            x = VIEW_WIDTH,
            width = -SHELF_WIDTH * NesPixelGrid.PIXEL,
            offset = shelfOffset
        )
        for (i in 0 until BOOKS.size) drawBook(
            drawer = drawer,
            book = BOOKS[i],
            time = time
        )
        players.forEach {
            drawPlayer(
                drawer = drawer,
                slot = it.slot,
                look = fall.lookOf(it),
                time = time
            )
        }
    }

    private fun offsetOf(time: Float, speed: Float) = NesPixelGrid.snap(time * speed * ConstVals.PPM) % VIEW_HEIGHT

    private fun drawColumn(drawer: Batch, region: TextureRegion, x: Float, width: Float, offset: Float) {
        drawer.draw(region, x, offset, width, VIEW_HEIGHT)
        drawer.draw(region, x, offset - VIEW_HEIGHT, width, VIEW_HEIGHT)
    }

    private fun drawBook(drawer: Batch, book: ShaftBook, time: Float) {
        val size = BOOK_SIZE * NesPixelGrid.PIXEL
        val path = VIEW_HEIGHT + size
        val y = NesPixelGrid.snap((book.start * path + time * book.speed * ConstVals.PPM) % path - size)
        val frame = MathUtils.floor(time * book.framesPerSec) % BOOK_FRAMES
        drawer.draw(books[book.row * BOOK_FRAMES + frame], book.x * NesPixelGrid.PIXEL, y, size, size)
    }

    private fun drawPlayer(drawer: Batch, slot: PlayerSlot, look: GameSprite?, time: Float) {
        if (look == null) return
        playerSprite.set(look)
        playerSprite.setAlpha(1f)
        playerSprite.setOriginCenter()
        playerSprite.rotation = playerDegrees(time)
        playerSprite.setCenter(
            NesPixelGrid.snap(VIEW_WIDTH / 2f + slot.index * PLAYER_GAP * ConstVals.PPM),
            NesPixelGrid.snap(playerHeight(time) * ConstVals.PPM)
        )
        playerSprite.draw(drawer)
    }

    private fun load() {
        if (loaded) return
        black = assets.getTextureRegion(
            atlas = TextureAsset.COLORS.source,
            region = ConstKeys.BLACK
        )
        val atlas = assets.getTextureAtlas(TextureAsset.BLACK_HOLE_LIBRARY.source)
        back = atlas.findRegion("Back")
        shelf = atlas.findRegion("Shelf")
        atlas.findRegion("Beam").splitAndFlatten(
            rows = 1,
            columns = BEAM_VARIANTS,
            out = beams
        )
        atlas.findRegion("Book").splitAndFlatten(
            rows = BOOK_ROWS,
            columns = BOOK_FRAMES,
            out = books
        )
        loaded = true
    }
}
