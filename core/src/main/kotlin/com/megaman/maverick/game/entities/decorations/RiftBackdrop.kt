package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.gdxArrayOf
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
import com.megaman.maverick.game.entities.special.SandstormCalmDust
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.BlownDust
import com.megaman.maverick.game.weather.BlownDustDef
import com.megaman.maverick.game.weather.BlownDustKind
import kotlin.math.min

/**
 * A piece of hazy storm sky behind a rift in the rock, fixed to the world, with its own blown dust. Its map object is
 * the rect of the backdrop; `region` names its art (and its dust: rift B has a narrow opening and gets twice the
 * clusters), and `band` refers to a rect object whose rows are the rows of the opening, where the dust flies. The tiles
 * around the rect must be opaque: the dust is not clipped to the rect.
 *
 * Spawn it with `spawn_type=spawn_room` and list in `spawn_room` (comma list) each room where it shows; it culls itself
 * as [SandTrickle] does. It runs [WARM_UP_SECONDS] of dust at its spawn, so the rift is not empty when it shows.
 */
class RiftBackdrop(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "RiftBackdrop"
        const val BAND_KEY = "band"
        const val RIFT_A = "RiftHazeA"
        const val RIFT_B = "RiftHazeB"
        val BACKDROP_PRIORITY = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = -12
        )
        val DUST_PRIORITY = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = -11
        )
        private const val REGION_PREFIX = "Sky"
        private const val HAZE_FRAMES = 8
        private const val HAZE_FRAME_TIME = 0.15f
        private const val CLUSTER_CAPACITY = 32
        private const val CLUMP_CAPACITY = 4
        private const val WARM_UP_SECONDS = 2f
        private const val MAX_STEP = 1f / 30f
        private val RIFTS = gdxArrayOf(RIFT_A, RIFT_B)
        private val CLUSTER = BlownDustKind(
            width = SandstormCalmDust.CLUSTER.width,
            height = SandstormCalmDust.CLUSTER.height,
            minSpeed = 150f,
            maxSpeed = 260f,
            share = 1f,
            frameTime = 0f
        )
        private val CLUMP = BlownDustKind(
            width = SandstormCalmDust.CLUMP_SMALL.width,
            height = SandstormCalmDust.CLUMP_SMALL.height,
            minSpeed = 120f,
            maxSpeed = 190f,
            share = 1f,
            frameTime = SandstormCalmDust.CLUMP_SMALL.frameTime
        )
        private val CLUSTER_KINDS = Array<BlownDustKind>().apply {
            repeat(SandstormCalmDust.CLUSTER_VARIANTS) { add(CLUSTER) }
        }
        private val CLUSTERS = BlownDustDef(
            minInterval = 0.018f,
            maxInterval = 0.034f,
            minRiseSpeed = -14f,
            maxRiseSpeed = 14f,
            kinds = CLUSTER_KINDS
        )
        private val DENSE_CLUSTERS = BlownDustDef(
            minInterval = CLUSTERS.minInterval / 2f,
            maxInterval = CLUSTERS.maxInterval / 2f,
            minRiseSpeed = CLUSTERS.minRiseSpeed,
            maxRiseSpeed = CLUSTERS.maxRiseSpeed,
            kinds = CLUSTER_KINDS
        )
        private val CLUMPS = BlownDustDef(
            minInterval = 0.45f,
            maxInterval = 0.9f,
            minRiseSpeed = 0f,
            maxRiseSpeed = 0f,
            kinds = gdxArrayOf(CLUMP)
        )
        private val hazeFrames = ObjectMap<String, Array<TextureRegion>>()
    }

    private enum class RiftLayer { BACKDROP, DUST }

    private inner class RiftDustSprite(priority: DrawingPriority) : GameSprite(priority) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            clusters.draw(
                batch = drawer,
                originX = 0f,
                originY = 0f
            )
            clumps.draw(
                batch = drawer,
                originX = 0f,
                originY = 0f
            )
        }
    }

    private val bounds = GameRectangle()
    private val dustBand = GameRectangle()
    private val rooms = ObjectSet<String>()
    private var hazeTime = 0f
    private lateinit var frames: Array<TextureRegion>
    private lateinit var backdropSprite: GameSprite
    private lateinit var clusters: BlownDust
    private lateinit var clumps: BlownDust

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (hazeFrames.isEmpty) {
            for (i in 0 until RIFTS.size) {
                val name = RIFTS[i]
                val region = services.assets.getTextureRegion(
                    atlas = TextureAsset.SANDSTORM.source,
                    region = "$REGION_PREFIX/$name"
                )
                val split = region.splitAndFlatten(
                    rows = 1,
                    columns = HAZE_FRAMES,
                    out = Array()
                )
                hazeFrames.put(name, split)
            }
        }
        SandstormCalmDust.loadFrames(services.assets)
        super.init()
        clusters = BlownDust(
            random = services.random,
            capacity = CLUSTER_CAPACITY,
            frames = SandstormCalmDust.clusterFrames
        )
        clumps = BlownDust(
            random = services.random,
            capacity = CLUMP_CAPACITY,
            frames = gdxArrayOf(SandstormCalmDust.clumpSmallFrames)
        )
        backdropSprite = GameSprite(BACKDROP_PRIORITY.copy())
        addComponent(
            SpritesComponent(
                RiftLayer.BACKDROP pairTo backdropSprite,
                RiftLayer.DUST pairTo RiftDustSprite(DUST_PRIORITY.copy())
            )
        )
        addComponent(UpdatablesComponent({ delta -> updateRift(min(delta, MAX_STEP)) }))
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val roomNames = spawnProps.get(SpawnType.SPAWN_ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${SpawnType.SPAWN_ROOM}. Set ${ConstKeys.SPAWN_TYPE}=" +
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} each room where the rift shows, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        val region = spawnProps.get(ConstKeys.REGION, String::class)
        if (region == null || !hazeFrames.containsKey(region)) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$region. Set it to $RIFT_A or $RIFT_B."
        )
        frames = hazeFrames[region]

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        setDustBand(spawnProps)

        hazeTime = 0f
        backdropSprite.setRegion(frames[0])
        backdropSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())

        clusters.reset(
            def = if (region == RIFT_B) DENSE_CLUSTERS else CLUSTERS,
            wind = Facing.LEFT
        )
        clumps.reset(
            def = CLUMPS,
            wind = Facing.LEFT
        )
        clusters.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
        clumps.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun setDustBand(spawnProps: Properties) {
        val band = spawnProps.get(BAND_KEY)
        if (band !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $BAND_KEY=$band. Set it to an object property that refers to a rect object " +
                "whose rows are the rows of the rift's opening."
        )
        val rectangle = band.rectangle
        val bandTop = rectangle.y + rectangle.height
        if (rectangle.y < bounds.getY() || bandTop > bounds.getMaxY() || rectangle.height < CLUMP.height)
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has a $BAND_KEY rect (id=${band.properties.get(ConstKeys.ID)}) from " +
                    "y=${rectangle.y} to y=$bandTop. Make it at least ${CLUMP.height} px tall and inside the rift's " +
                    "rect, from y=${bounds.getY()} to y=${bounds.getMaxY()}."
            )
        dustBand.set(
            x = bounds.getX(),
            y = rectangle.y,
            width = bounds.getWidth(),
            height = rectangle.height
        )
    }

    private fun updateRift(delta: Float) {
        hazeTime += delta
        backdropSprite.setRegion(frames[(hazeTime / HAZE_FRAME_TIME).toInt() % HAZE_FRAMES])
        clusters.update(
            delta = delta,
            band = dustBand
        )
        clumps.update(
            delta = delta,
            band = dustBand
        )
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
