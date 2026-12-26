package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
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
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.getCenter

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
        const val DRAW_PRIORITY_VALUE = -30
        private val regions = ObjectMap<String, TextureRegion>()

        /** The 4 pieces of the broken platform: one strip, picked by the spawn angle ([FallingPieceDef.WILY_PLATFORM_CHUNK]). */
        private const val CHUNK_REGION = "phase_3/mech/fx/platform_chunk"
        private val CHUNK_OFFSETS_X = floatArrayOf(-24f, -8f, 8f, 24f)
        private val CHUNK_SPEEDS_X = floatArrayOf(-4f, -1.5f, 1.5f, 4f)
        private val CHUNK_SPEEDS_Y = floatArrayOf(6f, 8f, 8f, 6f)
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
        FallingPiece.load(
            services = services,
            keys = arrayOf(CHUNK_REGION),
            asset = TextureAsset.WILY_FINAL_BOSS
        )
        super.init()
        addComponent(defineSpritesComponent())
    }

    /** The final boss's fist smashes the platform: it flies apart in 4 pieces and leaves the room. */
    fun breakApart() {
        GameLogger.debug(TAG, "breakApart()")
        val center = body.getCenter()
        for (i in 0 until CHUNK_OFFSETS_X.size) FallingPiece.spawn(
            def = FallingPieceDef.WILY_PLATFORM_CHUNK,
            key = CHUNK_REGION,
            position = GameObjectPools.fetch(Vector2::class).set(center.x + CHUNK_OFFSETS_X[i], center.y),
            velocity = GameObjectPools.fetch(Vector2::class).set(CHUNK_SPEEDS_X[i], CHUNK_SPEEDS_Y[i])
                .scl(ConstVals.PPM.toFloat()),
            angle = i * 90f
        )
        destroy()
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(
            textureRegion = regions[REGION],
            priority = DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRAW_PRIORITY_VALUE
            )
        )
        sprite.setSize(FRAME_WIDTH * ConstVals.GAME_PX_PER_NES_PX, FRAME_HEIGHT * ConstVals.GAME_PX_PER_NES_PX)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setPosition(body.getX(), body.getY()) }
        return component
    }
}
