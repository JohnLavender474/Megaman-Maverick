package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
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

    private var lift = 0f
    private var throwX = 0f
    private var throwY = 0f

    private var patrols = false
    private var patrolMinX = 0f
    private var patrolMaxX = 0f
    private var patrolSpeed = 0f
    private var patrolDirection = 1f

    private lateinit var riding: BooleanArray
    private lateinit var regrabTimers: Array<Timer>

    private val bodyBounds = GameRectangle()
    private val bodyCenter = Vector2()
    private val columnCenter = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        val slots = services.players.capacity
        riding = BooleanArray(slots)
        regrabTimers = Array(slots) { Timer(REGRAB_DELAY) }
        column.drawingColor = Color.ORANGE
        addComponent(defineUpdatablesComponent())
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
            regrabTimers[i].setToEnd()
        }
        zone = null
        phase = null
        active = mode == SandTornadoMode.ALWAYS
        collapseTimer.setToEnd()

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
    })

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
            if (riding[i]) {
                if (!players.isLive(player)) release(i) else ride(player, i)
            } else if (active && regrabTimers[i].isFinished() && players.isLive(player) &&
                column.contains(player.body.getBounds(bodyBounds).getCenter(bodyCenter))
            ) catch(player, i)
        }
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
