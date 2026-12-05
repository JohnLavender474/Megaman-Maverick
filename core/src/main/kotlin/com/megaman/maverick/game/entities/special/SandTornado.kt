package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

class SandTornado(services: MegaServices) : MegaGameEntity(services), ICullableEntity, IEventListener {

    companion object {
        const val TAG = "SandTornado"
        private const val LIFT = 10f
        private const val THROW_X = 7f
        private const val THROW_Y = 6f
        private const val PATROL_SPEED = 2f
        private const val GUST_DRIFT_SCALAR = 0.3f
        private const val COLLAPSE_DELAY = 0.3f
        private const val REGRAB_DELAY = 0.5f
        private const val FLING_DEPTH = 0.5f
        private const val CENTER_EASE_RATE = 10f
        private const val THROW_X_KEY = "${ConstKeys.THROW}_${ConstKeys.X}"
        private const val THROW_Y_KEY = "${ConstKeys.THROW}_${ConstKeys.Y}"
        private const val MIN_X_KEY = "${ConstKeys.MIN}_${ConstKeys.X}"
        private const val MAX_X_KEY = "${ConstKeys.MAX}_${ConstKeys.X}"
        const val CALM_FORMING_LEAD = 1.0f
        const val BACK_LAYER = "back"
        const val FRONT_LAYER = "front"
        const val PUFF = "puff"
        val BACK_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, -1)
        val FRONT_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, 1)
        val PUFF_PRIORITY = DrawingPriority(DrawingSection.FOREGROUND, 26)
        private const val FRAME_WIDTH = 2f * ConstVals.PPM
        private const val FRAME_HEIGHT = 1f * ConstVals.PPM
        private const val FORMING_FRAMES = 6
        private const val PUFF_FRAMES = 4
        private const val PUFF_SIZE = 1f * ConstVals.PPM
        private const val PUFF_FRAME_TIME = 0.06f
        private const val GRID = StormRoomMap.GAME_PX_PER_NES_PX
        private val regions = ObjectMap<String, Array<TextureRegion>>()

        private fun snap(value: Float) = floor(value / GRID) * GRID

        private fun loadFrames(services: MegaServices, name: String, count: Int) {
            val region = services.assets.getTextureRegion(TextureAsset.SANDSTORM.source, name)
            regions.put(name, region.splitAndFlatten(1, count, Array()))
        }
    }

    private inner class SandTornadoLayerSprite(priority: DrawingPriority, layer: String) : GameSprite(priority) {

        private val forming = regions["$TAG/forming_$layer"]!!
        private val loopTop = regions["$TAG/loop_top_$layer"]!!
        private val loopMid = regions["$TAG/loop_mid_$layer"]!!
        private val loopBase = regions["$TAG/loop_base_$layer"]!!
        private val collapseTop = regions["$TAG/collapse_top_$layer"]!!
        private val collapseMid = regions["$TAG/collapse_mid_$layer"]!!
        private val collapseBase = regions["$TAG/collapse_base_$layer"]!!

        override fun draw(drawer: Batch) {
            if (hidden || look.stage == SandTornadoLookStage.HIDDEN) return
            val left = snap(column.getX() + column.getWidth() / 2f - FRAME_WIDTH / 2f)
            val bottom = snap(column.getY())
            if (look.stage == SandTornadoLookStage.FORMING) {
                drawer.draw(forming[look.frame], left, bottom, FRAME_WIDTH, FRAME_HEIGHT)
                return
            }
            val looping = look.stage == SandTornadoLookStage.LOOP
            for (row in 0 until look.tiles) {
                val frames = when (look.partAt(row)) {
                    SandTornadoPart.BASE -> if (looping) loopBase else collapseBase
                    SandTornadoPart.MID -> if (looping) loopMid else collapseMid
                    SandTornadoPart.TOP -> if (looping) loopTop else collapseTop
                }
                drawer.draw(frames[look.frame], left, bottom + row * FRAME_HEIGHT, FRAME_WIDTH, FRAME_HEIGHT)
            }
        }
    }

    private inner class SandTornadoPuffSprite : GameSprite(PUFF_PRIORITY.copy()) {

        private val frames = regions["Debris/DustPuff"]!!

        override fun draw(drawer: Batch) {
            if (puffTime >= PUFF_FRAMES * PUFF_FRAME_TIME) return
            val frame = frames[min((puffTime / PUFF_FRAME_TIME).toInt(), PUFF_FRAMES - 1)]
            drawer.draw(frame, snap(puffPosition.x - PUFF_SIZE / 2f), snap(puffPosition.y), PUFF_SIZE, PUFF_SIZE)
        }
    }

    private enum class SandTornadoMode { ALWAYS, CALM, GUST }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.STORM_PHASE)

    private val column = GameRectangle()
    private var mode = SandTornadoMode.ALWAYS
    private var stormId: Int? = null
    private var zone: SandstormZone? = null
    private var phase: StormPhase? = null
    private var active = false
    private val collapseTimer = Timer(COLLAPSE_DELAY)
    val look = SandTornadoLook()
    val activeColumn: GameRectangle?
        get() = if (active) column else null
    private val puffPosition = Vector2()
    private var puffTime = Float.MAX_VALUE

    private var lift = 0f
    private var throwX = 0f
    private var throwY = 0f

    private var patrols = false
    private var patrolMinX = 0f
    private var patrolMaxX = 0f
    private var patrolSpeed = 0f
    private var patrolDirection = 1f

    private lateinit var riding: BooleanArray
    private lateinit var flung: BooleanArray
    private lateinit var regrabTimers: kotlin.Array<Timer>

    private val bodyBounds = GameRectangle()
    private val bodyCenter = Vector2()
    private val columnCenter = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            for (layer in arrayOf(BACK_LAYER, FRONT_LAYER)) {
                loadFrames(services, "$TAG/forming_$layer", FORMING_FRAMES)
                for (part in arrayOf("top", "mid", "base")) {
                    loadFrames(services, "$TAG/loop_${part}_$layer", SandTornadoLook.LOOP_FRAMES)
                    loadFrames(services, "$TAG/collapse_${part}_$layer", SandTornadoLook.COLLAPSE_FRAMES)
                }
            }
            loadFrames(services, "Debris/DustPuff", PUFF_FRAMES)
        }
        super.init()
        val slots = services.players.capacity
        riding = BooleanArray(slots)
        flung = BooleanArray(slots)
        regrabTimers = kotlin.Array(slots) { Timer(REGRAB_DELAY) }
        column.drawingColor = Color.ORANGE
        addComponent(defineUpdatablesComponent())
        addComponent(
            SpritesComponent(
                BACK_LAYER pairTo SandTornadoLayerSprite(BACK_PRIORITY.copy(), BACK_LAYER),
                FRONT_LAYER pairTo SandTornadoLayerSprite(FRONT_PRIORITY.copy(), FRONT_LAYER),
                PUFF pairTo SandTornadoPuffSprite()
            )
        )
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this))))
        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf<() -> IDrawableShape?>({ if (active) column else null }),
                debug = true
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        column.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        mode = readMode(spawnProps)
        stormId = readStormId(spawnProps)
        lift = spawnProps.getOrDefault(ConstKeys.LIFT, LIFT, Float::class) * ConstVals.PPM
        throwX = spawnProps.getOrDefault(THROW_X_KEY, THROW_X, Float::class) * ConstVals.PPM
        throwY = spawnProps.getOrDefault(THROW_Y_KEY, THROW_Y, Float::class) * ConstVals.PPM
        readPatrol(spawnProps)

        for (i in riding.indices) {
            riding[i] = false
            flung[i] = false
            regrabTimers[i].setToEnd()
        }
        zone = null
        phase = null
        active = mode == SandTornadoMode.ALWAYS
        collapseTimer.setToEnd()
        look.reset((column.getHeight() / ConstVals.PPM).roundToInt())
        puffTime = Float.MAX_VALUE

        services.events.addListener(this)
        learnPhaseOfSpawnedZone()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        for (i in riding.indices) if (riding[i]) release(i)
        zone = null
    }

    override fun onEvent(event: Event) {
        if (event.key != EventType.STORM_PHASE) return
        val eventZone = event.getProperty(ConstKeys.ENTITY, SandstormZone::class)!!
        if (stormId == null || eventZone.mapObjectId != stormId) return
        zone = eventZone
        onPhase(event.getProperty(ConstKeys.PHASE, StormPhase::class)!!)
    }

    fun holdsBody(body: IBody): Boolean {
        if (!active) return false
        return column.contains(body.getBounds(bodyBounds).getCenter(bodyCenter))
    }

    private fun readMode(spawnProps: Properties): SandTornadoMode {
        val value = spawnProps.get(ConstKeys.MODE)
        return when (value) {
            ConstKeys.ALWAYS -> SandTornadoMode.ALWAYS
            ConstKeys.CALM -> SandTornadoMode.CALM
            ConstKeys.GUST -> SandTornadoMode.GUST
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.MODE}=$value. Set it to ${ConstKeys.ALWAYS}, " +
                    "${ConstKeys.CALM} or ${ConstKeys.GUST}."
            )
        }
    }

    private fun readStormId(spawnProps: Properties): Int? {
        val storm = spawnProps.get(ConstKeys.STORM)
        if (storm == null) {
            if (mode == SandTornadoMode.ALWAYS) return null
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.MODE}=${mode.name.lowercase()} but no ${ConstKeys.STORM}. " +
                    "Add an object property ${ConstKeys.STORM} that refers to its ${SandstormZone.TAG}."
            )
        }
        if (storm !is RectangleMapObject || storm.name != SandstormZone.TAG) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has a ${ConstKeys.STORM} that is not a ${SandstormZone.TAG} rectangle. " +
                "Point ${ConstKeys.STORM} at the ${SandstormZone.TAG} object of its room."
        )
        return storm.properties.get(ConstKeys.ID, Int::class.java)
    }

    private fun readPatrol(spawnProps: Properties) {
        val min = spawnProps.get(MIN_X_KEY)
        val max = spawnProps.get(MAX_X_KEY)
        patrols = min != null || max != null
        if (!patrols) return
        if (min !is RectangleMapObject || max !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) needs both $MIN_X_KEY and $MAX_X_KEY as rectangle object references for a " +
                "patrol, or neither."
        )
        patrolMinX = min.rectangle.x
        patrolMaxX = max.rectangle.x
        if (patrolMinX > patrolMaxX) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $MIN_X_KEY right of $MAX_X_KEY. Swap the two references."
        )
        patrolSpeed = spawnProps.getOrDefault(ConstKeys.SPEED, PATROL_SPEED, Float::class) * ConstVals.PPM
        patrolDirection = 1f
    }

    private fun learnPhaseOfSpawnedZone() {
        val id = stormId ?: return
        val entities = MegaGameEntities.getOfId(id).orderedItems()
        for (i in 0 until entities.size) {
            val entity = entities[i]
            if (entity !is SandstormZone) continue
            zone = entity
            onPhase(entity.phase)
            return
        }
    }

    private fun onPhase(next: StormPhase) {
        val first = phase == null
        if (next == phase) return
        phase = next
        if (mode == SandTornadoMode.ALWAYS) return

        val wanted = when (mode) {
            SandTornadoMode.ALWAYS -> true
            SandTornadoMode.CALM -> next != StormPhase.GUST
            SandTornadoMode.GUST -> next == StormPhase.GUST
        }
        when {
            first || wanted -> {
                if (!first && wanted && !active) look.startRise()
                active = wanted
                collapseTimer.setToEnd()
            }
            active && collapseTimer.isFinished() -> collapseTimer.reset()
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (services.levelState.roomTransition) return@UpdatablesComponent
        updateCollapse(delta)
        updatePatrol(delta)
        updateRiders(delta)
        if (active) destroyProjectilesInside()
        look.update(
            delta,
            forming = isForming(),
            active = active,
            collapsing = !collapseTimer.isFinished(),
            collapseTime = collapseTimer.time
        )
        if (puffTime < Float.MAX_VALUE) puffTime += delta
    })

    private fun isForming(): Boolean {
        if (active) return false
        val stormZone = zone
        return when (mode) {
            SandTornadoMode.ALWAYS -> false
            SandTornadoMode.GUST -> phase == StormPhase.TELEGRAPH
            SandTornadoMode.CALM -> phase == StormPhase.GUST && stormZone != null &&
                stormZone.gustDuration - stormZone.timeInPhase <= CALM_FORMING_LEAD
        }
    }

    private fun updateCollapse(delta: Float) {
        if (collapseTimer.isFinished()) return
        collapseTimer.update(delta)
        if (!collapseTimer.isFinished()) return
        GameLogger.debug(TAG, "updateCollapse(): collapsed")
        active = false
        for (i in riding.indices) if (riding[i]) fling(i)
    }

    private fun updatePatrol(delta: Float) {
        if (!patrols) return
        var velocityX = patrolSpeed * patrolDirection
        val pushingZone = zone
        if (pushingZone != null && phase == StormPhase.GUST)
            velocityX += GUST_DRIFT_SCALAR * pushingZone.windVelocityX
        val x = (column.getX() + velocityX * delta).coerceIn(patrolMinX, patrolMaxX)
        if (x >= patrolMaxX) patrolDirection = -1f
        if (x <= patrolMinX) patrolDirection = 1f
        column.setX(x)
    }

    private fun updateRiders(delta: Float) {
        val players = services.players
        for (i in riding.indices) {
            regrabTimers[i].update(delta)
            val player = players.get(PlayerSlot(i)) ?: continue
            if (flung[i]) landPuff(player, i)
            if (riding[i]) {
                if (!players.isLive(player)) release(i) else ride(player, i)
            } else if (active && regrabTimers[i].isFinished() && players.isLive(player) &&
                column.contains(player.body.getBounds(bodyBounds).getCenter(bodyCenter))
            ) catch(player, i)
        }
    }

    private fun landPuff(player: IPlayer, slot: Int) {
        if (!services.players.isLive(player)) {
            flung[slot] = false
            return
        }
        if (!player.body.isSensing(BodySense.FEET_ON_GROUND)) return
        flung[slot] = false
        puffPosition.set(player.body.getBounds(bodyBounds).getCenter(bodyCenter).x, player.body.getY())
        puffTime = 0f
    }

    private fun catch(player: IPlayer, slot: Int) {
        GameLogger.debug(TAG, "catch(): player=$player")
        riding[slot] = true
        player.getComponent(BehaviorsComponent::class)?.reset()
        player.lock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)
        player.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.SAND_TORNADO)
        ride(player, slot)
    }

    // TODO: the lift is up in the world, so a player under another gravity direction rides the wrong way; no storm
    //  room has another gravity (item 078i, #480)
    private fun ride(player: IPlayer, slot: Int) {
        val body = player.body
        body.getBounds(bodyBounds).getCenter(bodyCenter)
        if (bodyCenter.y >= column.getMaxY() - FLING_DEPTH * ConstVals.PPM) {
            fling(slot)
            return
        }
        column.getCenter(columnCenter)
        body.physics.gravityOn = false
        body.physics.velocity.set((columnCenter.x - bodyCenter.x) * CENTER_EASE_RATE, lift)
    }

    private fun fling(slot: Int) {
        val player = release(slot)
        GameLogger.debug(TAG, "fling(): player=$player")
        player.body.physics.velocity.set(throwX, throwY)
        regrabTimers[slot].reset()
        flung[slot] = true
    }

    private fun release(slot: Int): IPlayer {
        val player = services.players.get(PlayerSlot(slot))!!
        riding[slot] = false
        player.unlock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)
        player.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.SAND_TORNADO)
        player.body.physics.gravityOn = true
        return player
    }

    private fun destroyProjectilesInside() {
        val projectiles = MegaGameEntities.getOfType(EntityType.PROJECTILE).orderedItems()
        for (i in 0 until projectiles.size) {
            val projectile = projectiles[i]
            if (projectile !is AbstractProjectile || !projectile.existenceState.liveAfterUpdate) continue
            if (column.overlaps(projectile.body.getBounds(bodyBounds))) projectile.destroy()
        }
    }

    override fun getType() = EntityType.SPECIAL
}
