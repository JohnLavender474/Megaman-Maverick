package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.Mud
import kotlin.math.round

/**
 * One play of a mud effect of the `Gator` at a fixed place, drawn over the mud at [Mud.SURFACE_DECOR_PRIORITY]. The
 * spawn position is the bottom-left corner of the sprite. A strip with [Kind.waveRows] of 4 or 8 has one row for each
 * wave frame of `Mud` (rows 5 to 8 face right), and one column for each frame; it is never flipped, and it is cut at
 * the terrain blocks. Every other strip has one row for each frame and flips with [ConstKeys.FACING].
 */
class GatorMudEffect(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    enum class Kind(
        val key: String,
        val width: Int,
        val height: Int,
        val durations: FloatArray,
        val waveRows: Int,
        val snapped: Boolean
    ) {
        BITE_BURST("bite_burst", 32, 32, floatArrayOf(0.05f, 0.05f, 0.1f, 0.1f), 1, false),
        BITE_SURGE("bite_surge", 32, 32, floatArrayOf(0.075f, 0.075f, 0.075f, 0.075f), 8, true),
        DIVE_SPLASH("dive_splash", 64, 32, floatArrayOf(0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f), 8, true),
        DIVE_GUST("dive_gust", 80, 32, floatArrayOf(0.1f, 0.1f, 0.1f, 0.1f), 1, false),
        SWIM_WAKE("swim_wake", 32, 16, floatArrayOf(0.15f, 0.15f, 0.15f, 0.15f), 4, true),
        SUBMERGE_BUBBLES("body_to_surface_bubbles", 64, 32, floatArrayOf(0.1f, 0.1f, 0.1f, 0.1f, 0.1f), 1, false)
    }

    companion object {
        const val TAG = "GatorMudEffect"
        private const val ATLAS_PREFIX = "Gator"
        private const val ART_PIXEL = 2f

        private val frames = ObjectMap<Kind, Array<TextureRegion>>()
    }

    private val sprite = ClippedSprite()
    private lateinit var kind: Kind
    private var facingRight = false
    private var elapsed = 0f
    private var stage = 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            for (kind in Kind.entries) {
                val region = atlas.findRegion("$ATLAS_PREFIX/${kind.key}")
                val stages = kind.durations.size
                val split = if (kind.waveRows == 1) region.splitAndFlatten(stages, 1, Array())
                else region.splitAndFlatten(kind.waveRows, stages, Array())
                frames.put(kind, split)
            }
        }
        super.init()
        sprite.priority.section = DrawingSection.PLAYGROUND
        sprite.priority.value = Mud.SURFACE_DECOR_PRIORITY
        addComponent(SpritesComponent(sprite))
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        kind = spawnProps.get(ConstKeys.TYPE, Kind::class)!!
        facingRight = spawnProps.get(ConstKeys.FACING, Facing::class)!! == Facing.RIGHT
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!

        elapsed = 0f
        stage = 0

        sprite.unclip()
        sprite.setRegion(currentFrame())
        sprite.setSize(kind.width * ART_PIXEL, kind.height * ART_PIXEL)
        val x = if (kind.snapped) round(position.x / ConstVals.PPM) * ConstVals.PPM else position.x
        sprite.setPosition(x, position.y)
        if (kind.waveRows == 1) sprite.setFlip(facingRight, false)
        else {
            sprite.setFlip(false, false)
            sprite.clipAtTerrain()
        }
    }

    private fun update(delta: Float) {
        elapsed += delta
        while (stage < kind.durations.size && elapsed >= kind.durations[stage]) {
            elapsed -= kind.durations[stage]
            stage++
        }
        if (stage >= kind.durations.size) {
            destroy()
            return
        }
        sprite.setRegion(currentFrame())
        if (kind.waveRows == 1) sprite.setFlip(facingRight, false)
    }

    private fun currentFrame(): TextureRegion {
        val split = frames[kind]
        if (kind.waveRows == 1) return split[stage]
        val row = Mud.waveFrame + if (facingRight && kind.waveRows == 8) Mud.WAVE_FRAMES else 0
        return split[row * kind.durations.size + stage]
    }

    override fun getType() = EntityType.DECORATION
}
