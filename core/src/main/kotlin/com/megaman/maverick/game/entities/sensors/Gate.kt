package com.megaman.maverick.game.entities.sensors

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.playPhase
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.RoomTransitionEventKeys
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint

class Gate(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IAudioEntity, ISpritesEntity, IEventListener,
    Resettable, IDirectional {

    companion object {
        const val TAG = "Gate"
        private const val DURATION = 0.5f
        private const val MAX_MEGA_MAN_DIST = 10f
        private val animDefs = objectMapOf(
            GateState.OPENABLE pairTo AnimationDef(),
            GateState.OPENING pairTo AnimationDef(1, 5, 0.1f, false),
            GateState.OPEN pairTo AnimationDef(),
            GateState.CLOSING pairTo AnimationDef(1, 5, 0.1f, false),
            GateState.CLOSED pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = GateType.entries.map { type ->
            GateState.entries.map { state -> "${type.name.lowercase()}/${state.name.lowercase()}" }.toTypedArray()
        }.toTypedArray()

        private fun animationKey(type: GateType, state: GateState) = ANIMATION_KEYS[type.ordinal][state.ordinal]
    }

    private enum class GateState { OPENABLE, OPENING, OPEN, CLOSING, CLOSED }

    enum class GateType { STANDARD }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.LEVEL_RESET,
        EventType.END_ROOM_TRANS,
        EventType.UNLOCK_GATE,
        EventType.PLAYER_RETURNED_TO_CHECKPOINT
    )
    override lateinit var direction: Direction

    // The camera manager for rooms uses a very naive approach to determining which direction to transition the camera
    // to when transitioning between rooms. This is an override in case that logic is faulty for the given gate.
    private var transDirection: Direction? = null

    private lateinit var type: GateType
    private lateinit var state: GateState

    private lateinit var nextRoomKey: String
    private var unlockKey: String? = null

    private val center = Vector2()
    private val timer = Timer(DURATION)

    private var triggerable = true
    private val touchedThisFrame = ObjectSet<IPlayer>()
    private var resettable = false
    private var showCloseEvent = true
    private var transitionFinished = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.GATES.source)
            GateType.entries.forEach { type ->
                val prefix = type.name.lowercase()
                GateState.entries.forEach { state ->
                    val regionKey = state.name.lowercase()
                    val fullKey = "$prefix/$regionKey"
                    val region = atlas.findRegion(fullKey)
                    regions.put(fullKey, region)
                }
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        center.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter())

        val directionString = spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.LEFT, String::class)
        direction = Direction.valueOf(directionString.uppercase())

        val typeString = spawnProps.getOrDefault(ConstKeys.TYPE, ConstKeys.STANDARD, String::class)
        type = GateType.valueOf(typeString.uppercase())

        nextRoomKey = spawnProps.get(ConstKeys.ROOM, String::class)!!

        // A gate with a boss key or a gauntlet key stays locked until an UNLOCK_GATE event with the same key. Boss keys
        // and gauntlet keys share one namespace in a level.
        val bossKey = spawnProps.get("${ConstKeys.BOSS}_${ConstKeys.KEY}", String::class)
        val gauntletKey = spawnProps.get("${ConstKeys.GAUNTLET}_${ConstKeys.KEY}", String::class)
        if (bossKey != null && gauntletKey != null) throw IllegalStateException(
            "Gate to room $nextRoomKey (map object id=$mapObjectId) has both boss_key=$bossKey and " +
                "gauntlet_key=$gauntletKey: keep only one of the two properties"
        )
        unlockKey = bossKey ?: gauntletKey
        triggerable = spawnProps.getOrDefault(ConstKeys.TRIGGER, isUnlockedByDefault(), Boolean::class)

        resettable = spawnProps.getOrDefault(ConstKeys.RESET, true, Boolean::class)
        showCloseEvent = spawnProps.getOrDefault(ConstKeys.CLOSE, true, Boolean::class)

        transDirection = when {
            spawnProps.containsKey("${ConstKeys.TRANS}_${ConstKeys.DIRECTION}") -> {
                Direction.valueOf(
                    spawnProps.get("${ConstKeys.TRANS}_${ConstKeys.DIRECTION}", String::class)!!.uppercase()
                )
            }

            else -> null
        }

        reset()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.LEVEL_RESET -> {
                GameLogger.debug(TAG, "onEvent(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, LEVEL_RESET")
                if (resettable) reset()
            }

            EventType.END_ROOM_TRANS -> {
                val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!

                if (nextRoomKey == room.name) {
                    GameLogger.debug(
                        TAG,
                        "onEvent(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, nextRoomKey=$nextRoomKey: END_ROOM_TRANS"
                    )

                    transitionFinished = true
                }
            }

            EventType.UNLOCK_GATE -> {
                val key = event.getProperty(ConstKeys.KEY, String::class)

                if (unlockKey != null && unlockKey == key) {
                    GameLogger.debug(
                        TAG,
                        "onEvent(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, UNLOCK_GATE: key=$key"
                    )

                    triggerable = true
                }
            }

            EventType.PLAYER_RETURNED_TO_CHECKPOINT -> if (
                resettable && state.equalsAny(GateState.CLOSING, GateState.CLOSED)
            ) {
                GameLogger.debug(
                    TAG,
                    "onEvent(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, PLAYER_RETURNED_TO_CHECKPOINT: reopen"
                )

                if (state == GateState.CLOSING) {
                    timer.reset()
                    services.events.submitEvent(Event(EventType.GATE_FINISH_CLOSING))
                }
                state = GateState.OPENABLE
                transitionFinished = false
            }
        }
    }

    override fun reset() {
        GameLogger.debug(TAG, "reset(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId")

        timer.reset()
        state = GateState.OPENABLE
        transitionFinished = false
        triggerable = isUnlockedByDefault()
        touchedThisFrame.clear()
    }

    fun markTouched(player: IPlayer) {
        touchedThisFrame.add(player)
    }

    private fun isUnlockedByDefault() = unlockKey == null

    private fun everyArrivingPlayerTouched(): Boolean {
        var arrivingTouched = false
        players.forEach { player ->
            val arriving = player.existenceState.liveAfterUpdate && player.playPhase != PlayPhase.POST_PLAY
            if (!arriving) return@forEach
            if (!touchedThisFrame.contains(player)) return false
            arrivingTouched = true
        }
        return arrivingTouched
    }

    // TODO: a vertical gate pans each player only on its axis once a later phase of the shared screen adds the y
    //  branch (item 047, ticket #87)
    private fun pansOnItsAxis() = direction.isHorizontal() && transDirection?.isHorizontal() != false

    private fun trigger() {
        GameLogger.debug(TAG, "trigger(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId")

        state = GateState.OPENING
        services.audio.playSound(SoundAsset.BOSS_DOOR_SOUND, false)
        services.events.submitEvent(Event(EventType.GATE_INIT_OPENING))
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        if (state == GateState.OPENABLE && triggerable && everyArrivingPlayerTouched()) trigger()
        // TODO: the set is cleared per frame, not per world step; in a frame with 2 or more steps, a player who leaves
        //  in one step and a partner who arrives in a later step both count (item 047, branch 047k, ticket #87)
        touchedThisFrame.clear()

        if (state == GateState.OPENING) {
            timer.update(it)
            if (timer.isFinished()) {
                GameLogger.debug(TAG, "update(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, OPEN")

                timer.reset()
                state = GateState.OPEN
                services.events.submitEvent(Event(EventType.GATE_FINISH_OPENING))
                services.events.submitEvent(
                    Event(
                        EventType.NEXT_ROOM_REQ, props(
                            ConstKeys.ROOM pairTo nextRoomKey,
                            "${ConstKeys.TRANS}_${ConstKeys.DIRECTION}" pairTo transDirection,
                            RoomTransitionEventKeys.AXIS_ONLY pairTo pansOnItsAxis()
                        )
                    )
                )
            }
        }

        if (state == GateState.OPEN) {
            if (transitionFinished) {
                GameLogger.debug(TAG, "update(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, CLOSING")

                transitionFinished = false
                state = GateState.CLOSING
                if (showCloseEvent) requestToPlaySound(SoundAsset.BOSS_DOOR_SOUND, false)
                services.events.submitEvent(Event(EventType.GATE_INIT_CLOSING))
            }
        }

        if (state == GateState.CLOSING) {
            timer.update(it)
            if (timer.isFinished()) {
                GameLogger.debug(TAG, "update(): nextRoomKey=$nextRoomKey, mapObjectId=$mapObjectId, CLOSED")

                timer.reset()
                state = GateState.CLOSED
                services.events.submitEvent(Event(EventType.GATE_FINISH_CLOSING))
            }
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val gateFixture = Fixture(body, FixtureType.GATE, GameRectangle())
        gateFixture.attachedToBody = false
        body.addFixture(gateFixture)
        gateFixture.drawingColor = Color.WHITE
        debugShapes.add { gateFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val size = GameObjectPools.fetch(Vector2::class)
            when {
                direction.isHorizontal() -> {
                    size.x = 2f
                    size.y = 3f
                }
                else -> {
                    size.x = 3f
                    size.y = 2f
                }
            }
            size.scl(ConstVals.PPM.toFloat())
            body.setSize(size.x, size.y)
            body.setCenter(center)

            val gate = gateFixture.rawShape as GameRectangle
            val gateSize = GameObjectPools.fetch(Vector2::class)
            when {
                direction.isHorizontal() -> {
                    gateSize.x = 1f
                    gateSize.y = 1.5f
                }
                else -> {
                    // TODO: UP and DOWN gates in co-op are not yet as the owner wants; co-op levels avoid them (item 170)
                    gateSize.x = if (services.rules.spawnGateBlocks) 3f else 1.5f
                    gateSize.y = 1f
                }
            }
            gateSize.scl(ConstVals.PPM.toFloat())
            gate.setSize(gateSize)

            val position = DirectionPositionMapper.getPosition(direction)
            gate.positionOnPoint(body.getPositionPoint(position), position)

            // If the distance between every player and the Gate is too far, then
            // set the Gate's body and fixtures to inactive as an optimization.
            // This assumes that ONLY a player can ever make contact with a Gate.
            val active = players.anyLive {
                body.getBounds().getCenter().dst(it.body.getBounds().getCenter())
                    .lessThan(MAX_MEGA_MAN_DIST * ConstVals.PPM)
            }
            body.physics.collisionOn = active
            body.forEachFixture { fixture -> fixture.setActive(active) }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            doUpdate = { true }
        )
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
                .also { sprite -> sprite.setSize(2f * ConstVals.PPM, 3f * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            val hidden = state == GateState.OPEN ||
                (!showCloseEvent && state.equalsAny(GateState.CLOSING, GateState.CLOSED))
            sprite.hidden = hidden

            sprite.setOriginCenter()
            val rotation = when (direction) {
                Direction.UP, Direction.DOWN -> 90f
                Direction.LEFT, Direction.RIGHT -> 0f
            }
            sprite.rotation = rotation

            sprite.setCenter(body.getCenter())
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    animationKey(
                        type = type,
                        state = state
                    )
                }
                .applyToAnimations { animations ->
                    GateType.entries.forEach { type ->
                        animDefs.forEach { entry ->
                            val def = entry.value

                            val fullKey = animationKey(
                                type = type,
                                state = entry.key
                            )

                            val animation = Animation(regions[fullKey], def.rows, def.cols, def.durations, def.loop)
                            animations.put(fullKey, animation)
                        }
                    }
                }
                .build()
        )
        .build()

    override fun getType() = EntityType.SENSOR
}
