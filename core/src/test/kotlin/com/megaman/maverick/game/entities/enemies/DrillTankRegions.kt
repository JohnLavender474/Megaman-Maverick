package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.testTexture
import io.mockk.every

internal const val DRILL_SPIN_REGION_X = 0
internal const val DRILL_HOT_REGION_X = 100
internal const val SPARKS_REGION_X = 200
internal const val GRIT_REGION_X = 300
internal const val HOUSING_REGION_X = 400
internal const val TILE_A_REGION_X = 500
internal const val TILE_B_REGION_X = 600

/**
 * `DrillTankXT`, `DrillableBlock` and `CrackableBlock` cache their regions from the first atlas they read, for the whole
 * test run: each spec that spawns one calls this before the spawn.
 */
internal fun MegaServices.stubDrillTankRegions() {
    val texture = testTexture()
    val anyRegion = AtlasRegion(texture, 0, 0, 64, 64)
    val regions = mapOf(
        "DrillTankXT/drill_spin" to AtlasRegion(texture, DRILL_SPIN_REGION_X, 0, 41, 33),
        "DrillTankXT/drill_spin_hot" to AtlasRegion(texture, DRILL_HOT_REGION_X, 0, 41, 66),
        "DrillTankXT/grind_sparks" to AtlasRegion(texture, SPARKS_REGION_X, 0, 16, 240),
        "DrillTankXT/grit_puff" to AtlasRegion(texture, GRIT_REGION_X, 0, 16, 120),
        "DrillTankXT/drill_housing" to AtlasRegion(texture, HOUSING_REGION_X, 0, 7, 77),
        "DrillableBlock/a" to AtlasRegion(texture, TILE_A_REGION_X, 0, 16, 16),
        "DrillableBlock/b" to AtlasRegion(texture, TILE_B_REGION_X, 0, 16, 16),
        "CrackableBlock/crack_grow" to AtlasRegion(texture, 0, 0, 16, 80),
        "CrackableBlock/vibration_crack_grow" to AtlasRegion(texture, 0, 0, 16, 80)
    )
    val atlas = TestAtlas { name -> regions[name] ?: anyRegion }
    every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}
