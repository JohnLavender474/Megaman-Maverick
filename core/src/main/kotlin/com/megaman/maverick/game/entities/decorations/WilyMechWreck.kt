package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechJawPlate
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType

/**
 * The burnt mech without its head, behind Dr. Wily after the defeat: the boss spawns it as it goes, with each part as
 * the boss drew it last. It goes on a level reset; the end of the level clears it with every other entity.
 */
class WilyMechWreck(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechWreck"
        private const val BODY = "body"
        private const val SPIKE_LEFT = "spike_left"
        private const val SPIKE_RIGHT = "spike_right"
        private const val JAW_PLATE = "jaw_plate"
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)

    private val room = GameRectangle()
    private val position = Vector2()
    private val jawPlateRegion = TextureRegion()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineSpritesComponent())
    }

    /** @param spawnProps [ConstKeys.ROOM] the boss room, [ConstKeys.REGION] the frame of the jaw plate. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        jawPlateRegion.setRegion(spawnProps.get(ConstKeys.REGION, TextureRegion::class)!!)
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.LEVEL_RESET) destroy()
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            BODY, partSprite(
                region = WilyMechPose.BODY_WRECK_REGION,
                frame = WilyMechPose.WRECK_FRAMES - 1,
                value = WilyMechPose.BODY_DRAW_VALUE,
                width = WilyMechPose.BODY_CELL_WIDTH,
                height = WilyMechPose.BODY_CELL_HEIGHT
            )
        )
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = 0,
                y = 0,
                height = WilyMechPose.BODY_CELL_HEIGHT
            )
        }
        .sprite(SPIKE_LEFT, spikeSprite())
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = WilyMechPose.SPIKE_LEFT_X,
                y = WilyMechPose.SPIKE_Y,
                height = WilyMechPose.SPIKE_CELL_HEIGHT
            )
        }
        .sprite(SPIKE_RIGHT, spikeSprite().apply { setFlip(true, false) })
        .preProcess { _, sprite ->
            place(
                sprite = sprite,
                x = WilyMechPose.SPIKE_RIGHT_X,
                y = WilyMechPose.SPIKE_Y,
                height = WilyMechPose.SPIKE_CELL_HEIGHT
            )
        }
        .sprite(
            JAW_PLATE, partSprite(
                region = WilyMechJawPlate.REGION,
                frame = WilyMechJawPlate.OPEN_FRAME,
                value = WilyMechPose.JAW_PLATE_DRAW_VALUE,
                width = WilyMechJawPlate.CELL_WIDTH,
                height = WilyMechJawPlate.CELL_HEIGHT
            )
        )
        .preProcess { _, sprite ->
            sprite.setRegion(jawPlateRegion)
            place(
                sprite = sprite,
                x = WilyMechJawPlate.CELL_X,
                y = WilyMechJawPlate.CELL_Y,
                height = WilyMechJawPlate.CELL_HEIGHT
            )
        }
        .build()

    private fun spikeSprite() = partSprite(
        region = WilyMechPose.SPIKE_LIGHT_REGION,
        frame = WilyMechPose.LIT_FRAME,
        value = WilyMechPose.SPIKE_DRAW_VALUE,
        width = WilyMechPose.SPIKE_CELL_WIDTH,
        height = WilyMechPose.SPIKE_CELL_HEIGHT
    )

    private fun partSprite(region: String, frame: Int, value: Int, width: Int, height: Int): GameSprite {
        val strip = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).findRegion(region)
            ?: throw IllegalStateException("$TAG: missing region $region")
        val part = TextureRegion(strip, frame * width, 0, width, height)
        return GameSprite(part, DrawingPriority(DrawingSection.BACKGROUND, value)).apply {
            setSize((width * ConstVals.GAME_PX_PER_NES_PX).toFloat(), (height * ConstVals.GAME_PX_PER_NES_PX).toFloat())
        }
    }

    private fun place(sprite: GameSprite, x: Int, y: Int, height: Int) {
        WilyMechPose.cellBottomLeft(
            room = room,
            x = x,
            y = y,
            height = height,
            dropY = 0,
            out = position
        )
        sprite.setPosition(position.x, position.y)
    }

    override fun getType() = EntityType.DECORATION
}
