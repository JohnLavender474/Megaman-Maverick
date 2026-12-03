package com.maverick.game.engine.drawables.pixels

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Disposable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.IntBuffer

enum class PixelBufferFormat { ALPHA, RGBA8888 }

class PixelBuffer(val width: Int, val height: Int, val format: PixelBufferFormat) : Disposable {

    val rgbaPixels: IntArray
        get() = rgbaStore ?: throw IllegalStateException("$format buffer has no RGBA pixels: use alphaPixels")
    val alphaPixels: ByteArray
        get() = alphaStore ?: throw IllegalStateException("$format buffer has no alpha pixels: use rgbaPixels")
    val region: TextureRegion
        get() = regionStore ?: throw IllegalStateException("Call upload() before the first draw of the buffer")

    private val rgbaStore = if (format == PixelBufferFormat.RGBA8888) IntArray(width * height) else null
    private val alphaStore = if (format == PixelBufferFormat.ALPHA) ByteArray(width * height) else null

    private var pixmap: Pixmap? = null
    private var texture: Texture? = null
    private var regionStore: TextureRegion? = null
    private var bytes: ByteBuffer? = null
    private var ints: IntBuffer? = null

    init {
        require(width > 0 && height > 0) { "A pixel buffer needs a size above 0: width=$width, height=$height" }
    }

    fun upload() {
        if (pixmap == null) create()
        when (format) {
            PixelBufferFormat.RGBA8888 -> {
                val ints = ints!!
                ints.clear()
                ints.put(rgbaStore!!)
            }
            PixelBufferFormat.ALPHA -> {
                val bytes = bytes!!
                bytes.clear()
                bytes.put(alphaStore!!)
                bytes.clear()
            }
        }
        texture!!.draw(pixmap!!, 0, 0)
    }

    override fun dispose() {
        texture?.dispose()
        pixmap?.dispose()
        texture = null
        pixmap = null
        regionStore = null
        bytes = null
        ints = null
    }

    private fun create() {
        val pixmapFormat = when (format) {
            PixelBufferFormat.ALPHA -> Pixmap.Format.Alpha
            PixelBufferFormat.RGBA8888 -> Pixmap.Format.RGBA8888
        }
        val pixmap = Pixmap(width, height, pixmapFormat)
        pixmap.blending = Pixmap.Blending.None
        val texture = Texture(pixmap)
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        val duplicate = pixmap.pixels.duplicate().order(ByteOrder.BIG_ENDIAN)
        bytes = duplicate
        ints = duplicate.asIntBuffer()
        this.pixmap = pixmap
        this.texture = texture
        regionStore = TextureRegion(texture)
    }
}
