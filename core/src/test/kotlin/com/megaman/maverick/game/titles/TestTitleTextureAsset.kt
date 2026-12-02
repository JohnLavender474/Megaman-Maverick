package com.megaman.maverick.game.titles

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.megaman.maverick.game.assets.ITextureAsset
import com.megaman.maverick.game.assets.TEXTURE_ASSET_PREFIX

enum class TestTitleTextureAsset(src: String) : ITextureAsset {
    ITEMS_1("Items1.txt");

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}
