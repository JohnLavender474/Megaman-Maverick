package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.random.LayoutRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A window of the pumpworks that a storm rattles, with no body. Its map object is the rect of the art, 2 by 2 tiles,
 * anywhere on the NES pixel grid. At each gust of a storm that covers its center, its sash creaks open a little
 * ([PumpworksWindowCreak]) and sand grains blow in through the gap on its upwind side; at the end of the gust it
 * closes. A window that spawns during a gust stays closed until the next one. The creak and the grains come from a
 * random stream seeded by the object id, so each window differs from the others and is the same on each visit.
 *
 * The grains look as those of [RiftSandGrains]: they fly downwind, sink and fade out at the end of
 * [RiftSandGrains.LIFE]. No block stops them and they draw in front of the tiles, so keep [GRAIN_REACH] downwind of
 * the gap free of blocks.
 *
 * Spawn it as a [PumpworksDecor]: `spawn_type=spawn_room` with the rooms of the pumpworks in `spawn_room`.
 */
class PumpworksWindow(services: MegaServices) : MegaGameEntity(services), ICullableEntity, IEventListener {

    companion object {
        const val TAG = "PumpworksWindow"
        private const val MAX_GRAIN_SPEED_X = 6.5f * ConstVals.PPM
        const val GRAIN_REACH = MAX_GRAIN_SPEED_X * RiftSandGrains.LIFE
        private const val REGION = "Decor/window"
        private const val FRAMES = PumpworksWindowCreak.WIDEST_STEP + 1
        private const val NES_PIXEL = 2f
        private const val GAP_FROM_UPWIND_EDGE = 12f
        private const val GAP_BOTTOM = 18f
        private const val GAP_TOP = 48f
        private const val GRAIN_CAPACITY = 24

        /** Seeds of neighbouring object ids give nearly equal first draws; this factor spreads the seeds apart. */
        private const val SEED_SPREAD = 2654435761L
        private const val MIN_GRAIN_SPEED_X = 3.5f * ConstVals.PPM
        private val frames = Array<TextureRegion>()
    }

    private enum class WindowLayer { WINDOW, GRAINS }

    private inner class WindowGrainsSprite(priority: DrawingPriority) : GameSprite(priority) {

        override fun draw(drawer: Batch) {
            if (hidden || grains.count == 0) return
            val packedColor = drawer.packedColor
            val color = drawer.color
            val red = color.r
            val green = color.g
            val blue = color.b
            val alpha = color.a
            for (i in 0 until grains.count) {
                val left = 1f - grains.time[i] / RiftSandGrains.LIFE
                val fade = ceil(left * RiftSandGrains.FADE_STEPS) / RiftSandGrains.FADE_STEPS
                drawer.setColor(red, green, blue, alpha * fade)
                SandGrainArt.drawGrain(
                    batch = drawer,
                    color = grains.variant[i].toInt(),
                    centerX = grains.x[i],
                    centerY = grains.y[i]
                )
            }
            drawer.packedColor = packedColor
        }
    }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.PUSH_HAZARD_PHASE)

    private val bounds = GameRectangle()
    private val center = Vector2()
    private val rooms = ObjectSet<String>()
    private val random = LayoutRandom()
    private val creak = PumpworksWindowCreak(random)
    private val grains = DebrisPieces(GRAIN_CAPACITY)
    private var wind = Facing.LEFT
    private var timeToNextGrain = 0f
    private lateinit var windowSprite: GameSprite

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureRegion(
            atlas = TextureAsset.PUMPWORKS.source,
            region = REGION
        ).splitAndFlatten(
            rows = 1,
            columns = FRAMES,
            out = frames
        )
        SandGrainArt.loadFrames(services.assets)
        super.init()
        windowSprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = PUMPWORKS_WHEEL_PRIORITY
            )
        )
        addComponent(
            SpritesComponent(
                WindowLayer.WINDOW pairTo windowSprite,
                WindowLayer.GRAINS pairTo WindowGrainsSprite(SandstormDecor.PRIORITY.copy())
            )
        )
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_EVENTS pairTo getRoomListCullingLogic(
                        entity = this,
                        rooms = rooms
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val roomNames = spawnProps.get(SpawnType.SPAWN_ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${SpawnType.SPAWN_ROOM}. Set ${ConstKeys.SPAWN_TYPE}=" +
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} the rooms of the pumpworks, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        val spawnBounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        bounds.set(
            x = onNesPixel(spawnBounds.getX()),
            y = onNesPixel(spawnBounds.getY()),
            width = frames[0].regionWidth.toFloat(),
            height = frames[0].regionHeight.toFloat()
        )
        bounds.getCenter(center)

        wind = Facing.LEFT
        random.reseed((mapObjectId ?: 0) * SEED_SPREAD)
        creak.reset()
        grains.clear()
        timeToNextGrain = 0f

        windowSprite.setRegion(frames[0])
        windowSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.key != EventType.PUSH_HAZARD_PHASE) return
        val hazard = event.getProperty(ConstKeys.SOURCE, PushHazard::class)!!
        if (hazard.pushKind != PushKind.STORM || !hazard.covers(center)) return
        if (event.getProperty(ConstKeys.PHASE, PushHazardPhase::class)!! != PushHazardPhase.ACTIVE) {
            creak.endGust()
            return
        }
        wind = event.getProperty(ConstKeys.DIRECTION, Facing::class)!!
        creak.startGust()
    }

    private fun onNesPixel(position: Float) = (position / NES_PIXEL).roundToInt() * NES_PIXEL

    private fun update(delta: Float) {
        creak.update(delta)
        val step = creak.step
        windowSprite.setRegion(frames[step])
        windowSprite.setFlip(wind == Facing.RIGHT, false)

        if (step > 0) {
            timeToNextGrain -= delta
            while (timeToNextGrain <= 0f) {
                spawnGrain()
                timeToNextGrain += creak.grainInterval / step
            }
        } else timeToNextGrain = 0f

        grains.advanceTime(delta)
        var i = 0
        while (i < grains.count) {
            grains.velocityY[i] -= RiftSandGrains.SINK * delta
            grains.fly(
                i = i,
                delta = delta
            )
            if (grains.time[i] >= RiftSandGrains.LIFE) grains.remove(i) else i++
        }
    }

    private fun spawnGrain() {
        val gapX =
            if (wind == Facing.LEFT) bounds.getMaxX() - GAP_FROM_UPWIND_EDGE else bounds.getX() + GAP_FROM_UPWIND_EDGE
        grains.add(
            x = gapX,
            y = bounds.getY() + random.nextFloat(
                min = GAP_BOTTOM,
                max = GAP_TOP
            ),
            velocityX = wind.value * random.nextFloat(
                min = MIN_GRAIN_SPEED_X,
                max = MAX_GRAIN_SPEED_X
            ),
            velocityY = random.nextFloat(
                min = RiftSandGrains.MIN_SPEED_Y,
                max = RiftSandGrains.MAX_SPEED_Y
            ),
            variant = random.nextInt(
                min = RiftSandGrains.FIRST_SHADE,
                maxInclusive = SandGrainArt.COLORS - 1
            ).toByte()
        )
    }

    override fun getType() = EntityType.DECORATION
}
