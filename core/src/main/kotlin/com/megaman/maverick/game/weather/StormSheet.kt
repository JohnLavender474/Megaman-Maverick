package com.megaman.maverick.game.weather

/**
 * The baked sheets of the sandstorm in [com.megaman.maverick.game.assets.TextureAsset.STORM_SHEETS], in NES pixels. Each
 * sheet is in wind space: its columns grow against the wind. A sheet with more than one frame moves by its frames
 * between two steps of its dither, so that the dither stays in place while the dust moves.
 */
enum class StormSheet(val region: String, val width: Int, val height: Int, val frames: Int = 1) {
    VEIL_LOOP(region = "Veil/Loop", width = 512, height = 225, frames = 4),
    VEIL_IN(region = "Veil/In", width = 256, height = 225),
    VEIL_IN_DARK(region = "Veil/InDark", width = 256, height = 225),
    VEIL_OUT(region = "Veil/Out", width = 256, height = 225),
    VEIL_OUT_DARK(region = "Veil/OutDark", width = 256, height = 225),
    VEIL_DARK(region = "Veil/Dark", width = 8, height = 8),
    SUN_HALO(region = "Sun/Halo", width = 128, height = 64),
    SUN_SHINE(region = "Sun/Shine", width = 128, height = 64),
    FAR_STRIP(region = "Strips/Far", width = 256, height = 112),
    MID_STRIP(region = "Strips/Mid", width = 256, height = 112),
    NEAR_STRIP(region = "Strips/Near", width = 256, height = 112),
    GUST_STRIP(region = "Strips/Gust", width = 256, height = 112),
    GRIT_STRIP(region = "Strips/Grit", width = 256, height = 112),
    FLOOR_SAND(region = "Strips/SandSheet", width = 64, height = 8),
    FRONT_LOOP(region = "Front/Loop", width = 512, height = 224, frames = 4),
    FRONT_THIN(region = "Front/Thin", width = 512, height = 224, frames = 4),
    FRONT_BLOCK(region = "Front/Block", width = 512, height = 224, frames = 4),
    FRONT_IN(region = "Front/In", width = 256, height = 225),
    FRONT_OUT(region = "Front/Out", width = 256, height = 225),
    FRONT_LIP(region = "Front/Lip", width = 128, height = 9, frames = 4);

    fun regionOf(frame: Int) = if (frames == 1) region else region + frame
}
