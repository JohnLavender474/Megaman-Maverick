package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.Disposable
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.drawables.pixels.PixelBuffer

class StormLayers : Disposable {

    companion object {
        const val TAG = "StormLayers"
    }

    private val veilBuffer = lazy { viewBuffer() }
    private val shineBuffer = lazy {
        PixelBuffer(StormLayerFill.SHINE_WIDTH, StormLayerFill.SHINE_HEIGHT)
    }
    private val frontBuffer = lazy { viewBuffer() }
    private val fillLazy = lazy { StormLayerFill() }

    val veil by veilBuffer
    val shine by shineBuffer
    val front by frontBuffer
    val fill by fillLazy

    var warmedUp = false
        private set

    fun warmUp() {
        if (warmedUp) return
        warmedUp = true
        val start = System.nanoTime()
        StormFillWarmUp.run(StormLayerFill())
        GameLogger.log(TAG, "warmUp(): ${(System.nanoTime() - start) / 1_000_000} ms")
    }

    private fun viewBuffer() = PixelBuffer(StormLayerFill.WIDTH, StormLayerFill.HEIGHT)

    override fun dispose() {
        if (veilBuffer.isInitialized()) veil.dispose()
        if (shineBuffer.isInitialized()) shine.dispose()
        if (frontBuffer.isInitialized()) front.dispose()
    }
}
