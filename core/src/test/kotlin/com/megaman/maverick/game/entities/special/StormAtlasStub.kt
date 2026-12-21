package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.oneRegionAtlas
import io.mockk.every

internal fun stubStormAtlas(services: MegaServices) {
    val atlas = oneRegionAtlas(96, 96)
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}
