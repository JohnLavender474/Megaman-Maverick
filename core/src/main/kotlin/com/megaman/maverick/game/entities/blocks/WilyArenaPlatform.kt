package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset

/**
 * A mid-air platform of the Wily final boss arena: a block that draws its own platform art (cut from the Wily Stage 3
 * tiles), so that the fight can take it out of the room. Its spawner brings it back after a level reset.
 */
class WilyArenaPlatform(services: MegaServices) : Block(services), ISpritesEntity {

    companion object {
        const val TAG = "WilyArenaPlatform"
        private const val REGION = "phase_3/mech/fx/platform"
        private const val FRAME_WIDTH = 32
        private const val FRAME_HEIGHT = 16

        /** Under every other playground sprite, as the tiles that it replaces (they draw before the playground). */
        private const val DRAW_PRIORITY_VALUE = -30
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) regions.put(
            REGION,
            services.assets.getTextureRegion(
                atlas = TextureAsset.WILY_FINAL_BOSS.source,
                region = REGION
            )
        )
        super.init()
        addComponent(defineSpritesComponent())
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(
            textureRegion = regions[REGION],
            priority = DrawingPriority(DrawingSection.PLAYGROUND, DRAW_PRIORITY_VALUE)
        )
        sprite.setSize(FRAME_WIDTH * ConstVals.GAME_PX_PER_NES_PX, FRAME_HEIGHT * ConstVals.GAME_PX_PER_NES_PX)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setPosition(body.getX(), body.getY()) }
        return component
    }
}
