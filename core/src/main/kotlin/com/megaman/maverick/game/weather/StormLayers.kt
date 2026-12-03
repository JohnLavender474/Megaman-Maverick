package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.Disposable
import com.maverick.game.engine.drawables.pixels.PixelBuffer
import com.maverick.game.engine.drawables.pixels.PixelBufferFormat

class StormLayers : Disposable {

    private val veilBuffer = lazy { viewBuffer() }
    private val shineBuffer = lazy {
        PixelBuffer(StormLayerFill.SHINE_WIDTH, StormLayerFill.SHINE_HEIGHT, PixelBufferFormat.RGBA8888)
    }
    private val frontBuffer = lazy { viewBuffer() }
    private val fillLazy = lazy { StormLayerFill() }

    val veil by veilBuffer
    val shine by shineBuffer
    val front by frontBuffer
    val fill by fillLazy

    private fun viewBuffer() = PixelBuffer(StormLayerFill.WIDTH, StormLayerFill.HEIGHT, PixelBufferFormat.RGBA8888)

    override fun dispose() {
        if (veilBuffer.isInitialized()) veil.dispose()
        if (shineBuffer.isInitialized()) shine.dispose()
        if (frontBuffer.isInitialized()) front.dispose()
    }
}
