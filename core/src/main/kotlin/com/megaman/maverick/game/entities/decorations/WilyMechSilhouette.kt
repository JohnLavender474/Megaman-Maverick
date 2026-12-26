package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.extensions.requireRegion

/**
 * The lying mech in the hangar while the player enters the boss room. The boss spawns only after the room transition;
 * from then on it draws the mech itself and removes this one ([destroyAll]). The map object covers the boss room.
 */
class WilyMechSilhouette(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "WilyMechSilhouette"
        private const val BODY = "body"
        private const val SPIKE_LEFT = "spike_left"
        private const val SPIKE_RIGHT = "spike_right"

        private val frames = ObjectMap<String, TextureRegion>()

        fun destroyAll() = MegaGameEntities.getOfTag(TAG).toList().forEach { it.destroy() }
    }

    private val room = GameRectangle()
    private val position = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            loadLyingFrame(
                region = WilyMechPose.BODY_LIGHT_REGION,
                width = WilyMechPose.BODY_CELL_WIDTH,
                height = WilyMechPose.BODY_CELL_HEIGHT
            )
            loadLyingFrame(
                region = WilyMechPose.SPIKE_LIGHT_REGION,
                width = WilyMechPose.SPIKE_CELL_WIDTH,
                height = WilyMechPose.SPIKE_CELL_HEIGHT
            )
        }
        super.init()
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
    }

    private fun loadLyingFrame(region: String, width: Int, height: Int) {
        val strip = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).requireRegion(
            name = region,
            tag = TAG
        )
        frames.put(region, TextureRegion(strip, WilyMechPose.LYING_SILHOUETTE_FRAME * width, 0, width, height))
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = BODY,
            sprite = bodySprite()
        )
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = 0,
                y = 0,
                height = WilyMechPose.BODY_CELL_HEIGHT
            )
        }
        .sprite(
            key = SPIKE_LEFT,
            sprite = spikeSprite(right = false)
        )
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = WilyMechPose.SPIKE_LEFT_X,
                y = WilyMechPose.SPIKE_Y,
                height = WilyMechPose.SPIKE_CELL_HEIGHT
            )
        }
        .sprite(
            key = SPIKE_RIGHT,
            sprite = spikeSprite(right = true)
        )
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = WilyMechPose.SPIKE_RIGHT_X,
                y = WilyMechPose.SPIKE_Y,
                height = WilyMechPose.SPIKE_CELL_HEIGHT
            )
        }
        .build()

    private fun bodySprite() = lyingSprite(
        region = WilyMechPose.BODY_LIGHT_REGION,
        value = WilyMechPose.BODY_DRAW_VALUE,
        width = WilyMechPose.BODY_CELL_WIDTH,
        height = WilyMechPose.BODY_CELL_HEIGHT
    )

    private fun spikeSprite(right: Boolean) = lyingSprite(
        region = WilyMechPose.SPIKE_LIGHT_REGION,
        value = WilyMechPose.SPIKE_DRAW_VALUE,
        width = WilyMechPose.SPIKE_CELL_WIDTH,
        height = WilyMechPose.SPIKE_CELL_HEIGHT
    ).apply { setFlip(right, false) }

    private fun lyingSprite(region: String, value: Int, width: Int, height: Int): GameSprite {
        val sprite = GameSprite(
            textureRegion = frames[region],
            priority = DrawingPriority(
                section = DrawingSection.BACKGROUND,
                value = value
            )
        )
        sprite.setSize(width * ConstVals.GAME_PX_PER_NES_PX, height * ConstVals.GAME_PX_PER_NES_PX)
        return sprite
    }

    private fun place(sprite: GameSprite, x: Int, y: Int, height: Int) {
        WilyMechPose.cellBottomLeft(
            room = room,
            x = x,
            y = y,
            height = height,
            dropY = WilyMechPose.LYING_OFFSET_Y,
            out = position
        )
        sprite.setPosition(position.x, position.y)
    }

    override fun getType() = EntityType.DECORATION
}
