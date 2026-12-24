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
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType

class MoonDial(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "MoonDial"

        private const val FILLING_FRAMES = 4

        private val SKINS = objectSetOf(SpriteSkin.YELLOW, SpriteSkin.ORANGE)
        private val offRegions = ObjectMap<SpriteSkin, TextureRegion>()
        private val onRegions = ObjectMap<SpriteSkin, TextureRegion>()
        private val fillingRegions = ObjectMap<SpriteSkin, Array<TextureRegion>>()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.ACTIVATE_SWITCH, EventType.DEACTIVATE_SWITCH)

    private val bounds = GameRectangle()
    private var key = -1
    private var charged = false
    private var chargeTime = 0f
    private var skin = SpriteSkin.YELLOW
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (fillingRegions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            SKINS.forEach {
                offRegions.put(it, atlas.findRegion(it.regionName(TAG, ConstKeys.OFF)))
                onRegions.put(it, atlas.findRegion(it.regionName(TAG, ConstKeys.ON)))
                fillingRegions.put(
                    it, atlas.findRegion(it.regionName(TAG, "filling")).splitAndFlatten(1, FILLING_FRAMES, Array())
                )
            }
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> if (charged) chargeTime += delta }))
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        services.events.addListener(this)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        key = spawnProps.get(ConstKeys.KEY, Int::class)!!
        skin = SpriteSkin.of(TAG, spawnProps, SKINS)
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        charged = false
        chargeTime = 0f
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.getProperty(ConstKeys.KEY, Int::class) != key) return
        charged = event.key == EventType.ACTIVATE_SWITCH
        chargeTime = 0f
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

    private fun currentRegion() = when {
        !charged -> offRegions[skin]
        chargeTime < MoonCircuit.CHARGE_DUR ->
            fillingRegions[skin][(chargeTime / MoonCircuit.CHARGE_DUR * FILLING_FRAMES).toInt()]
        else -> onRegions[skin]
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
