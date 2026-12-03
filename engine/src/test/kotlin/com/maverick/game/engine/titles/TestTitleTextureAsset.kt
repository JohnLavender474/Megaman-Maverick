package com.maverick.game.engine.titles

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.maverick.game.engine.assets.ITextureAsset
import com.maverick.game.engine.assets.TEXTURE_ASSET_PREFIX

enum class TestTitleTextureAsset(src: String) : ITextureAsset {
    ITEMS_1("Items1.txt");

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}
