package com.megaman.maverick.game.utils.extensions

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array

/** @param tag the class that needs the region, for the error message. */
fun TextureAtlas.requireRegion(name: String, tag: String, index: Int? = null): TextureAtlas.AtlasRegion =
    (if (index == null) findRegion(name) else findRegion(name, index))
        ?: throw IllegalStateException("$tag: no region $name ${index ?: ""} in the atlas; repack it")

/** Adds to [out] the [frames] cells of the region [name], which are side by side from its left edge. */
fun TextureAtlas.loadStrip(
    name: String,
    tag: String,
    frames: Int,
    width: Int,
    height: Int,
    out: Array<TextureRegion>,
    index: Int? = null
) {
    val strip = requireRegion(
        name = name,
        tag = tag,
        index = index
    )
    for (i in 0 until frames) out.add(TextureRegion(strip, i * width, 0, width, height))
}
