package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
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
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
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

class MoonPowerSocket(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "MoonPowerSocket"

        private const val DOCK_DUR = 0.1f
        private const val DOCK_TOLERANCE = 0.1f

        private const val FRAME_WIDTH = 0.125f
        private val EMPTY_COLOR = Color.valueOf("007088FF")
        private val POWERED_COLOR = Color.valueOf("FFB800FF")
    }

    private val bounds = GameRectangle()
    private val dockTimer = Timer(DOCK_DUR)
    private var powered = false
    private var key = -1
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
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

        // TODO: draw the MoonPowerSocket art in place of these bars when it is in an atlas (ticket #584)
        val width = FRAME_WIDTH * ConstVals.PPM
        sprites[ConstKeys.LEFT].setBounds(bounds.getX(), bounds.getY(), width, bounds.getHeight())
        sprites[ConstKeys.RIGHT].setBounds(bounds.getMaxX() - width, bounds.getY(), width, bounds.getHeight())
        sprites[ConstKeys.DOWN].setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), width)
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

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!powered) {
            if (isBlockInSocket()) dockTimer.update(delta) else dockTimer.reset()
            if (dockTimer.isFinished()) {
                GameLogger.debug(TAG, "update(): powered, key=$key")
                powered = true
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

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        val white = services.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.WHITE)
        arrayOf(ConstKeys.LEFT, ConstKeys.RIGHT, ConstKeys.DOWN).forEach { key ->
            val sprite = GameSprite(
                textureRegion = white,
                priority = DrawingPriority(DrawingSection.PLAYGROUND, 1)
            )
            component.putSprite(key, sprite)
            component.putPreProcess(key) { _, bar -> bar.color = if (powered) POWERED_COLOR else EMPTY_COLOR }
        }
        return component
    }

    override fun getType() = EntityType.SPECIAL
}
