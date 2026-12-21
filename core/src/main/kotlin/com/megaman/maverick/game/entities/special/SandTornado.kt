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
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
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
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.behaviors.BehaviorType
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
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getFeetBlocks
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.isSensingAny
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class SandTornado(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "SandTornado"
        private const val LIFT = 10f
        private const val RANDOM_THROW_MIN_Y = 18f
        private const val RANDOM_THROW_MAX_Y = 26f
        private const val TOP_RELEASE_BOOST = 4f
        private const val PATROL_SPEED = 2f
        private const val SINE_FREQUENCY = 0.5f
        private const val GUST_DRIFT_SCALAR = 0.3f
        private const val COLLAPSE_DELAY = 0.3f
        private const val REGRAB_DELAY = 0.5f
        private const val FLING_DEPTH = 0.5f
        private const val CENTER_EASE_RATE = 10f
        private const val ENTRY_MAX_FALL_SPEED = 4f
        private const val ENTRY_MIN_FALL_SPEED = 1f
        private const val ENTRY_ACCELERATION = 12f
        private const val ENTRY_DEPTH = 1f
        private const val FEET_HEIGHT = 0.2f
        private const val THROW_SPEED_X = 15f
        private const val THROW_Y_KEY = "${ConstKeys.THROW}_${ConstKeys.Y}"
        private const val THROW_DIRECTION_KEY = "${ConstKeys.THROW}_${ConstKeys.DIRECTION}"
        private const val MIN_X_KEY = "${ConstKeys.MIN}_${ConstKeys.X}"
        private const val MAX_X_KEY = "${ConstKeys.MAX}_${ConstKeys.X}"
        private const val SINE_AMPLITUDE_KEY = "${ConstKeys.SINE}_${ConstKeys.AMPLITUDE}"
        private const val SINE_FREQUENCY_KEY = "${ConstKeys.SINE}_${ConstKeys.FREQUENCY}"
        const val BACK_LAYER = "back"
        const val FRONT_LAYER = "front"
        const val PUFF = "puff"
        val BACK_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, -1)
        val FRONT_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, 2)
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

        private fun tilesOf(height: Float) = ceil(height / ConstVals.PPM - 0.001f).toInt()

        private fun loadFrames(services: MegaServices, name: String, count: Int) {
            val region = services.assets.getTextureRegion(TextureAsset.SANDSTORM.source, name)
            regions.put(name, region.splitAndFlatten(1, count, Array()))
        }
    }

    private inner class SandTornadoLayerSprite(priority: DrawingPriority, layer: String) : GameSprite(priority) {

        private val forming = regions["$TAG/forming_$layer"]!!
        private val loopTop = regions["$TAG/loop_top_$layer"]!!
        private val loopMid = regions["$TAG/loop_mid_$layer"]!!
        private val loopMidAlt = regions["$TAG/loop_mid_alt_$layer"]!!
        private val loopBase = regions["$TAG/loop_base_$layer"]!!
        private val collapseTop = regions["$TAG/collapse_top_$layer"]!!
        private val collapseMid = regions["$TAG/collapse_mid_$layer"]!!
        private val collapseBase = regions["$TAG/collapse_base_$layer"]!!

        override fun draw(drawer: Batch) {
            if (hidden || look.stage == SandTornadoLookStage.HIDDEN) return
            val left = snap(column.getX() + column.getWidth() / 2f - FRAME_WIDTH / 2f)
            val bottom = snap(column.getY())
            val top = column.getMaxY()
            if (look.stage == SandTornadoLookStage.FORMING) {
                drawer.draw(forming[look.frame], left, bottom, FRAME_WIDTH, FRAME_HEIGHT)
                return
            }
            val looping = look.stage == SandTornadoLookStage.LOOP
            for (row in 0 until look.tiles) {
                val frames = when (look.partAt(row)) {
                    SandTornadoPart.BASE -> if (looping) loopBase else collapseBase
                    SandTornadoPart.MID -> if (looping) loopMid else collapseMid
                    SandTornadoPart.MID_ALT -> if (looping) loopMidAlt else collapseMid
                    SandTornadoPart.TOP -> if (looping) loopTop else collapseTop
                }
                val rowBottom = if (row == 0) bottom else snap(top - (look.columnTiles - row) * FRAME_HEIGHT)
                drawer.draw(frames[look.frame], left, rowBottom, FRAME_WIDTH, FRAME_HEIGHT)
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

    private enum class SandTornadoMode { GUST, STORM }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.PUSH_HAZARD_PHASE)

    private val column = GameRectangle()
    private val feetShape = GameRectangle()
    private var homeBottom = 0f
    private var growTime = 0f
    private var mode = SandTornadoMode.GUST
    private var stormId = 0
    private var zone: SandstormZone? = null
    private var lifeKnown = false
    private var active = false
    private val collapseTimer = Timer(COLLAPSE_DELAY)
    val look = SandTornadoLook()
    val activeColumn: GameRectangle?
        get() = if (active) column else null
    private val puffPosition = Vector2()
    private var puffTime = Float.MAX_VALUE

    private var lift = 0f
    private var throwY: Float? = null
    private var throwDirection: Facing? = null

    private var patrols = false
    private var patrolMinX = 0f
    private var patrolMaxX = 0f
    private var patrolSpeed = 0f
    private var patrolDirection = 1f
    private var patrolHomeX = 0f
    private var patrolDelay = 0f
    private var patrolActiveTime = 0f
    private var sineAmplitude = 0f
    private var sineFrequency = 0f

    private lateinit var riding: BooleanArray
    private lateinit var flung: BooleanArray
    private lateinit var topEntry: BooleanArray
    private lateinit var entrySinking: BooleanArray
    private lateinit var throwHeld: BooleanArray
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
                loadFrames(services, "$TAG/loop_mid_alt_$layer", SandTornadoLook.LOOP_FRAMES)
            }
            loadFrames(services, "Debris/DustPuff", PUFF_FRAMES)
        }
        super.init()
        val slots = services.players.capacity
        riding = BooleanArray(slots)
        flung = BooleanArray(slots)
        topEntry = BooleanArray(slots)
        entrySinking = BooleanArray(slots)
        throwHeld = BooleanArray(slots)
        regrabTimers = kotlin.Array(slots) { Timer(REGRAB_DELAY) }
        column.drawingColor = Color.ORANGE
        addComponent(defineBodyComponent())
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
        homeBottom = column.getY()
        growTime = 0f
        feetShape.setSize(
            width = column.getWidth(),
            height = FEET_HEIGHT * ConstVals.PPM
        )
        mode = readMode(spawnProps)
        stormId = readStormId(spawnProps)
        lift = spawnProps.getOrDefault(ConstKeys.LIFT, LIFT, Float::class) * ConstVals.PPM
        throwY = spawnProps.get(THROW_Y_KEY, Float::class)
        throwDirection = readThrowDirection(spawnProps)
        readPatrol(spawnProps)

        for (i in riding.indices) {
            riding[i] = false
            flung[i] = false
            topEntry[i] = false
            entrySinking[i] = false
            throwHeld[i] = false
            regrabTimers[i].setToEnd()
        }
        zone = null
        lifeKnown = false
        active = false
        collapseTimer.setToEnd()
        look.reset(tilesOf(column.getHeight()))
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
        if (event.key != EventType.PUSH_HAZARD_PHASE) return
        val eventZone = event.getProperty(ConstKeys.SOURCE)
        if (eventZone is SandstormZone && eventZone.mapObjectId == stormId) zone = eventZone
    }

    /** True for a body whose center is in the active column, and for a player in a throw of [THROW_DIRECTION_KEY]:
     *  the storm zone gives neither a push, which keeps the throw's x speed fixed. */
    fun holdsBody(body: IBody): Boolean {
        for (i in throwHeld.indices) if (throwHeld[i] && services.players.get(PlayerSlot(i))?.body === body) return true
        if (!active) return false
        return column.contains(body.getBounds(bodyBounds).getCenter(bodyCenter))
    }

    private fun readMode(spawnProps: Properties): SandTornadoMode {
        val value = spawnProps.get(ConstKeys.MODE)
        return when (value) {
            ConstKeys.GUST -> SandTornadoMode.GUST
            ConstKeys.STORM -> SandTornadoMode.STORM
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.MODE}=$value. Set it to ${ConstKeys.GUST} (active in the " +
                    "gust) or ${ConstKeys.STORM} (active from the gust until the dust clears)."
            )
        }
    }

    private fun readThrowDirection(spawnProps: Properties): Facing? {
        val value = spawnProps.get(THROW_DIRECTION_KEY) ?: return null
        return when (value) {
            ConstKeys.LEFT -> Facing.LEFT
            ConstKeys.RIGHT -> Facing.RIGHT
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has $THROW_DIRECTION_KEY=$value. Set it to ${ConstKeys.LEFT} or " +
                    "${ConstKeys.RIGHT}, or remove it for a throw that keeps the rider's own x speed."
            )
        }
    }

    private fun readStormId(spawnProps: Properties): Int {
        val storm = spawnProps.get(ConstKeys.STORM) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${ConstKeys.STORM}. A tornado lives only in a storm: add an object " +
                "property ${ConstKeys.STORM} that refers to its ${SandstormZone.TAG}."
        )
        if (storm !is RectangleMapObject || storm.name != SandstormZone.TAG) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has a ${ConstKeys.STORM} that is not a ${SandstormZone.TAG} rectangle. " +
                "Point ${ConstKeys.STORM} at the ${SandstormZone.TAG} object of its room."
        )
        return storm.properties.get(ConstKeys.ID, Int::class.java)!!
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
        patrolHomeX = column.getX()
        patrolDelay = spawnProps.getOrDefault(ConstKeys.DELAY, 0f, Float::class)
        patrolActiveTime = 0f
        sineAmplitude = spawnProps.getOrDefault(SINE_AMPLITUDE_KEY, 0f, Float::class) * ConstVals.PPM
        val frequency = spawnProps.getOrDefault(SINE_FREQUENCY_KEY, SINE_FREQUENCY, Float::class)
        sineFrequency = if (patrolDelay > 0f) max(1, (patrolDelay * frequency).roundToInt()) / patrolDelay else 0f
    }

    private fun learnPhaseOfSpawnedZone() {
        val entities = MegaGameEntities.getOfId(stormId).orderedItems()
        for (i in 0 until entities.size) {
            val entity = entities[i]
            if (entity !is SandstormZone) continue
            zone = entity
            return
        }
    }

    private fun isWanted(stormZone: SandstormZone) = when (mode) {
        SandTornadoMode.GUST -> stormZone.phase == StormPhase.GUST
        SandTornadoMode.STORM -> stormZone.phase == StormPhase.GUST ||
            (active && collapseTimer.isFinished() && stormZone.inGustTail &&
                !stormZone.isTailPast(column.getCenter(columnCenter).x))
    }

    private fun updateLife() {
        val stormZone = zone ?: return
        val wanted = isWanted(stormZone)
        if (!lifeKnown) {
            lifeKnown = true
            active = wanted
            return
        }
        if (wanted) {
            if (!active) look.startRise()
            active = true
            collapseTimer.setToEnd()
        } else if (active && collapseTimer.isFinished()) collapseTimer.reset()
    }

    /** The body updates off camera too: the default skips an ABSTRACT body there, which freezes the feet sense. */
    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = feetShape,
            bodyAttachmentPosition = Position.BOTTOM_CENTER
        )
        feetFixture.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.BLOCK }
        feetFixture.drawingColor = Color.GREEN
        body.addFixture(feetFixture)
        body.preProcess.put(ConstKeys.DEFAULT) {
            body.setPosition(
                x = column.getX(),
                y = column.getY()
            )
            body.setSize(
                width = column.getWidth(),
                height = column.getHeight()
            )
        }
        return BodyComponentCreator.create(
            entity = this,
            body = body,
            debugShapes = gdxArrayOf({ feetFixture }),
            doUpdate = { true }
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (services.levelState.roomTransition) return@UpdatablesComponent
        updateLife()
        updateCollapse(delta)
        updateGroundFollow(delta)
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
        val stormZone = zone ?: return false
        return stormZone.phase == StormPhase.TELEGRAPH && stormZone.stormVisible
    }

    private fun updateCollapse(delta: Float) {
        if (collapseTimer.isFinished()) return
        collapseTimer.update(delta)
        if (!collapseTimer.isFinished()) return
        GameLogger.debug(TAG, "updateCollapse(): collapsed")
        active = false
        restartPatrol()
        for (i in riding.indices) if (riding[i]) fling(i)
    }

    private fun updateGroundFollow(delta: Float) {
        if (body.isSensing(BodySense.FEET_ON_GROUND)) {
            growTime = 0f
            setColumnBottom(groundTop())
            return
        }
        val room = services.levelState.currentRoom ?: return
        val lowestBottom = min(homeBottom, room.rectangle.y)
        if (column.getY() <= lowestBottom) return
        growTime += delta
        while (growTime >= SandTornadoLook.RISE_STEP && column.getY() > lowestBottom) {
            growTime -= SandTornadoLook.RISE_STEP
            setColumnBottom(maxOf(column.getY() - ConstVals.PPM, lowestBottom))
        }
    }

    private fun groundTop(): Float {
        var top = -Float.MAX_VALUE
        val blocks = body.getFeetBlocks()
        for (block in blocks) top = maxOf(top, block.body.getMaxY())
        return min(top, homeBottom)
    }

    private fun setColumnBottom(bottom: Float) {
        val top = column.getMaxY()
        column.setY(bottom)
        column.setHeight(top - bottom)
        look.resize(tilesOf(column.getHeight()))
    }

    /** A collapse puts the column back at its spawn x, so the next forming and rise run the same path. */
    private fun restartPatrol() {
        if (!patrols) return
        column.setX(patrolHomeX)
        patrolDirection = 1f
        patrolActiveTime = 0f
    }

    /** The column holds still while it is not active. With a [ConstKeys.DELAY], it also stays near its spawn x for
     *  that many seconds after each rise, so a player can get in before the gust carries it away. In that time it
     *  sways [SINE_AMPLITUDE_KEY] tiles to each side. The sway frequency is rounded to whole cycles in the delay, so
     *  the sway ends at the spawn x moving right, and the patrol goes on from there. */
    private fun updatePatrol(delta: Float) {
        if (!patrols || !active) return
        if (patrolActiveTime < patrolDelay) {
            patrolActiveTime = min(patrolActiveTime + delta, patrolDelay)
            val phase = 2f * PI.toFloat() * sineFrequency * patrolActiveTime
            column.setX(patrolHomeX + sineAmplitude * sin(phase))
            return
        }
        var velocityX = patrolSpeed * patrolDirection
        val pushingZone = zone
        if (pushingZone != null && pushingZone.phase == StormPhase.GUST)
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
            if (throwHeld[i]) holdThrow(player, i)
            if (riding[i]) {
                if (!players.isLive(player)) release(i) else ride(player, i, delta)
            } else if (active && collapseTimer.isFinished() && regrabTimers[i].isFinished() && players.isLive(player) &&
                !player.isBehaviorActive(BehaviorType.AIR_DASHING) && !isRidingAnyTornado(player) &&
                column.contains(player.body.getBounds(bodyBounds).getCenter(bodyCenter))
            ) catch(player, i, delta)
        }
    }

    private fun isRidingAnyTornado(player: IPlayer) =
        player.getComponent(LocksComponent::class)?.getLockGroup(MegaLockGroup.MOVEMENT)
            ?.isLockedBy(MegaLockReason.SAND_TORNADO) == true

    private fun holdThrow(player: IPlayer, slot: Int) {
        val body = player.body
        if (!services.players.isLive(player) || player.isBehaviorActive(BehaviorType.AIR_DASHING) ||
            isRidingAnyTornado(player) || body.isSensingAny(
                BodySense.FEET_ON_GROUND,
                BodySense.SIDE_TOUCHING_BLOCK_LEFT,
                BodySense.SIDE_TOUCHING_BLOCK_RIGHT
            )
        ) {
            throwHeld[slot] = false
            return
        }
        body.physics.velocity.x = throwDirection!!.value * THROW_SPEED_X * ConstVals.PPM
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

    private fun catch(player: IPlayer, slot: Int, delta: Float) {
        GameLogger.debug(TAG, "catch(): player=$player")
        riding[slot] = true
        throwHeld[slot] = false
        val velocityY = player.body.physics.velocity.y
        val releaseDepth = min(FLING_DEPTH * ConstVals.PPM, column.getHeight() * 0.5f)
        topEntry[slot] = velocityY < 0f &&
            (bodyCenter.y >= column.getMaxY() - releaseDepth || bodyCenter.y - velocityY * delta >= column.getMaxY())
        entrySinking[slot] = topEntry[slot]
        if (topEntry[slot]) player.body.physics.velocity.y = velocityY.coerceIn(
            -ENTRY_MAX_FALL_SPEED * ConstVals.PPM,
            -ENTRY_MIN_FALL_SPEED * ConstVals.PPM
        )
        player.getComponent(BehaviorsComponent::class)?.reset()
        player.lock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)
        player.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.SAND_TORNADO)
        ride(player, slot, delta)
    }

    // TODO: the lift is up in the world, so a player under another gravity direction rides the wrong way; no storm
    //  room has another gravity (item 078i, #480)
    private fun ride(player: IPlayer, slot: Int, delta: Float) {
        if (player.isBehaviorActive(BehaviorType.AIR_DASHING)) {
            release(slot)
            return
        }

        val behaviors = player.getComponent(BehaviorsComponent::class)
        val behaviorLocks = player.getComponent(LocksComponent::class)?.getLockGroup(MegaLockGroup.BEHAVIORS)
        if (behaviorLocks?.isLockedExcept(MegaLockReason.SAND_TORNADO) == false &&
            behaviors?.getBehavior(BehaviorType.AIR_DASHING) != null &&
            !behaviors.isBehaviorAllowed(BehaviorType.AIR_DASHING)
        ) behaviors.setBehaviorAllowed(
            key = BehaviorType.AIR_DASHING,
            allowed = true
        )

        val body = player.body
        body.getBounds(bodyBounds).getCenter(bodyCenter)
        if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK)) {
            fling(slot)
            return
        }
        val releaseDepth = min(FLING_DEPTH * ConstVals.PPM, column.getHeight() * 0.5f)
        if (!topEntry[slot] && bodyCenter.y >= column.getMaxY() - releaseDepth) {
            fling(
                slot = slot,
                boost = TOP_RELEASE_BOOST
            )
            return
        }
        column.getCenter(columnCenter)
        body.physics.gravityOn = false
        var velocityY = lift
        if (topEntry[slot]) {
            val targetY = column.getMaxY() - min(ENTRY_DEPTH * ConstVals.PPM, column.getHeight() * 0.75f)
            if (entrySinking[slot] &&
                (bodyCenter.y <= targetY + 0.001f * ConstVals.PPM || body.isSensing(BodySense.FEET_ON_GROUND))
            ) entrySinking[slot] = false
            velocityY = body.physics.velocity.y + ENTRY_ACCELERATION * ConstVals.PPM * delta
            if (entrySinking[slot]) {
                velocityY = min(velocityY, -ENTRY_MIN_FALL_SPEED * ConstVals.PPM)
                if (delta > 0f) velocityY = maxOf(velocityY, (targetY - bodyCenter.y) / delta)
            } else {
                velocityY = velocityY.coerceAtMost(lift)
                if (velocityY > 0f) topEntry[slot] = false
            }
        }
        body.physics.velocity.set((columnCenter.x - bodyCenter.x) * CENTER_EASE_RATE, velocityY)
    }

    private fun fling(slot: Int, boost: Float = 0f) {
        val player = release(slot)
        if (player.isBehaviorActive(BehaviorType.AIR_DASHING)) return
        GameLogger.debug(TAG, "fling(): player=$player")
        regrabTimers[slot].reset()
        flung[slot] = true
        val releaseSpeed = throwY ?: services.random.nextFloat(RANDOM_THROW_MIN_Y, RANDOM_THROW_MAX_Y)
        player.body.physics.velocity.y = (releaseSpeed + boost) * ConstVals.PPM
        val direction = throwDirection ?: return
        throwHeld[slot] = true
        player.body.physics.velocity.x = direction.value * THROW_SPEED_X * ConstVals.PPM
    }

    private fun release(slot: Int): IPlayer {
        val player = services.players.get(PlayerSlot(slot))!!
        riding[slot] = false
        topEntry[slot] = false
        entrySinking[slot] = false
        player.unlock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)
        player.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.SAND_TORNADO)
        if (player.isBehaviorActive(BehaviorType.AIR_DASHING)) regrabTimers[slot].reset()
        else player.body.physics.gravityOn = true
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
