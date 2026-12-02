package com.megaman.lostmemories.assets

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.megaman.maverick.game.assets.ITextureAsset
import com.megaman.maverick.game.assets.TEXTURE_ASSET_PREFIX

enum class LostMemoriesTextureAsset(src: String) : ITextureAsset {
    HAZARDS_1("Hazards1.txt"),
    ITEMS_1("Items1.txt"),
    DISTRIBUTOR_MAN("DistributorMan.txt"),
    BLUNT_MAN("BluntMan.txt");

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}
