package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.MegaServices
import io.mockk.every
import io.mockk.mockk

internal fun stubStormAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 1024
    every { texture.height } returns 1024
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 96, 96)
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}
