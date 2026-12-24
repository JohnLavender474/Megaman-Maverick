package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType

/**
 * One tile of a wire. The charge starts at the piece with index 0 when `ACTIVATE_SWITCH` arrives with the key of the
 * wire, and it passes the last piece after [CHARGE_DUR], whatever the length of the wire.
 */
class MoonCircuit(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "MoonCircuit"
        const val CHARGE_DUR = 0.5f

        private const val CHARGE_FRAMES = 6
        private const val CHARGE_FRAMES_TO_NEXT_PIECE = 4
        private const val ON_FRAMES = 4
        private const val ON_FRAME_DUR = 0.125f

        private val PIECES = objectMapOf(
            SpriteSkin.YELLOW pairTo arrayOf("horizontal", "corner_left_up", "end"),
            SpriteSkin.ORANGE pairTo arrayOf(
                "horizontal", "vertical", "corner_left_up", "corner_left_down", "corner_up_right", "end"
            )
        )
        private val SKINS = objectSetOf(SpriteSkin.YELLOW, SpriteSkin.ORANGE)
        private val offRegions = ObjectMap<String, TextureRegion>()
        private val chargeRegions = ObjectMap<String, Array<TextureRegion>>()
        private val onRegions = ObjectMap<String, Array<TextureRegion>>()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.ACTIVATE_SWITCH, EventType.DEACTIVATE_SWITCH)

    private val bounds = GameRectangle()
    private var key = -1
    private var index = 0
    private var pieceDuration = 0f
    private var charged = false
    private var circuitTime = 0f
    private lateinit var regionKey: String
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (offRegions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            PIECES.forEach { entry ->
                entry.value.forEach { piece ->
                    val key = entry.key.regionName(TAG, piece)
                    offRegions.put(key, atlas.findRegion("${key}_${ConstKeys.OFF}"))
                    chargeRegions.put(
                        key, atlas.findRegion("${key}_${ConstKeys.CHARGE}").splitAndFlatten(1, CHARGE_FRAMES, Array())
                    )
                    onRegions.put(
                        key, atlas.findRegion("${key}_${ConstKeys.ON}").splitAndFlatten(1, ON_FRAMES, Array())
                    )
                }
            }
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> if (charged) circuitTime += delta }))
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        services.events.addListener(this)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        key = spawnProps.get(ConstKeys.KEY, Int::class)!!
        index = spawnProps.get(ConstKeys.INDEX, Int::class)!!
        regionKey = SpriteSkin.of(TAG, spawnProps, SKINS)
            .regionName(TAG, spawnProps.get(ConstKeys.REGION, String::class)!!)
        require(offRegions.containsKey(regionKey)) {
            "$TAG has no art '$regionKey'. Add the piece to PIECES and to the atlas, or change '${ConstKeys.REGION}'."
        }
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        charged = false
        circuitTime = 0f
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.getProperty(ConstKeys.KEY, Int::class) != key) return
        charged = event.key == EventType.ACTIVATE_SWITCH
        circuitTime = 0f
        pieceDuration = CHARGE_DUR / MegaGameEntities.getOfTag(TAG).count { (it as MoonCircuit).key == key }
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS),
                { event -> event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name != spawnRoom }
            )
        )
    )

    private fun currentRegion(): TextureRegion {
        val pieceTime = circuitTime - index * pieceDuration
        if (!charged || pieceTime < 0f) return offRegions[regionKey]
        val chargeFrame = (pieceTime / pieceDuration * CHARGE_FRAMES_TO_NEXT_PIECE).toInt()
        if (chargeFrame < CHARGE_FRAMES) return chargeRegions[regionKey][chargeFrame]
        return onRegions[regionKey][(circuitTime / ON_FRAME_DUR).toInt() % ON_FRAMES]
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent(GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -3)))
        component.putPreProcess { _, sprite ->
            sprite.setRegion(currentRegion())
            sprite.setBounds(bounds)
        }
        return component
    }

    override fun getType() = EntityType.DECORATION
}
