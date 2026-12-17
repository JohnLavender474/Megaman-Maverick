package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.PolylineMapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.SandstormCalmDust
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.BlownDust
import com.megaman.maverick.game.weather.BlownDustDef
import com.megaman.maverick.game.weather.BlownDustKind
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver
import java.util.Random
import kotlin.math.min

/**
 * A piece of hazy storm sky behind a rift in the rock, fixed to the world, with its own blown dust. Its map object is
 * the rect of the backdrop; `region` names its art (and its dust: rift B has a narrow opening and gets twice the
 * clusters), and `band` refers to a rect object whose rows are the rows of the opening, where the dust flies. The tiles
 * around the rect must be opaque: the dust is not clipped to the rect. With `grains=true`, the wind also blows sand
 * grains out of the opening ([RiftSandGrains]), drawn in front of the tiles, which fade out a short way downwind; then
 * `mouth` refers to a polyline (in a layer with no builder, such as `storm_points`) drawn along the open crack of the
 * art, inside the rect, where the grains start. The grains come in bursts and lulls, seeded by the rift's object id,
 * so each rift keeps its own rhythm. A grain ends in a block that the rift's sensor, which spans the grains' reach
 * downwind, has touched.
 *
 * Spawn it with `spawn_type=spawn_room` and list in `spawn_room` (comma list) each room where it shows: the spawner
 * spawns it when the player enters one of those rooms, and it culls itself at the end of a transition, or at a room set
 * with no transition, into a room that the list does not hold, and at each level reset. It runs [WARM_UP_SECONDS] of
 * dust and grains at its spawn, so the rift is not empty when it shows.
 */
class RiftBackdrop(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity {

    companion object {
        const val TAG = "RiftBackdrop"
        const val BAND_KEY = "band"
        const val GRAINS_KEY = "grains"
        const val MOUTH_KEY = "mouth"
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
        private const val MOUTH_TOLERANCE = 1f
        private const val SENSOR_MARGIN_Y = 1f * ConstVals.PPM
        private val WIND = Facing.LEFT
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

    private enum class RiftLayer { BACKDROP, DUST, GRAINS }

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

    private inner class RiftGrainsSprite(priority: DrawingPriority) : GameSprite(priority) {

        override fun draw(drawer: Batch) {
            if (hidden || !blowsGrains) return
            val pieces = grains.grains
            if (pieces.count == 0) return
            val packedColor = drawer.packedColor
            val color = drawer.color
            val red = color.r
            val green = color.g
            val blue = color.b
            val alpha = color.a
            for (i in 0 until pieces.count) {
                drawer.setColor(red, green, blue, alpha * grains.alphaOf(i))
                SandGrainArt.drawRowRun(
                    batch = drawer,
                    color = pieces.variant[i].toInt(),
                    left = grains.streakLeftOf(i),
                    bottom = pieces.y[i] - SandGrainArt.SIZE / 2f,
                    columns = grains.streakNesPxOf(i)
                )
            }
            drawer.packedColor = packedColor
        }
    }

    private val bounds = GameRectangle()
    private val dustBand = GameRectangle()
    private val rooms = ObjectSet<String>()
    private var hazeTime = 0f
    private var blowsGrains = false
    private val grainsRandomSource = Random()
    private val grainsRandom = SeededRandom(grainsRandomSource)
    private val blockBounds = GameRectangle()
    private lateinit var sensorFixture: Fixture
    private lateinit var frames: Array<TextureRegion>
    private lateinit var backdropSprite: GameSprite
    private lateinit var clusters: BlownDust
    private lateinit var clumps: BlownDust
    private lateinit var grains: RiftSandGrains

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
        SandGrainArt.loadFrames(services.assets)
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
        grains = RiftSandGrains(grainsRandom)
        backdropSprite = GameSprite(BACKDROP_PRIORITY.copy())
        addComponent(
            SpritesComponent(
                RiftLayer.BACKDROP pairTo backdropSprite,
                RiftLayer.DUST pairTo RiftDustSprite(DUST_PRIORITY.copy()),
                RiftLayer.GRAINS pairTo RiftGrainsSprite(SandstormDecor.PRIORITY.copy())
            )
        )
        addComponent(defineBodyComponent())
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
            wind = WIND
        )
        clumps.reset(
            def = CLUMPS,
            wind = WIND
        )
        blowsGrains = spawnProps.getOrDefault(GRAINS_KEY, false, Boolean::class)
        setSensor()
        grainsRandomSource.setSeed((mapObjectId ?: 0).toLong())
        if (blowsGrains) grains.reset(
            wind = WIND,
            mouth = mouthVertices(spawnProps)
        )
        clusters.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
        clumps.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
        if (blowsGrains) repeat((RiftSandGrains.LIFE / MAX_STEP).toInt()) { grains.update(MAX_STEP) }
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

    private fun setSensor() {
        body.set(bounds)
        sensorFixture.setActive(blowsGrains)
        (sensorFixture.rawShape as GameRectangle).setSize(
            width = bounds.getWidth() + RiftSandGrains.REACH,
            height = bounds.getHeight() + 2f * SENSOR_MARGIN_Y
        )
        sensorFixture.offsetFromBodyAttachment.set(WIND.value * RiftSandGrains.REACH / 2f, 0f)
    }

    private fun mouthVertices(spawnProps: Properties): FloatArray {
        val mouth = spawnProps.get(MOUTH_KEY)
        if (mouth !is PolylineMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $GRAINS_KEY=true and $MOUTH_KEY=$mouth. Set $MOUTH_KEY to an object property " +
                "that refers to a polyline drawn along the open crack of the rift, inside the rift's rect."
        )
        val vertices = mouth.polyline.transformedVertices
        for (i in 0 until vertices.size / 2) {
            val x = vertices[i * 2]
            val y = vertices[i * 2 + 1]
            if (x < bounds.getX() - MOUTH_TOLERANCE || x > bounds.getMaxX() + MOUTH_TOLERANCE ||
                y < bounds.getY() - MOUTH_TOLERANCE || y > bounds.getMaxY() + MOUTH_TOLERANCE
            ) throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has a $MOUTH_KEY polyline (id=${mouth.properties.get(ConstKeys.ID)}) with " +
                    "the vertex x=$x, y=$y outside the rift's rect $bounds. Draw the polyline along the crack, " +
                    "inside the rect."
            )
        }
        return vertices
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
        if (blowsGrains) grains.update(delta)
    }

    /**
     * Trap: a [com.megaman.maverick.game.entities.blocks.Block] is culled out of the camera view, so the end of its
     * contact can mean "culled", not "gone". Its stop rect stays for the life of the rift; a block that has not touched
     * the sensor yet stops no grain.
     */
    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        sensorFixture = Fixture(
            body = body,
            type = FixtureType.CONSUMER
        )
        sensorFixture.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.BLOCK }
        sensorFixture.setReceiver(Receivers.CONSUMER) { state, fixture ->
            if (state == ProcessState.BEGIN) grains.addStop(fixture.getShape().getBoundingRectangle(blockBounds))
        }
        body.addFixture(sensorFixture)
        return BodyComponentCreator.create(
            entity = this,
            body = body
        )
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getRoomListCullingLogic(
                entity = this,
                rooms = rooms
            )
        )
    )

    override fun getType() = EntityType.DECORATION
}
