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
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A window of the pumpworks that the storm outside rattles all the time, with no body. Its map object is the rect of
 * the art, 2 by 2 tiles, anywhere on the NES pixel grid. Its panes stand apart and rattle ([PumpworksWindowCreak]), and
 * sand grains blow in to the left through the center gap. It reads no storm: no storm zone reaches the rooms of the
 * pumpworks. The rattle and the grains come from a random stream seeded by the object id, so each window differs from
 * the others and is the same on each visit. It runs [WARM_UP_SECONDS] of both at its spawn, so it is open, with sand in
 * the air, when it shows.
 *
 * The grains look as those of [RiftSandGrains]: they fly downwind, sink and fade out at the end of
 * [RiftSandGrains.LIFE]. No block stops them and they draw in front of the tiles, so keep [GRAIN_REACH] downwind of
 * the gap free of blocks.
 *
 * Spawn it as a [PumpworksDecor]: `spawn_type=spawn_room` with the rooms of the pumpworks in `spawn_room`.
 */
class PumpworksWindow(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "PumpworksWindow"
        private const val MAX_GRAIN_SPEED_X = 6.5f * ConstVals.PPM
        const val GRAIN_REACH = MAX_GRAIN_SPEED_X * RiftSandGrains.LIFE
        private const val REGION = "Decor/window"
        private const val FRAMES = PumpworksWindowCreak.WIDEST_STEP + 1
        private const val NES_PIXEL = 2f
        private const val GAP_BOTTOM = 18f
        private const val GAP_TOP = 48f
        private const val GRAIN_CAPACITY = 72
        private const val GRAINS_PER_PUFF = 2
        private const val STREAK_COLUMNS = 2

        /** Seeds of neighbouring object ids give nearly equal first draws; this factor spreads the seeds apart. */
        private const val SEED_SPREAD = 2654435761L
        private const val MIN_GRAIN_SPEED_X = 3.5f * ConstVals.PPM
        private const val WARM_UP_SECONDS = RiftSandGrains.LIFE
        private const val WARM_UP_STEP = 1f / 30f
        private val WIND = Facing.LEFT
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
                SandGrainArt.drawRowRun(
                    batch = drawer,
                    color = grains.variant[i].toInt(),
                    left = grains.x[i] - NES_PIXEL,
                    bottom = grains.y[i] - NES_PIXEL / 2f,
                    columns = STREAK_COLUMNS
                )
            }
            drawer.packedColor = packedColor
        }
    }

    private val bounds = GameRectangle()
    private val center = Vector2()
    private val rooms = ObjectSet<String>()
    private val random = LayoutRandom()
    private val creak = PumpworksWindowCreak(random)
    private val grains = DebrisPieces(GRAIN_CAPACITY)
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

        random.reseed((mapObjectId ?: 0) * SEED_SPREAD)
        creak.reset()
        grains.clear()
        timeToNextGrain = 0f

        windowSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
        repeat(ceil(WARM_UP_SECONDS / WARM_UP_STEP).toInt()) { update(WARM_UP_STEP) }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun onNesPixel(position: Float) = (position / NES_PIXEL).roundToInt() * NES_PIXEL

    private fun update(delta: Float) {
        creak.update(delta)
        windowSprite.setRegion(frames[creak.step])

        timeToNextGrain -= delta
        while (timeToNextGrain <= 0f) {
            repeat(GRAINS_PER_PUFF) { spawnGrain() }
            timeToNextGrain += creak.grainInterval / creak.step
        }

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
        grains.add(
            x = center.x,
            y = bounds.getY() + random.nextFloat(
                min = GAP_BOTTOM,
                max = GAP_TOP
            ),
            velocityX = WIND.value * random.nextFloat(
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
