package com.maverick.game.engine.screens.levels

import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.assets.TextureAsset

object PlayerBeamValues {

    // TODO: every character beams with the Mega Buster beam art until each has its own beam art (item 081)
    val NO_WEAPONS_BEAM_ATLAS = TextureAsset.MEGAMAN_BUSTER

    const val SPRITE_SIZE = 3f

    fun spritePriority(out: DrawingPriority): DrawingPriority {
        out.section = DrawingSection.PLAYGROUND
        out.value = 1
        return out
    }
}
