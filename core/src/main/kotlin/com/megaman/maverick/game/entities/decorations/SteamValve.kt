package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.SteamClock
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType

/**
 * The map props `on_events` and `off_events` each list event names, comma-separated, that make the valve turn or stand
 * still. Each spawn starts it turning, but a level reset does not cull it: a valve that an off event stops needs a
 * `level_reset` in its `on_events` to turn again when the player comes back.
 */
class SteamValve(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity,
    IEventListener {

    companion object {
        const val TAG = "SteamValve"
        private const val PRIORITY = -10
        private val frames = Array<TextureRegion>()
        private val ON_EVENTS = "${ConstKeys.ON}_${ConstKeys.EVENTS}"
        private val OFF_EVENTS = "${ConstKeys.OFF}_${ConstKeys.EVENTS}"
    }

    override val eventKeyMask = ObjectSet<Any>()

    private val bounds = GameRectangle()
    private var rotation = 0f
    private lateinit var steamClock: SteamClock
    private lateinit var spawnRoom: String
    private val onEvents = ObjectSet<EventType>()
    private val offEvents = ObjectSet<EventType>()
    private var turning = true

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, TAG)
            .splitAndFlatten(1, SteamClock.VALVE_FRAMES, frames)
        super.init()
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        rotation = spawnProps.getOrDefault(ConstKeys.ROTATION, 0f, Float::class)
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        readEvents(spawnProps, ON_EVENTS, onEvents)
        readEvents(spawnProps, OFF_EVENTS, offEvents)
        onEvents.firstOrNull { offEvents.contains(it) }?.let {
            throw IllegalArgumentException(
                "$TAG (id=${spawnProps.get(ConstKeys.ID)}) lists $it in both $ON_EVENTS and $OFF_EVENTS"
            )
        }
        eventKeyMask.clear()
        onEvents.forEach { eventKeyMask.add(it) }
        offEvents.forEach { eventKeyMask.add(it) }
        turning = true
        services.events.addListener(this)
        steamClock = SteamClock.join(services)
    }

    private fun readEvents(spawnProps: Properties, key: String, out: ObjectSet<EventType>) {
        out.clear()
        val listed = spawnProps.get(key, String::class) ?: return
        listed.split(",").forEach { name ->
            val type = EventType.entries.firstOrNull { it.name == name.trim().uppercase() }
                ?: throw IllegalArgumentException(
                    "$TAG (id=${spawnProps.get(ConstKeys.ID)}) has an unknown event in $key: $name"
                )
            out.add(type)
        }
    }

    override fun onEvent(event: Event) {
        when {
            onEvents.contains(event.key) -> turning = true
            offEvents.contains(event.key) -> turning = false
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        steamClock.leave()
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this, objectSetOf(EventType.END_ROOM_TRANS), cull@{ event ->
                    val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    return@cull room != spawnRoom
                }
            )
        )
    )

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)))
        .preProcess { _, sprite ->
            sprite.setRegion(frames[if (turning) steamClock.valveFrame else 0])
            sprite.setBounds(bounds)
            sprite.setOriginCenter()
            sprite.rotation = rotation
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
