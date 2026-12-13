package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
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
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.drawDebrisPiece
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A sand trickle drawn grain by grain ([SandTrickleGrains]), with no body. Its map object is a rectangle: the grains
 * leave its top edge (a crack in a ceiling) over the middle of its width, fall onto a pile on the top of the block
 * that its `ground` object property refers to, and the grains that the landings knock out of the pile fall through
 * the blocks until they pass its bottom edge. Its width is the footprint of the pile: at most
 * [SandTrickleGrains.MAX_PILE_COLUMNS] NES px, on the NES pixel grid.
 *
 * Spawn it with `spawn_type=spawn_room` and list in `spawn_room` (comma list) each room where any part of it shows:
 * the spawner spawns it when the player enters one of those rooms, and it culls itself at the end of a transition, or
 * at a room set with no transition, into a room that the list does not hold, and at each level reset. It runs
 * [WARM_UP_STEPS] steps at its spawn, so the stream and the knocked-out grains are already under way when it shows.
 */
class SandTrickle(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "SandTrickle"
        private const val GRAIN_REGION = "Decor/grain"
        private const val MAX_STEP = 1f / 30f
        private const val WARM_UP_STEPS = 150
        private val grainFrames = Array<TextureRegion>()
    }

    private inner class SandTrickleSprite(priority: DrawingPriority) : GameSprite(priority) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            for (column in 0 until grains.pileColumns) {
                val centerX = grains.pileLeft + (column + 0.5f) * SandTrickleGrains.GRAIN_SIZE
                for (row in 0 until grains.pileHeight(column)) drawGrain(
                    drawer = drawer,
                    color = grains.pileColor(
                        column = column,
                        row = row
                    ),
                    centerX = centerX,
                    centerY = grains.pileBottom + (row + 0.5f) * SandTrickleGrains.GRAIN_SIZE
                )
            }
            drawPieces(
                drawer = drawer,
                pieces = grains.falling
            )
            drawPieces(
                drawer = drawer,
                pieces = grains.knockedOut
            )
        }

        private fun drawPieces(drawer: Batch, pieces: DebrisPieces) {
            for (i in 0 until pieces.count) drawGrain(
                drawer = drawer,
                color = pieces.variant[i].toInt(),
                centerX = pieces.x[i],
                centerY = pieces.y[i]
            )
        }

        private fun drawGrain(drawer: Batch, color: Int, centerX: Float, centerY: Float) = drawDebrisPiece(
            batch = drawer,
            region = grainFrames[color],
            centerX = centerX,
            centerY = centerY,
            size = SandTrickleGrains.GRAIN_SIZE,
            scaleX = 1f,
            rotation = 0f
        )
    }

    private val bounds = GameRectangle()
    private val rooms = ObjectSet<String>()
    private lateinit var grains: SandTrickleGrains

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (grainFrames.isEmpty) {
            val region = services.assets.getTextureRegion(
                atlas = TextureAsset.SANDSTORM.source,
                region = GRAIN_REGION
            )
            region.splitAndFlatten(
                rows = 1,
                columns = SandTrickleGrains.COLORS,
                out = grainFrames
            )
        }
        super.init()
        grains = SandTrickleGrains(services.random)
        addComponent(SpritesComponent(SandTrickleSprite(SandstormDecor.PRIORITY.copy())))
        addComponent(UpdatablesComponent({ delta -> grains.update(min(delta, MAX_STEP)) }))
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val roomNames = spawnProps.get(SpawnType.SPAWN_ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${SpawnType.SPAWN_ROOM}. Set ${ConstKeys.SPAWN_TYPE}=" +
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} each room where the trickle shows, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        val columns = (bounds.getWidth() / SandTrickleGrains.GRAIN_SIZE).roundToInt()
        if (columns < 1 || columns > SandTrickleGrains.MAX_PILE_COLUMNS) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) is ${bounds.getWidth()} px wide. Make it 1 to " +
                "${SandTrickleGrains.MAX_PILE_COLUMNS} NES px (${SandTrickleGrains.GRAIN_SIZE} px each) wide: its " +
                "width is the footprint of the pile."
        )
        val pileBottom = groundTop(spawnProps)

        grains.reset(
            streamCenterX = bounds.getX() + bounds.getWidth() / 2f,
            sourceY = bounds.getMaxY(),
            pileLeft = bounds.getX(),
            pileColumns = columns,
            pileBottom = pileBottom,
            cullY = bounds.getY()
        )
        repeat(WARM_UP_STEPS) { grains.update(MAX_STEP) }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun groundTop(spawnProps: Properties): Float {
        val ground = spawnProps.get(ConstKeys.GROUND)
        if (ground !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.GROUND}=$ground. Set it to an object property that refers to " +
                "the block object under the pile."
        )
        val rectangle = ground.rectangle
        val top = rectangle.y + rectangle.height
        if (top <= bounds.getY() || top >= bounds.getMaxY()) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has a ${ConstKeys.GROUND} block (id=${ground.properties.get(ConstKeys.ID)}) " +
                "whose top y=$top is not between its bottom y=${bounds.getY()} and its top y=${bounds.getMaxY()}. " +
                "Refer to the block under the pile, or move the trickle object so that it spans that block's top."
        )
        return top
    }

    private fun shouldCullOn(event: Event): Boolean {
        if (event.key == EventType.LEVEL_RESET) return true
        val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name
        return room == null || !rooms.contains(room)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                entity = this,
                cullEvents = objectSetOf(
                    EventType.END_ROOM_TRANS,
                    EventType.SET_TO_ROOM_NO_TRANS,
                    EventType.LEVEL_RESET
                ),
                additionalPredicates = *arrayOf<(Event) -> Boolean>({ event -> shouldCullOn(event) })
            )
        )
    )

    override fun getType() = EntityType.DECORATION
}
