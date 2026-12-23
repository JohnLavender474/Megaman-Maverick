package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter

class MoonCircuit(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "MoonCircuit"

        private const val BAR_WIDTH = 0.25f
        private val OFF_COLOR = Color.valueOf("007088FF")
        private val ON_COLOR = Color.valueOf("FFB800FF")
    }

    private enum class Piece(val start: Direction, val end: Direction) {
        HORIZONTAL(Direction.LEFT, Direction.RIGHT),
        VERTICAL(Direction.DOWN, Direction.UP),
        CORNER_LEFT_UP(Direction.LEFT, Direction.UP)
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.ACTIVATE_SWITCH, EventType.DEACTIVATE_SWITCH)

    private val bounds = GameRectangle()
    private var lit = false
    private var key = -1
    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        services.events.addListener(this)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        key = spawnProps.get(ConstKeys.KEY, Int::class)!!
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        lit = false

        // TODO: draw the MoonCircuit art in place of these bars when it is in an atlas (ticket #584)
        val piece = Piece.valueOf(spawnProps.get(ConstKeys.REGION, String::class)!!.uppercase())
        setBar(
            name = ConstKeys.START,
            side = piece.start
        )
        setBar(
            name = ConstKeys.END,
            side = piece.end
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.getProperty(ConstKeys.KEY, Int::class) == key) lit = event.key == EventType.ACTIVATE_SWITCH
    }

    private fun setBar(name: String, side: Direction) {
        val width = BAR_WIDTH * ConstVals.PPM
        val center = bounds.getCenter()
        val x = center.x - width / 2f
        val y = center.y - width / 2f
        val sprite = sprites[name]
        when (side) {
            Direction.LEFT -> sprite.setBounds(bounds.getX(), y, x + width - bounds.getX(), width)
            Direction.RIGHT -> sprite.setBounds(x, y, bounds.getMaxX() - x, width)
            Direction.UP -> sprite.setBounds(x, y, width, bounds.getMaxY() - y)
            Direction.DOWN -> sprite.setBounds(x, bounds.getY(), width, y + width - bounds.getY())
        }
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

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        val white = services.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.WHITE)
        arrayOf(ConstKeys.START, ConstKeys.END).forEach { name ->
            component.putSprite(name, GameSprite(white))
            component.putPreProcess(name) { _, sprite -> sprite.color = if (lit) ON_COLOR else OFF_COLOR }
        }
        return component
    }

    override fun getType() = EntityType.DECORATION
}
