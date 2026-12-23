package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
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
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.getBounds

class RoomResetSwitch(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "RoomResetSwitch"

        private const val ACTIVE_FRAMES = 4
        private const val ACTIVE_FRAME_DUR = 0.2f
        private const val DARK_DELAY = 0.25f

        private var inactiveRegion: TextureRegion? = null
        private val activeRegions = Array<TextureRegion>()
    }

    private val bounds = GameRectangle()
    private val triggerArea = GameCircle()
    private val darkTimer = Timer(DARK_DELAY)
    private var direction = Direction.UP
    private var armed = false
    private var frameTime = 0f
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (activeRegions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            inactiveRegion = atlas.findRegion("$TAG/inactive")
            atlas.findRegion("$TAG/active").splitAndFlatten(1, ACTIVE_FRAMES, activeRegions)
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        triggerArea.setRadius(bounds.getWidth() / 2f)
        triggerArea.setCenter(bounds.getCenter())
        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        armed = false
        darkTimer.setToEnd()
        frameTime = 0f
    }

    private fun isRoomSolved() =
        MegaGameEntities.getOfTag(MoonPowerSocket.TAG).any { (it as MoonPowerSocket).powered }

    private fun isRoomChanged() = services.gravity.direction != direction ||
        MegaGameEntities.getOfTag(GravityBlock.TAG).any { (it as GravityBlock).movedFromSpawn }

    private fun requestReset() {
        GameLogger.debug(TAG, "requestReset(): room=$spawnRoom, direction=$direction")
        armed = false
        services.events.submitEvent(
            Event(
                EventType.ROOM_RESET_REQ,
                props(
                    ConstKeys.POSITION pairTo
                        bounds.getPositionPoint(DirectionPositionMapper.getInvertedPosition(direction)),
                    ConstKeys.DIRECTION pairTo direction
                )
            )
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        frameTime += delta
        darkTimer.update(delta)
        val solved = isRoomSolved()
        val changed = !solved && isRoomChanged()
        when {
            solved -> darkTimer.setToEnd()
            changed -> darkTimer.reset()
        }

        val touched = players.anyLive { it.body.getBounds().overlaps(triggerArea) }
        when {
            services.levelState.roomTransition -> armed = false
            !touched -> armed = true
            !changed -> armed = false
            armed && !services.gameCamera.rotating -> requestReset()
        }
    })

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS),
                { event -> event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name != spawnRoom }
            )
        )
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent(GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -3)))
        component.putPreProcess { _, sprite ->
            sprite.setRegion(
                if (darkTimer.isFinished()) inactiveRegion!!
                else activeRegions[(frameTime / ACTIVE_FRAME_DUR).toInt() % ACTIVE_FRAMES]
            )
            sprite.setBounds(bounds)
        }
        return component
    }

    override fun getType() = EntityType.SPECIAL
}
