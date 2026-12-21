package com.megaman.maverick.game

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.TextureData
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import org.objenesis.ObjenesisStd

const val TEST_TEXTURE_SIZE = 1024

/** Make it with Objenesis: each `Texture` constructor calls OpenGL, which the tests do not load. */
private class TestTexture : Texture(null as TextureData?) {
    override fun getWidth() = TEST_TEXTURE_SIZE
    override fun getHeight() = TEST_TEXTURE_SIZE
}

/**
 * A texture of 1024 x 1024 pixels, a new instance on each call. Not a MockK mock: each region made from it reads its
 * size, an entity init makes thousands of regions, and MockK keeps each call with its stack trace.
 */
fun testTexture(): Texture = ObjenesisStd().newInstance(TestTexture::class.java)

/** A real atlas, not a MockK mock (see [testTexture]): [find] answers both `findRegion` overloads. */
class TestAtlas(private val find: (String) -> AtlasRegion?) : TextureAtlas() {

    constructor(region: AtlasRegion?) : this({ region })

    override fun findRegion(name: String) = find(name)

    override fun findRegion(name: String, index: Int) = find(name)
}

/** An atlas that finds the same region of [width] x [height] pixels for every name. */
fun oneRegionAtlas(width: Int = 64, height: Int = 64) = TestAtlas(AtlasRegion(testTexture(), 0, 0, width, height))
