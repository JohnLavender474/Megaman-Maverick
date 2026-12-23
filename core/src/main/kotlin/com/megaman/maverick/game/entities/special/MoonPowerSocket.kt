package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.GravityBlock
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.getCenter

class MoonPowerSocket(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity,
    IAudioEntity {

    companion object {
        const val TAG = "MoonPowerSocket"

        private const val DOCK_DUR = 0.1f
        private const val DOCK_TOLERANCE = 0.1f

        private const val CHARGE_FRAME_DUR = 0.0625f
        private const val CHARGE_DUR = 0.25f
        private const val EMPTY_FRAME_DUR = 0.5f
        private const val POWERED_FRAME_DUR = 0.25f

        private const val EMPTY = "empty"
        private const val POWERED = "powered"

        private val FRAME_COUNTS = objectMapOf(
            EMPTY pairTo 2,
            ConstKeys.CHARGE pairTo 4,
            POWERED pairTo 2
        )
        private val regions = ObjectMap<String, Array<TextureRegion>>()
    }

    var powered = false
        private set

    private val bounds = GameRectangle()
    private val dockTimer = Timer(DOCK_DUR)
    private val chargeTimer = Timer(CHARGE_DUR)
    private var frameTime = 0f
    private var key = -1
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            FRAME_COUNTS.forEach { entry ->
                regions.put(entry.key, atlas.findRegion("$TAG/${entry.key}").splitAndFlatten(1, entry.value, Array()))
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        key = spawnProps.get(ConstKeys.KEY, Int::class)!!
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        powered = false
        dockTimer.reset()
        chargeTimer.reset()
        frameTime = 0f
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.submitEvent(Event(EventType.DEACTIVATE_SWITCH, props(ConstKeys.KEY pairTo key)))
    }

    private fun isBlockInSocket(): Boolean {
        val center = bounds.getCenter()
        return MegaGameEntities.getOfTag(GravityBlock.TAG).any {
            (it as GravityBlock).body.getCenter().epsilonEquals(center, DOCK_TOLERANCE * ConstVals.PPM)
        }
    }

    private fun power() {
        GameLogger.debug(TAG, "power(): key=$key")
        powered = true
        frameTime = 0f
        requestToPlaySound(SoundAsset.MOON_CIRCUIT_ZING_SOUND, false)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        frameTime += delta
        when {
            !powered -> {
                if (isBlockInSocket()) dockTimer.update(delta) else dockTimer.reset()
                if (dockTimer.isFinished()) power()
            }

            !chargeTimer.isFinished() -> {
                chargeTimer.update(delta)
                if (chargeTimer.isFinished())
                    services.events.submitEvent(Event(EventType.ACTIVATE_SWITCH, props(ConstKeys.KEY pairTo key)))
            }
        }
    })

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.LEVEL_RESET, EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS),
                { event ->
                    event.key == EventType.LEVEL_RESET ||
                        event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name != spawnRoom
                }
            )
        )
    )

    private fun frame(name: String, duration: Float): TextureRegion {
        val frames = regions[name]
        return frames[(frameTime / duration).toInt() % frames.size]
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        component.putSprite(ConstKeys.BACKGROUND, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -4)))
        component.putPreProcess(ConstKeys.BACKGROUND) { _, sprite ->
            sprite.setRegion(if (powered) regions[EMPTY][0] else frame(EMPTY, EMPTY_FRAME_DUR))
            sprite.setBounds(bounds)
        }
        component.putSprite(ConstKeys.CHARGE, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0)))
        component.putPreProcess(ConstKeys.CHARGE) { _, sprite ->
            sprite.hidden = !powered
            sprite.setRegion(
                if (chargeTimer.isFinished()) frame(POWERED, POWERED_FRAME_DUR)
                else frame(ConstKeys.CHARGE, CHARGE_FRAME_DUR)
            )
            sprite.setBounds(bounds)
        }
        return component
    }

    override fun getType() = EntityType.SPECIAL
}
