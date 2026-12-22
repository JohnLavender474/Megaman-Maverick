package com.megaman.maverick.game.weather

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.drawables.pixels.PixelBuffer
import com.megaman.maverick.game.assets.TextureAsset
import java.util.concurrent.ExecutorService

class StormLayers(private val fillExecutor: ExecutorService = StormFillAhead.daemonExecutor()) : Disposable {

    companion object {
        const val TAG = "StormLayers"
    }

    private val veilBuffer = lazy { viewBuffer() }
    private val shineBuffer = lazy {
        PixelBuffer(StormLayerFill.SHINE_WIDTH, StormLayerFill.SHINE_HEIGHT)
    }
    private val backStripsBuffer = lazy { viewBuffer() }
    private val frontBuffer = lazy { viewBuffer() }
    private val frontStripsBuffer = lazy { viewBuffer() }
    private val fillAheadLazy = lazy {
        val inlinePixels = StormLayerPixels(
            veil = veil.rgbaPixels,
            shine = shine.rgbaPixels,
            backStrips = backStrips.rgbaPixels,
            front = front.rgbaPixels,
            frontStrips = frontStrips.rgbaPixels
        )
        StormFillAhead(
            executor = fillExecutor,
            inlinePixels = inlinePixels
        )
    }

    val veil by veilBuffer
    val shine by shineBuffer
    val backStrips by backStripsBuffer
    val front by frontBuffer
    val frontStrips by frontStripsBuffer
    val fillAhead by fillAheadLazy

    var warmedUp = false
        private set

    private var loadedStripArt: StormStripArt? = null

    fun stripArt(assets: AssetManager): StormStripArt {
        val loaded = loadedStripArt
        if (loaded != null) return loaded
        val art = StormStripArt.fromAtlas(assets.getTextureAtlas(TextureAsset.SANDSTORM.source))
        loadedStripArt = art
        return art
    }

    /** Level loading runs on the render thread. The first upload creates each buffer's pixmap and texture. */
    fun warmUp() {
        if (warmedUp) return
        val start = System.nanoTime()
        StormFillWarmUp.run(StormLayerFill())
        veil.upload()
        shine.upload()
        backStrips.upload()
        front.upload()
        frontStrips.upload()
        fillAheadLazy.value
        warmedUp = true
        GameLogger.log(TAG, "warmUp(): ${(System.nanoTime() - start) / 1_000_000} ms")
    }

    fun resetFillAhead(map: StormRoomMap) {
        if (fillAheadLazy.isInitialized()) fillAhead.reset(map)
    }

    fun awaitFill() {
        if (fillAheadLazy.isInitialized()) fillAhead.awaitFill()
    }

    /** The wrap fills the edge that a picture leaves open when the zone draws it at the view it was filled for. */
    private fun viewBuffer() = PixelBuffer(
        width = StormLayerFill.WIDTH,
        height = StormLayerFill.HEIGHT,
        wrap = Texture.TextureWrap.MirroredRepeat
    )

    override fun dispose() {
        if (fillAheadLazy.isInitialized()) fillAhead.dispose()
        if (veilBuffer.isInitialized()) veil.dispose()
        if (shineBuffer.isInitialized()) shine.dispose()
        if (backStripsBuffer.isInitialized()) backStrips.dispose()
        if (frontBuffer.isInitialized()) front.dispose()
        if (frontStripsBuffer.isInitialized()) frontStrips.dispose()
    }
}
