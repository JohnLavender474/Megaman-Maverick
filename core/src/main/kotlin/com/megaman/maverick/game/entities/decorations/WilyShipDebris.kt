package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.common.shapes.GameRectangle
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEffect
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipDebrisField
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipPartDef
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * Draws the cosmetic parts and effects of the Wily ship's break-up ([field]): the boss and its falling wreck spawn
 * into it, and so does the phase 3 mech at its defeat. It goes on a level reset and a room change, and by itself once its
 * owner has called [release] and the field is empty.
 */
class WilyShipDebris(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyShipDebris"

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private val frames = ObjectMap<String, Array<TextureRegion>>()
        private val SPRITE_KEYS = Array(WilyShipDebrisField.CAPACITY) { "debris_$it" }
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS)

    val field = WilyShipDebrisField()

    private var released = false

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            fun load(key: String, count: Int, size: Int) {
                if (frames.containsKey(key)) return
                val strip = Array<TextureRegion>()
                atlas.loadStrip(
                    name = key,
                    tag = TAG,
                    frames = count,
                    width = size,
                    height = size,
                    out = strip
                )
                frames.put(key, strip)
            }

            fun loadParts(parts: Array<WilyShipPartDef>) {
                for (i in 0 until parts.size) load(
                    key = parts[i].key,
                    count = 2,
                    size = parts[i].frameSize
                )
            }

            loadParts(WilyShipBreakup.PIECES)
            loadParts(WilyShipBreakup.CHUNKS)
            for (i in 0 until WilyShipBreakup.JUNK_KEYS.size)
                load(
                    key = WilyShipBreakup.JUNK_KEYS[i],
                    count = 2,
                    size = WilyShipBreakup.JUNK_SIZES[i]
                )
            WilyShipBreakupEffect.entries.forEach {
                load(
                    key = it.key,
                    count = it.frames,
                    size = it.frameSize
                )
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    /** @param spawnProps [ConstKeys.ROOM]: the room bounds; a falling part leaves below its bottom. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        field.reset(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!.getY())
        released = false
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        field.reset(0f)
    }

    /** The owner spawns nothing more: the debris goes once the last part has left. */
    fun release() {
        released = true
    }

    override fun onEvent(event: Event) {
        destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        field.update(delta)
        if (released && field.isEmpty) destroy()
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until WilyShipDebrisField.CAPACITY) {
            builder.sprite(
                key = SPRITE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.FOREGROUND,
                    value = 2
                ))
            )
            builder.preProcess { _, sprite ->
                placeParticle(
                    sprite = sprite,
                    index = i
                )
            }
        }
        return builder.build()
    }

    /** Parts draw over the hull and its flames; effects draw over the parts. */
    private fun placeParticle(sprite: GameSprite, index: Int) {
        sprite.hidden = index >= field.count
        if (sprite.hidden) return
        val particle = field[index]
        val size = particle.size * PX
        sprite.setRegion(frames[particle.key][particle.frame])
        sprite.setSize(size, size)
        sprite.setOriginCenter()
        sprite.rotation = particle.drawRotation
        sprite.setPosition(NesPixelGrid.snap(particle.x) - size / 2f, NesPixelGrid.snap(particle.y) - size / 2f)
        sprite.priority.value = if (particle.tumbling) 2 else 3
    }
}
