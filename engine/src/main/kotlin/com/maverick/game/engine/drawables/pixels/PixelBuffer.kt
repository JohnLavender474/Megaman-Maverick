package com.maverick.game.engine.drawables.pixels

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Disposable
import java.nio.ByteOrder
import java.nio.IntBuffer

class PixelBuffer(
    val width: Int,
    val height: Int,
    private val wrap: Texture.TextureWrap = Texture.TextureWrap.ClampToEdge
) : Disposable {

    val rgbaPixels = IntArray(width * height)
    val region: TextureRegion
        get() = regionStore ?: throw IllegalStateException("Call upload() before the first draw of the buffer")

    private var pixmap: Pixmap? = null
    private var texture: Texture? = null
    private var regionStore: TextureRegion? = null
    private var ints: IntBuffer? = null

    init {
        require(width > 0 && height > 0) { "A pixel buffer needs a size above 0: width=$width, height=$height" }
    }

    fun upload(source: IntArray = rgbaPixels) {
        require(source.size == width * height) { "The buffer needs ${width * height} pixels, not ${source.size}" }
        if (pixmap == null) create()
        val ints = ints!!
        ints.clear()
        ints.put(source)
        texture!!.draw(pixmap!!, 0, 0)
    }

    override fun dispose() {
        texture?.dispose()
        pixmap?.dispose()
        texture = null
        pixmap = null
        regionStore = null
        ints = null
    }

    private fun create() {
        val pixmap = Pixmap(width, height, Pixmap.Format.RGBA8888)
        pixmap.blending = Pixmap.Blending.None
        val texture = Texture(pixmap)
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        texture.setWrap(wrap, wrap)
        ints = pixmap.pixels.duplicate().order(ByteOrder.BIG_ENDIAN).asIntBuffer()
        this.pixmap = pixmap
        this.texture = texture
        regionStore = TextureRegion(texture)
    }
}
