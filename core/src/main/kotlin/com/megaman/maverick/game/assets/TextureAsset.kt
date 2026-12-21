package com.megaman.maverick.game.assets

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.utils.Array

const val TEXTURE_ASSET_PREFIX = "sprites/sprite_sheets/"

enum class TextureAsset(src: String) : IAsset {
    COLORS("Colors.txt"),
    ENEMIES_1("Enemies1.txt"),
    ENEMIES_2("Enemies2.txt"),
    SPECIALS_1("Specials1.txt"),
    HAZARDS_1("Hazards1.txt"),
    HAZARDS_2("Hazards2.txt"),
    PROJECTILES_1("Projectiles1.txt"),
    PROJECTILES_2("Projectiles2.txt"),
    MEGAMAN_CHARGED_SHOT("MegamanChargedShot.txt"),
    ITEMS_1("Items1.txt"),
    DECORATIONS_1("Decorations1.txt"),
    DECORATIONS_2("Decorations2.txt"),
    ENVIRONS_1("Environs1.txt"),
    EXPLOSIONS_1("Explosions1.txt"),
    BACKGROUNDS_1("Backgrounds1.txt"),
    BACKGROUNDS_2("Backgrounds2.txt"),
    BACKGROUNDS_3("Backgrounds3.txt"),
    BACKGROUNDS_4("Backgrounds4.txt"),
    BACKGROUNDS_5("Backgrounds5.txt"),
    BACKGROUNDS_6("Backgrounds6.txt"),
    BACKGROUNDS_7("Backgrounds7.txt"),
    BACKGROUNDS_8("Backgrounds8.txt"),
    BACKGROUNDS_9("Backgrounds9.txt"),
    BACKGROUNDS_10("Backgrounds10.txt"),
    BACKGROUNDS_11("Backgrounds11.txt"),
    BACKGROUNDS_12("Backgrounds12.txt"),
    BACKGROUNDS_13("Backgrounds13.txt"),
    BACKGROUNDS_14("Backgrounds14.txt"),
    UI_1("Ui1.txt"),
    UI_2("Ui2.txt"),
    TITLE_LETTERS("TitleLetters.txt"),
    FACES_1("Faces1.txt"),
    LEVEL_SELECT_SCREEN("LevelSelectScreen.txt"),
    LEVEL_SELECT_SCREEN_V2("LevelSelectScreenV2.txt"),
    LEVEL_SELECT_SCREEN_V3("LevelSelectScreenV3.txt"),
    LEVEL_PAUSE_SCREEN("LevelPauseScreen.txt"),
    LEVEL_PAUSE_SCREEN_V2("LevelPauseScreenV2.txt"),
    WEAPON_GET("WeaponGet.txt"),
    MEGAMAN_BUSTER("Megaman_v3.txt"),
    MEGAMAN_X("MegamanX.txt"),
    PROTOMAN("Protoman_v2.txt"),
    MEGAMAN_ICE_CUBE("Megaman_v3_ICE.txt"),
    MEGAMAN_MOON_SCYTHE("Megaman_v3_MOON.txt"),
    MEGAMAN_MAGMA_WAVE("Megaman_v3_FIRE.txt"),
    MEGAMAN_PRECIOUS_GUARD("Megaman_v3_PRECIOUS.txt"),
    MEGAMAN_AXE_THROW("Megaman_v3_AXE.txt"),
    MEGAMAN_NEEDLE_SPIN("Megaman_v3_NEEDLE.txt"),
    MEGAMAN_RATTY_CLAWS("Megaman_v3_RAT.txt"),
    MEGAMAN_REACTOR_SHOT("Megaman_v3_REACTOR.txt"),
    MEGAMAN_RUSH_JETPACK("Megaman_v3_RUSH_JET.txt"),
    MEGAMAN_SQUINT("MegamanSquint.txt"),
    SANDSTORM("Sandstorm.txt"),
    MEGAMAN_TRAIL_SPRITE("MegamanTrailSprite.txt"),
    MEGAMAN_TRAIL_SPRITE_V2("MegamanTrailSprite_v2.txt"),
    GATES("Gates.txt"),
    PLATFORMS_1("Platforms1.txt"),
    BOSSES_1("Bosses1.txt"),
    BOSSES_2("Bosses2.txt"),
    BOSSES_3("Bosses3.txt"),
    BOSSES_4("Bosses4.txt"),
    INTRO_BOSS_DEFEAT("IntroBossDefeat.txt"),
    MECHA_DRAGON("MechaDragon.txt"),
    MECHA_DRAGON_2("MechaDragon2.txt"),
    TIMBER_WALKER("TimberWalker.txt"),
    WILY_FINAL_BOSS("WilyFinalBoss.txt"),
    TIMBER_WOMAN("TimberWoman.txt"),
    RODENT_MAN("RodentMan.txt"),
    GUTS_TANK("GutsTank.txt"),
    WINTRY_MAN("WintryMan.txt"),
    DISTRIBUTOR_MAN("DistributorMan.txt"),
    ROASTER_MAN("RoasterMan.txt"),
    MISTER_MAN("MisterMan.txt"),
    BLUNT_MAN("BluntMan.txt"),
    NUKE_MAN("NukeMan.txt"),
    FREEZER_MAN("FreezerMan.txt"),
    PRECIOUS_MAN("PreciousMan.txt"),
    MICROWAVE_MAN("MicrowaveMan.txt"),
    REACTOR_MONKEY("ReactorMonkey.txt"),
    REACTOR_MONKEY_2("ReactorMonkey2.txt"),
    REACTOR_MONKEY_3("ReactorMonkey3.txt"),
    TUBE_BEAMER_V2("TubeBeamerV2.txt"),
    TEST("Test.txt"),
    BITS("Bits.txt"),
    SMB3_ENEMIES("SMB3_Enemies.txt"),
    SMB3_POINTS("SMB3_Points.txt"),
    SMB3_EFFECTS("SMB3_Effects.txt"),
    SMB3_BLOCKS("SMB3_Blocks.txt"),
    SMB3_ITEMS("SMB3_Items.txt"),
    SMB3_SPECIALS("SMB3_Specials.txt");

    companion object {
        fun valuesAsIAssetArray(): Array<IAsset> {
            val assets = Array<IAsset>()
            TextureAsset.entries.forEach { assets.add(it) }
            return assets
        }
    }

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}
