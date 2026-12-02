package com.megaman.maverick.game.assets

import com.badlogic.gdx.graphics.g2d.TextureAtlas

const val TEXTURE_ASSET_PREFIX = "sprites/sprite_sheets/"

enum class TextureAsset(src: String) : ITextureAsset {
    COLORS("Colors.txt"),
    ENEMIES_1("Enemies1.txt"),
    ENEMIES_2("Enemies2.txt"),
    SPECIALS_1("Specials1.txt"),
    PROJECTILES_1("Projectiles1.txt"),
    DECORATIONS_1("Decorations1.txt"),
    ENVIRONS_1("Environs1.txt"),
    EXPLOSIONS_1("Explosions1.txt"),
    UI_1("Ui1.txt"),
    LEVEL_PAUSE_SCREEN_V2("LevelPauseScreenV2.txt"),
    MEGAMAN_BUSTER("Megaman_v3.txt"),
    MEGAMAN_X("MegamanX.txt"),
    GATES("Gates.txt"),
    PLATFORMS_1("Platforms1.txt"),
    BOSSES_3("Bosses3.txt"),
    BITS("Bits.txt"),
    SMB3_POINTS("SMB3_Points.txt"),
    SMB3_EFFECTS("SMB3_Effects.txt");

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}
