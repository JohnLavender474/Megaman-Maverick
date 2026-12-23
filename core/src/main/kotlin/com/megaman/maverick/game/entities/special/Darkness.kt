package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedSetOf
import com.maverick.game.engine.common.objects.*
import com.maverick.game.engine.common.shapes.*
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.PicketJoe
import com.megaman.maverick.game.entities.enemies.ShieldAttacker
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.ExplosionOrb
import com.megaman.maverick.game.entities.explosions.SpreadExplosion
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.items.Life
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.projectiles.*
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.lights.DarknessGrid
import com.megaman.maverick.game.lights.LightConsumer
import com.megaman.maverick.game.lights.darkModeOnPlayerReady
import com.megaman.maverick.game.lights.darkModeOnRoomTransBegin
import com.megaman.maverick.game.lights.darkModeOnRoomTransEnd
import com.megaman.maverick.game.players.PlayerLight
import com.megaman.maverick.game.players.lightOrNull
import com.megaman.maverick.game.updatables.VisualUpdatesComponent
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.reflect.KClass
import kotlin.math.ceil

class Darkness(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener,
    IGameShapeOverlappable {

    companion object {
        const val TAG = "Darkness"

        private const val CAM_BOUNDS_BUFFER = 2f

        private const val DEFAULT_PPM_DIVISOR = 2

        private const val TILE_LIGHT_GLOW = "glow"
        private const val TILE_LIGHT_EXPOSED = "exposed"
        private const val TILE_LIGHT_GLOW_RADIUS = 0.5f
        private const val TILE_LIGHT_EXPOSED_RADIUS = 1f
        private const val TILE_LIGHT_RADIANCE = 1f

        private const val MEGAMAN_HALF_CHARGING_RADIUS = 3
        private const val MEGAMAN_HALF_CHARGING_RADIANCE = 1.25f
        private const val MEGAMAN_FULL_CHARGING_RADIUS = 4
        private const val MEGAMAN_FULL_CHARGING_RADIANCE = 1.5f

        private var region: TextureRegion? = null

        private val STANDARD_LIGHT_SOURCE = GamePair.of(2, 1.5f)
        private val BRIGHTER_LIGHT_SOURCE = GamePair.of(3, 2f)
        private val BRIGHTEST_LIGHT_SOURCE = GamePair.of(4, 2.5f)

        private val LIGHT_UP_ENTITIES = objectMapOf<KClass<out IBodyEntity>, (IBodyEntity) -> GamePair<Int, Float>>(
            // TODO: this light names Megaman only, so it misses X and Protoman (item 030)
            Megaman::class pairTo { STANDARD_LIGHT_SOURCE },
            Bullet::class pairTo { STANDARD_LIGHT_SOURCE },
            ProtoBuster::class pairTo { STANDARD_LIGHT_SOURCE },
            ChargedShot::class pairTo {
                it as ChargedShot
                if (it.fullyCharged) BRIGHTEST_LIGHT_SOURCE else BRIGHTER_LIGHT_SOURCE
            },
            ChargedShotExplosion::class pairTo {
                it as ChargedShotExplosion
                if (it.fullyCharged) BRIGHTEST_LIGHT_SOURCE else BRIGHTER_LIGHT_SOURCE
            },
            MoonScythe::class pairTo { BRIGHTEST_LIGHT_SOURCE },
            MagmaWave::class pairTo { BRIGHTEST_LIGHT_SOURCE },
            MagmaFlame::class pairTo { BRIGHTEST_LIGHT_SOURCE },
            Fireball::class pairTo { BRIGHTER_LIGHT_SOURCE },
            DuoBall::class pairTo { STANDARD_LIGHT_SOURCE },
            ArigockBall::class pairTo { STANDARD_LIGHT_SOURCE },
            CactusMissile::class pairTo { BRIGHTER_LIGHT_SOURCE },
            Explosion::class pairTo { BRIGHTER_LIGHT_SOURCE },
            ExplosionOrb::class pairTo { STANDARD_LIGHT_SOURCE },
            ShieldAttacker::class pairTo { BRIGHTER_LIGHT_SOURCE },
            SpreadExplosion::class pairTo { BRIGHTEST_LIGHT_SOURCE },
            PicketJoe::class pairTo { BRIGHTER_LIGHT_SOURCE },
            GreenPelletBlast::class pairTo { STANDARD_LIGHT_SOURCE },
            SlashWave::class pairTo { STANDARD_LIGHT_SOURCE },
            Life::class pairTo { STANDARD_LIGHT_SOURCE },
            ReactorShot::class pairTo { STANDARD_LIGHT_SOURCE }
        )
        private val LIGHT_UP_ENTITY_TYPES = orderedSetOf(
            EntityType.PROJECTILE, EntityType.EXPLOSION, EntityType.ENEMY, EntityType.HAZARD
        )

        private const val DEBUG_THRESHOLD_SECS = 0.025f

        private inline fun debugTime(start: Long, messageOnTooLong: (Float) -> String) {
            val end = System.currentTimeMillis()
            val totalTime = (end - start) / 1000f
            if (totalTime > DEBUG_THRESHOLD_SECS) GameLogger.debug(TAG, messageOnTooLong.invoke(totalTime))
        }
    }

    // a plain (identity-hashed) class rather than a data class: it is pooled, and a mutable data class's value-based
    // hashCode would move around as the instance's fields are mutated, which is exactly the hazard Pool's identity
    // map (see engine's Pool.kt) is meant to avoid. center is a fixed Vector2 that callers .set() into rather than
    // reassign, so this def never holds a reference into GameObjectPools' reclaimable Vector2 pool.
    private class LightSourceDef {
        val center = Vector2()
        var radius = 0
        var radiance = 0f

        override fun toString() = "LightSourceDef(center=$center, radius=$radius, radiance=$radiance)"
    }

    // The single sprite submitted to SpritesSystem each frame. It paints the whole visible tile window itself in
    // one draw() call instead of one GameSprite per tile, so SpritesSystem only ever has one drawable from this
    // entity to push through the priority queue. It stays inside the ordinary SpritesComponent (rather than the
    // entity submitting itself to the draw queue from its VisualUpdatesComponent) specifically so that it keeps
    // rendering, frozen at its last computed alphas, on the frames where VisualUpdatesSystem is turned off but
    // SpritesSystem is not - pause, heart/health tank pickups and health refills all do this (see LevelStateHandler,
    // PlayerStatsHandler). The boss-spawn health bar fill leaves VisualUpdatesSystem on, so the grid stays live there.
    // An inner class rather than a standalone one so it can read the grid live off the enclosing entity without any
    // per-frame field syncing.
    private inner class DarknessTileGrid : GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 5)) {

        override fun draw(drawer: Batch) {
            if (hidden) return

            val prevColor = drawer.packedColor
            val tileSize = grid.tileSize

            for (x in grid.minX..grid.maxX) for (y in grid.minY..grid.maxY) {
                val alpha = grid.alphaAt(x, y)
                if (alpha <= DarknessGrid.MIN_ALPHA) continue

                drawer.setColor(0f, 0f, 0f, alpha)
                drawer.draw(region!!, grid.worldX(x), grid.worldY(y), tileSize, tileSize)
            }

            drawer.packedColor = prevColor
        }
    }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.PLAYER_READY,
        EventType.BEGIN_ROOM_TRANS,
        EventType.SET_TO_ROOM_NO_TRANS,
        EventType.END_ROOM_TRANS,
        EventType.ADD_LIGHT_SOURCE
    )

    var key = -1
        private set

    private class TileLight {
        val center = Vector2()
        var radius = 0
    }

    private val rooms = ObjectSet<String>()
    private val lightSourceQueue = Array<LightSourceDef>()
    private val tileLights = Array<TileLight>()
    private var tileLightCount = 0

    private val grid = DarknessGrid()

    private lateinit var sprite: DarknessTileGrid
    private lateinit var lightSourcePool: Pool<LightSourceDef>

    private val bounds = GameRectangle()

    private var darkMode = false

    // true if any tile in last frame's visible window was above MIN_ALPHA. Together with darkMode this drives the
    // "nothing to draw" early-out: while a room is not dark, tiles only ever trend toward MIN_ALPHA, so once every
    // visible tile has reached it, no further per-frame work can change what's on screen until darkMode flips true
    // again - which is always re-checked at the top of every tick regardless of whether this flag is skipping work.
    private var anyTileLit = false

    private val reusableCircle = GameCircle()

    private val reusableEntitiesSet = ObjectSet<MegaGameEntity>()

    // queues a copy of each light of this darkness's key that the camera sees; the batch reuses its centers
    private val addLight = LightConsumer { keys, center, radius, radiance ->
        if (!keys.contains(key)) return@LightConsumer

        if (GameLogger.tagsToLog.contains(TAG))
            GameLogger.debug(TAG, "onEvent(): ADD_LIGHT_SOURCE: keys=$key")

        reusableCircle.setRadius(radius.toFloat()).setCenter(center)
        if (!reusableCircle.overlaps(services.gameCamera.getRotatedBounds())) return@LightConsumer

        val lightSourceDef = lightSourcePool.fetch()
        lightSourceDef.center.set(center)
        lightSourceDef.radius = radius
        lightSourceDef.radiance = radiance

        lightSourceQueue.add(lightSourceDef)

        // TODO: If MAX is specified and adding new light source exceeds MAX,
        //  then remove oldest element here...
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.BLACK)
        super.init()

        sprite = DarknessTileGrid()
        sprite.hidden = true
        addComponent(SpritesComponent(sprite))

        addComponent(defineVisualUpdatesComponent())

        lightSourcePool = Pool(startAmount = 0, supplier = { LightSourceDef() })
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        key = spawnProps.getOrDefault(ConstKeys.KEY, -1, Int::class)
        spawnProps.get(ConstKeys.ROOM, String::class)!!.split(",").forEach { t -> rooms.add(t) }
        GameLogger.debug(TAG, "onSpawn(): key=$key, rooms=$rooms")

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)

        val ppmDivisor =
            spawnProps.getOrDefault("${ConstKeys.PPM}_${ConstKeys.DIVISOR}", DEFAULT_PPM_DIVISOR, Int::class)
        val dividedPPM = ConstVals.PPM.toFloat() / ppmDivisor

        val maxAlpha = spawnProps.getOrDefault(
            "${ConstKeys.MAX}_${ConstKeys.ALPHA}",
            DarknessGrid.MAX_ALPHA,
            Float::class
        )
        require(maxAlpha in DarknessGrid.MIN_ALPHA..DarknessGrid.MAX_ALPHA) {
            "$TAG (id=$mapObjectId): max_alpha must be from 0 to 1: $maxAlpha"
        }
        val fadeRows = spawnProps.getOrDefault("${ConstKeys.FADE}_${ConstKeys.ROWS}", 0, Int::class)
        require(fadeRows >= 0) { "$TAG (id=$mapObjectId): fade_rows must be 0 or more tiles: $fadeRows" }

        grid.reset(
            bounds = bounds,
            dividedPPM = dividedPPM,
            maxAlpha = maxAlpha,
            fadeHeight = fadeRows * ConstVals.PPM.toFloat()
        )
        GameLogger.debug(TAG, "onSpawn(): rows=${grid.rows}, columns=${grid.columns}")

        loadTileLights()
        GameLogger.debug(TAG, "onSpawn(): tileLights=$tileLightCount")

        darkMode = false
        anyTileLit = false

        sprite.hidden = true
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        services.events.removeListener(this)

        rooms.clear()
        grid.clear()
        tileLightCount = 0

        drainLightSourceQueue()

        sprite.hidden = true
    }

    override fun onEvent(event: Event) {
        if (GameLogger.tagsToLog.contains(TAG)) GameLogger.debug(TAG, "onEvent(): event=$event")

        when (event.key) {
            EventType.PLAYER_READY -> {
                darkMode = darkModeOnPlayerReady(services.levelState.currentRoom?.name, rooms)
                GameLogger.debug(TAG, "onEvent(): PLAYER_READY: darkMode=$darkMode")
            }

            EventType.BEGIN_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS -> {
                val priorRoom = event.getProperty(ConstKeys.PRIOR, RectangleMapObject::class)?.name
                val newRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name

                val updated = darkModeOnRoomTransBegin(priorRoom, newRoom, rooms, darkMode)
                if (updated != darkMode) GameLogger.debug(
                    TAG,
                    "onEvent(): BEGIN_ROOM_TRANS/SET_TO_ROOM_NO_TRANS: light up all: " +
                        "event=$event, rooms=$rooms, newRoom=$newRoom"
                )
                darkMode = updated
            }

            EventType.END_ROOM_TRANS -> {
                val priorRoom = event.getProperty(ConstKeys.PRIOR, RectangleMapObject::class)?.name
                val newRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name

                val updated = darkModeOnRoomTransEnd(priorRoom, newRoom, rooms, darkMode)
                if (updated != darkMode) GameLogger.debug(
                    TAG,
                    "onEvent(): END_ROOM_TRANS: darken all: event=$event, rooms=$rooms, newRoom=$newRoom"
                )
                darkMode = updated
            }

            EventType.ADD_LIGHT_SOURCE -> services.lights.forEachLight(addLight)
        }
    }

    private fun tryToLightUp(entity: IGameEntity) {
        if (entity is IBodyEntity &&
            entity.body.getBounds().overlaps(bounds) &&
            LIGHT_UP_ENTITIES.containsKey(entity::class)
        ) {
            val lightSourceDef = lightSourcePool.fetch()

            LIGHT_UP_ENTITIES[entity::class].invoke(entity).let { (first, second) ->
                // .set() into the def's own Vector2 rather than storing the pooled reference directly, so the
                // pooled vector returned by getCenter() can be reclaimed normally instead of leaking
                lightSourceDef.center.set(entity.body.getCenter())
                lightSourceDef.radius = first * ConstVals.PPM
                lightSourceDef.radiance = second
            }

            lightSourceQueue.add(lightSourceDef)
        }
    }

    private fun loadTileLights() {
        tileLightCount = 0
        val map = services.levelState.tiledMapLoadResult!!.map
        val minCol = (bounds.getX() / ConstVals.PPM).toInt()
        val maxCol = ceil(bounds.getMaxX() / ConstVals.PPM).toInt() - 1
        val minRow = (bounds.getY() / ConstVals.PPM).toInt()
        val maxRow = ceil(bounds.getMaxY() / ConstVals.PPM).toInt() - 1
        for (layer in map.layers) {
            if (layer !is TiledMapTileLayer || !layer.isVisible) continue
            for (col in minCol..maxCol) for (row in minRow..maxRow) {
                val cell = layer.getCell(col, row) ?: continue
                val properties = cell.tile?.properties ?: continue
                val kind = properties.get(ConstKeys.LIGHT, String::class.java) ?: continue
                val kindRadius = when (kind) {
                    TILE_LIGHT_GLOW -> TILE_LIGHT_GLOW_RADIUS
                    TILE_LIGHT_EXPOSED -> TILE_LIGHT_EXPOSED_RADIUS
                    else -> throw IllegalStateException("Unknown tile light \"$kind\" at col=$col, row=$row")
                }
                val radius =
                    properties.get("${ConstKeys.LIGHT}_${ConstKeys.RADIUS}", Float::class.java) ?: kindRadius
                require(radius > 0f) { "Tile light_radius must be above 0 tiles: $radius at col=$col, row=$row" }
                var localX = properties.get("${ConstKeys.LIGHT}_${ConstKeys.X}", Float::class.java)!!
                var localY = ConstVals.PPM - properties.get("${ConstKeys.LIGHT}_${ConstKeys.Y}", Float::class.java)!!
                if (cell.rotation != TiledMapTileLayer.Cell.ROTATE_0) {
                    localX = ConstVals.PPM / 2f
                    localY = ConstVals.PPM / 2f
                }
                if (cell.flipHorizontally) localX = ConstVals.PPM - localX
                if (cell.flipVertically) localY = ConstVals.PPM - localY
                if (tileLightCount == tileLights.size) tileLights.add(TileLight())
                val tileLight = tileLights[tileLightCount++]
                tileLight.center.set(col * ConstVals.PPM + localX, row * ConstVals.PPM + localY)
                tileLight.radius = (radius * ConstVals.PPM).toInt()
            }
        }
    }

    private fun queueTileLights(camBounds: GameRectangle) {
        for (i in 0 until tileLightCount) {
            val tileLight = tileLights[i]
            reusableCircle.setRadius(tileLight.radius.toFloat()).setCenter(tileLight.center)
            if (!reusableCircle.overlaps(camBounds)) continue
            val lightSourceDef = lightSourcePool.fetch()
            lightSourceDef.center.set(tileLight.center)
            lightSourceDef.radius = tileLight.radius
            lightSourceDef.radiance = TILE_LIGHT_RADIANCE
            lightSourceQueue.add(lightSourceDef)
        }
    }

    private fun drainLightSourceQueue() {
        for (i in 0 until lightSourceQueue.size) lightSourcePool.free(lightSourceQueue[i])
        lightSourceQueue.clear()
    }

    private fun defineVisualUpdatesComponent() = VisualUpdatesComponent({ delta ->
        val camBounds = services.gameCamera.getRotatedBounds()
        camBounds.translate(-CAM_BOUNDS_BUFFER * ConstVals.PPM, -CAM_BOUNDS_BUFFER * ConstVals.PPM)
        camBounds.translateSize(2f * CAM_BOUNDS_BUFFER * ConstVals.PPM, 2f * CAM_BOUNDS_BUFFER * ConstVals.PPM)

        // Collecting and rasterizing light sources is skippable while the region is lit and every tile that was on
        // screen last step has already reached MIN_ALPHA, because a light can only ever *lower* a tile's alpha and
        // MIN_ALPHA is the floor: tiles on screen are already there, tiles a light reaches off screen are not drawn
        // and will snap when they next come into view, and tiles entering the window snap to MIN_ALPHA this very
        // step regardless. So the skipped work provably cannot change a drawn pixel.
        //
        // The tile walk itself is NOT skippable, and the light-source queue must still be drained either way:
        // onEvent keeps enqueuing regardless of darkMode (ambient energy items, for one), so leaving the queue
        // alone would grow it and starve its pool without bound.
        if (darkMode || anyTileLit) {
            val entities = MegaGameEntities.getOfTypes(reusableEntitiesSet, LIGHT_UP_ENTITY_TYPES)
            entities.forEach { entity -> tryToLightUp(entity) }
            entities.clear()

            queueTileLights(camBounds)

            players.forEach { player ->
                if (player.inPlay && player.body.getBounds().overlaps(bounds)) {
                    val lightSourceDef = lightSourcePool.fetch()
                    lightSourceDef.center.set(player.body.getCenter())

                    when (player.lightOrNull ?: PlayerLight.STANDARD) {
                        PlayerLight.FULL_CHARGE -> {
                            lightSourceDef.radius = MEGAMAN_FULL_CHARGING_RADIUS * ConstVals.PPM
                            lightSourceDef.radiance = MEGAMAN_FULL_CHARGING_RADIANCE
                        }
                        PlayerLight.HALF_CHARGE, PlayerLight.JETPACK -> {
                            lightSourceDef.radius = MEGAMAN_HALF_CHARGING_RADIUS * ConstVals.PPM
                            lightSourceDef.radiance = MEGAMAN_HALF_CHARGING_RADIANCE
                        }
                        PlayerLight.STANDARD -> {
                            lightSourceDef.radius = STANDARD_LIGHT_SOURCE.first * ConstVals.PPM
                            lightSourceDef.radiance = STANDARD_LIGHT_SOURCE.second
                        }
                    }

                    lightSourceQueue.add(lightSourceDef)
                }
            }

            val beaming = services.levelState.megamanBeam
            if (beaming) {
                val beamCenter =
                    services.levelState.megamanBeamCenter

                if (beamCenter != null) {
                    val lightSourceDef = lightSourcePool.fetch()

                    lightSourceDef.center.set(beamCenter)
                    lightSourceDef.radius = MEGAMAN_FULL_CHARGING_RADIUS * ConstVals.PPM
                    lightSourceDef.radiance = MEGAMAN_FULL_CHARGING_RADIANCE

                    lightSourceQueue.add(lightSourceDef)
                }
            }

            for (i in 0 until lightSourceQueue.size) {
                val lightSourceDef = lightSourceQueue[i]

                val startTime = System.currentTimeMillis()
                grid.applyLight(lightSourceDef.center, lightSourceDef.radius, lightSourceDef.radiance)
                debugTime(startTime) {
                    "update(): updating light source took too long: time=$it, light=$lightSourceDef"
                }
            }
        }

        drainLightSourceQueue()

        anyTileLit = grid.step(camBounds, darkMode, delta)

        // a fully transparent quad draws nothing, so skipping the draw outright when the whole window is clear is
        // the same picture for less work
        sprite.hidden = !anyTileLit
    })

    override fun overlaps(shape: IGameShape2D) = this.bounds.overlaps(shape)

    override fun getType() = EntityType.SPECIAL
}
