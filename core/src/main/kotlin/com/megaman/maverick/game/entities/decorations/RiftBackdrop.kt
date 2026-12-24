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
import com.maverick.game.engine.common.random.LayoutRandom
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
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.weather.BlownDust
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.min

/**
 * A piece of storm sky behind a rift in the rock, fixed to the world, with its own blown dust. Its map object is the
 * rect of the backdrop (large openings use whole multiples of the doubled frame size).
 * `region` names its shape, [RIFT_A] or [RIFT_B] (rift B has a narrow opening and gets twice the
 * clusters), and `storm_level` (int, 0 to [RiftStormLevel.MAX], default [RiftStormLevel.MAX]) how hard the storm
 * outside blows: it picks the art of the shape, the dust and the grains ([RiftStormLevel]). `band` refers to a rect
 * object whose rows are the rows of the opening, where the dust flies. The tiles around the rect must be opaque: the
 * dust is not clipped to the rect. With `grains=true`, at storm levels 3 and 4 only, the wind also blows sand grains
 * out of the opening ([RiftSandGrains]), drawn in front of the tiles, which fade out a short way downwind; then `mouth`
 * refers to a polyline (in a layer with no builder, such as `storm_points`) drawn along the open crack of the art,
 * inside the rect, where the grains start. The grains come in bursts and lulls, seeded by the rift's object id, so
 * each rift keeps its own rhythm. A grain ends in a block that the rift's sensor, which spans the grains' reach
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
        const val STORM_LEVEL_KEY = "storm_level"
        const val RIFT_A = "RiftHazeA"
        const val RIFT_B = "RiftHazeB"

        /**
         * In front of the storm veil, which covers the whole view, also past its zone: a storm that fades out while the
         * camera pans into the rift's room would otherwise hide the rift.
         */
        val BACKDROP_PRIORITY = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = SandstormZone.VEIL_PRIORITY.value + 1
        )
        val DUST_PRIORITY = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = BACKDROP_PRIORITY.value + 1
        )
        private const val REGION_PREFIX = "Sky"
        private const val HAZE_FRAMES = 8
        private const val CLUSTER_CAPACITY = 32
        private const val CLUMP_CAPACITY = 4
        private const val WARM_UP_SECONDS = 2f
        private const val MAX_STEP = 1f / 30f
        private const val MOUTH_TOLERANCE = 1f
        private const val SENSOR_MARGIN_Y = 1f * ConstVals.PPM
        private val WIND = Facing.LEFT
        private val hazeFrames = ObjectMap<String, Array<TextureRegion>>()
    }

    private enum class RiftLayer { BACKDROP, DUST, GRAINS }

    private class RiftHazeSprite : GameSprite(BACKDROP_PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            val frameWidth = regionWidth * 2f
            val frameHeight = regionHeight * 2f
            if (width <= frameWidth && height <= frameHeight) {
                super.draw(drawer)
                return
            }
            var bottom = y
            while (bottom < y + height) {
                var left = x
                while (left < x + width) {
                    drawer.draw(this, left, bottom, frameWidth, frameHeight)
                    left += frameWidth
                }
                bottom += frameHeight
            }
        }
    }

    private inner class RiftDustSprite(priority: DrawingPriority) : GameSprite(priority) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            clusters.draw(
                batch = drawer,
                originX = 0f,
                originY = 0f
            )
            if (blowsClumps) clumps.draw(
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
    private var blowsClumps = false
    private var blowsGrains = false
    private lateinit var stormLevel: RiftStormLevel
    private val grainsRandom = LayoutRandom()
    private val blockBounds = GameRectangle()
    private lateinit var sensorFixture: Fixture
    private lateinit var frames: Array<TextureRegion>
    private lateinit var backdropSprite: GameSprite
    private lateinit var clusters: BlownDust
    private lateinit var clumps: BlownDust
    private lateinit var grains: RiftSandGrains

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (hazeFrames.isEmpty) for (level in 0..RiftStormLevel.MAX) {
            val levelTuning = RiftStormLevel.of(level)
            loadHazeFrames(levelTuning.hazeRegionA)
            loadHazeFrames(levelTuning.hazeRegionB)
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
        backdropSprite = RiftHazeSprite()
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
        if (region != RIFT_A && region != RIFT_B) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$region. Set it to $RIFT_A or $RIFT_B."
        )
        stormLevel = RiftStormLevel.ofMapValue(
            value = spawnProps.get(STORM_LEVEL_KEY),
            riftId = mapObjectId
        )
        frames = hazeFrames[if (region == RIFT_B) stormLevel.hazeRegionB else stormLevel.hazeRegionA]

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        setDustBand(spawnProps)

        hazeTime = 0f
        backdropSprite.setRegion(frames[0])
        backdropSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())

        clusters.reset(
            def = if (region == RIFT_B) stormLevel.denseClusters else stormLevel.clusters,
            wind = WIND
        )
        val clumpsDef = stormLevel.clumps
        blowsClumps = clumpsDef != null
        if (clumpsDef != null) clumps.reset(
            def = clumpsDef,
            wind = WIND
        )
        blowsGrains = spawnProps.getOrDefault(GRAINS_KEY, false, Boolean::class)
        val grainTuning = stormLevel.grains
        if (blowsGrains && grainTuning == null) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $GRAINS_KEY=true at $STORM_LEVEL_KEY=${stormLevel.level}, where the wind " +
                "blows no grains. Set $GRAINS_KEY=false, or $STORM_LEVEL_KEY to 3 or more."
        )
        setSensor(grainTuning?.reach ?: 0f)
        grainsRandom.reseed((mapObjectId ?: 0).toLong())
        if (grainTuning != null && blowsGrains) grains.reset(
            wind = WIND,
            mouth = mouthVertices(spawnProps),
            tuning = grainTuning
        )
        clusters.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
        if (blowsClumps) clumps.warmUp(
            seconds = WARM_UP_SECONDS,
            band = dustBand
        )
        if (blowsGrains) repeat((RiftSandGrains.LIFE / MAX_STEP).toInt()) { grains.update(MAX_STEP) }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun loadHazeFrames(name: String) {
        if (hazeFrames.containsKey(name)) return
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

    private fun setDustBand(spawnProps: Properties) {
        val band = spawnProps.get(BAND_KEY)
        if (band !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $BAND_KEY=$band. Set it to an object property that refers to a rect object " +
                "whose rows are the rows of the rift's opening."
        )
        val rectangle = band.rectangle
        val bandTop = rectangle.y + rectangle.height
        val minHeight = RiftStormLevel.CLUMP.height
        if (rectangle.y < bounds.getY() || bandTop > bounds.getMaxY() || rectangle.height < minHeight)
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has a $BAND_KEY rect (id=${band.properties.get(ConstKeys.ID)}) from " +
                    "y=${rectangle.y} to y=$bandTop. Make it at least $minHeight px tall and inside the rift's " +
                    "rect, from y=${bounds.getY()} to y=${bounds.getMaxY()}."
            )
        dustBand.set(
            x = bounds.getX(),
            y = rectangle.y,
            width = bounds.getWidth(),
            height = rectangle.height
        )
    }

    private fun setSensor(reach: Float) {
        body.set(bounds)
        sensorFixture.setActive(blowsGrains)
        (sensorFixture.rawShape as GameRectangle).setSize(
            width = bounds.getWidth() + reach,
            height = bounds.getHeight() + 2f * SENSOR_MARGIN_Y
        )
        sensorFixture.offsetFromBodyAttachment.set(WIND.value * reach / 2f, 0f)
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
        backdropSprite.setRegion(frames[(hazeTime / stormLevel.hazeFrameTime).toInt() % HAZE_FRAMES])
        clusters.update(
            delta = delta,
            band = dustBand
        )
        if (blowsClumps) clumps.update(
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
