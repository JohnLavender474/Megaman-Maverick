package com.megaman.maverick.game.screens.levels

import com.megaman.maverick.game.screens.ScreenEnum
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.behaviors.BehaviorsSystem
import com.maverick.game.engine.camera.CameraFollow
import com.maverick.game.engine.camera.CameraRoomTransition
import com.maverick.game.engine.camera.CameraShake
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.roundXYToWholeUnits
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.objects.InsertionOrderPriorityQueue
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sorting.IComparableDrawable
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionSystem
import com.maverick.game.engine.pathfinding.AsyncPathfindingSystem
import com.maverick.game.engine.pathfinding.SimplePathfindingSystem
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.players.any
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLevelScreen
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoader
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.container.IWorldContainer
import com.maverick.game.engine.world.container.LooseQuadtreeWorldContainer
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstFuncs
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.drawables.backgrounds.Background
import com.megaman.maverick.game.drawables.fonts.CachedIntText
import com.megaman.maverick.game.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.depleteHealth
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.hazards.ViewEdgeHazard
import com.megaman.maverick.game.players.weapons
import com.megaman.maverick.game.entities.megaman.constants.MegaHealthTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.pathfinding.ground.GroundGraphBuilder
import com.megaman.maverick.game.entities.sensors.Gate
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.RoomTransitionEventKeys
import com.megaman.maverick.game.fights.FightDirector
import com.megaman.maverick.game.fights.FightPlans
import com.megaman.maverick.game.input.SystemButton
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.levels.LevelState
import com.maverick.game.engine.camera.CameraDrawOffset
import com.maverick.game.engine.camera.CameraSubject
import com.megaman.maverick.game.screens.levels.camera.CameraEdgeBlocks
import com.maverick.game.engine.camera.CameraLimitStage
import com.maverick.game.engine.camera.CameraRoomBounds
import com.megaman.maverick.game.screens.levels.camera.CameraRoomClamp
import com.megaman.maverick.game.screens.levels.camera.CameraRoomScan
import com.megaman.maverick.game.screens.levels.camera.CameraScroll
import com.megaman.maverick.game.screens.levels.camera.CameraScrollSection
import com.megaman.maverick.game.screens.levels.camera.CameraRoomExits
import com.megaman.maverick.game.screens.levels.camera.CameraViewEdges
import com.megaman.maverick.game.screens.levels.camera.CameraZone
import com.megaman.maverick.game.screens.levels.camera.CameraZones
import com.megaman.maverick.game.screens.levels.camera.PlayersCameraSubject
import com.megaman.maverick.game.screens.levels.camera.PlayersFocus
import com.megaman.maverick.game.screens.levels.camera.isPastCameraEdge
import com.megaman.maverick.game.screens.levels.camera.PartnerSpot
import com.megaman.maverick.game.screens.levels.camera.WarpSpotTest
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleFall
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleOutlet
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleOutlets
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleShaftView
import com.megaman.maverick.game.screens.levels.events.BossSpawnEventHandler
import com.megaman.maverick.game.screens.levels.events.EndLevelEventHandler
import com.megaman.maverick.game.screens.levels.respawn.BeamDown
import com.megaman.maverick.game.screens.levels.respawn.BeamInView
import com.megaman.maverick.game.screens.levels.respawn.DeathFadeOut
import com.megaman.maverick.game.screens.levels.respawn.RespawnContext
import com.megaman.maverick.game.screens.levels.respawn.RespawnRoutine
import com.megaman.maverick.game.screens.levels.respawn.SlotRespawn
import com.megaman.maverick.game.screens.levels.spawns.PlayerCheckpointManager
import com.megaman.maverick.game.screens.levels.spawns.slotSpawnProps
import com.megaman.maverick.game.screens.levels.stats.BossHealthHandler
import com.megaman.maverick.game.screens.levels.stats.PlayerStatsHandler
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuildersParams
import com.megaman.maverick.game.screens.menus.level.LevelPauseScreen
import com.megaman.maverick.game.spawns.ISpawner
import com.megaman.maverick.game.spawns.SpawnsManager
import com.megaman.maverick.game.state.SlotRespawnRule
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toCameraDirection
import com.megaman.maverick.game.utils.extensions.toProps
import com.megaman.maverick.game.utils.interfaces.IShapeDebuggable
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.wrap.isWrapRoom
import com.megaman.maverick.game.entities.megamanx.MegamanX
import com.megaman.maverick.game.controllers.SelectButtonAction

class MegaLevelScreen(private val game: MegamanMaverickGame) :
    TiledMapLevelScreen(game.batch, TiledMapLoader(game.assets)), Initializable, IEventListener, IShapeDebuggable,
    Resettable {

    companion object {
        const val TAG = "MegaLevelScreen"
        const val MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG = "MegaLevelScreenEventListener"
        private const val DRAW_CAMERA_SECTIONS = false
        private const val ROOM_DISTANCE_ON_TRANSITION = 2f
        private const val TRANSITION_SCANNER_SIZE = 5f
        private const val CHECKPOINT_TIMER = 2f
        private const val CHECKPOINT_ALPHA_DELAY = 1.5f
    }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.GAME_PAUSE,
        EventType.GAME_RESUME,

        EventType.PLAYER_JUST_DIED,
        EventType.PLAYER_IN_BLACK_HOLE,

        EventType.ADD_PLAYER_HEALTH,
        EventType.ADD_WEAPON_ENERGY,
        EventType.ADD_CURRENCY,
        EventType.ATTAIN_HEART_TANK,
        EventType.ATTAIN_HEALTH_TANK,

        EventType.NEXT_ROOM_REQ,
        EventType.GATE_INIT_OPENING,
        EventType.GATE_INIT_CLOSING,

        EventType.ENTER_BOSS_ROOM,

        EventType.VICTORY_EVENT,
        EventType.END_LEVEL,
        EventType.GAME_COMPLETE,

        EventType.EDIT_TILED_MAP,

        EventType.SHOW_BACKGROUNDS,
        EventType.HIDE_BACKGROUNDS,

        EventType.START_GAME_CAM_ROTATION,
        EventType.SHAKE_CAM,
    )

    val engine: GameEngine
        get() = game.engine
    // TODO: the level rules act on the lead player in slot 0: the checkpoint, the spawn, the camera focus and
    //  snap-back, the gravity aura, the boss-defeat dead checks, pause and the forced resume, and the death handler;
    //  with more players, the lead slot is a session policy and each rule needs a co-op version (item 047)
    private val player: IPlayer
        get() = game.players.get(PlayerSlot(0))!!

    private val anyInPlay: Boolean
        get() = game.players.any { it.inPlay }

    private val anyAlive: Boolean
        get() = game.players.any { it.existenceState.liveAfterUpdate }
    val eventsMan: EventsManager
        get() = game.events
    val audioMan: MegaAudioManager
        get() = game.audio

    var music: MusicAsset? = null

    lateinit var screenOnCompletion: (LevelState) -> String

    private lateinit var spawnsMan: SpawnsManager
    private lateinit var playerCheckpointMan: PlayerCheckpointManager

    private lateinit var playerStatsHandler: PlayerStatsHandler
    private lateinit var bossHealthHandler: BossHealthHandler

    private lateinit var levelStateHandler: LevelStateHandler

    private lateinit var endLevelEventHandler: EndLevelEventHandler

    private lateinit var beamIn: BeamInView
    private lateinit var deathFade: DeathFadeOut
    private lateinit var respawn: RespawnRoutine

    private lateinit var bossSpawnEventHandler: BossSpawnEventHandler

    internal val fights = FightDirector()

    private lateinit var drawables: ObjectMap<DrawingSection, InsertionOrderPriorityQueue<IComparableDrawable<Batch>>>
    private lateinit var shapes: Array<IDrawableShape>
    private lateinit var backgrounds: Array<Background>
    private lateinit var backgroundsToHide: ObjectSet<String>

    private lateinit var checkpointText: MegaFontHandle
    private val checkpointTimer = Timer(CHECKPOINT_TIMER)

    private lateinit var uiCamera: OrthographicCamera
    private lateinit var gameCamera: OrthographicCamera
    private lateinit var cameraFollow: CameraFollow
    private lateinit var roomTransition: CameraRoomTransition
    private lateinit var roomBounds: CameraRoomBounds
    private lateinit var cameraZones: CameraZones
    private lateinit var cameraScroll: CameraScroll
    private var viewEdges: CameraViewEdges? = null
    private var slotRespawn: SlotRespawn? = null
    private lateinit var blackHoleFall: BlackHoleFall
    private var blackHoleOutlets = BlackHoleOutlets()
    private lateinit var blackHoleShaftView: BlackHoleShaftView
    private var gateRunning = false
    private var playersFocus: PlayersFocus? = null
    private var roomExits: CameraRoomExits? = null
    private lateinit var cameraShake: CameraShake
    private lateinit var cameraDrawOffset: CameraDrawOffset
    private lateinit var cameraSubject: CameraSubject
    private lateinit var playersCameraSubject: PlayersCameraSubject
    private lateinit var roomHandler: LevelRoomHandler

    private lateinit var levelPointsText: MegaFontHandle
    private lateinit var coinsText: MegaFontHandle
    private val levelPointsTextCache = CachedIntText { points -> "POINTS: $points" }
    private val coinsTextCache = CachedIntText { coins -> "COINS: $coins" }

    private val gameCameraPriorPosition = Vector3()
    private var camerasSetToGameCamera = false

    private val spawnCameraBounds = GameRectangle()

    private val pauseScreen = LevelPauseScreen(game)

    private val disposables = Array<Disposable>()

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        levelStateHandler = LevelStateHandler(game)

        endLevelEventHandler = EndLevelEventHandler(game)

        drawables = game.drawables
        shapes = game.shapes

        gameCamera = game.gameCamera
        uiCamera = game.getUiCamera()

        checkpointText = MegaFontHandle(
            ConstVals.EMPTY_STRING,
            positionX = (ConstVals.VIEW_WIDTH - 0.5f) * ConstVals.PPM,
            positionY = ConstVals.PPM.toFloat(),
            attachment = Position.BOTTOM_RIGHT
        )
        checkpointTimer.setToEnd()

        spawnsMan = SpawnsManager { entity, props -> engine.spawn(entity, props) }
        playerCheckpointMan = PlayerCheckpointManager(gameCamera) { current, old ->
            if (current != null && anyInPlay) {
                GameLogger.debug(TAG, "playerCheckpointMan(): onChangeSpawn(): current=${current.name}, old=${old?.name}")

                val label = current.properties.get(ConstKeys.CHECKPOINT_LABEL, current.name, String::class.java)
                checkpointText.setText("CHECKPOINT $label")
                checkpointTimer.reset()

                val duplicate = current.properties.get(ConstKeys.DUPLICATE, false, Boolean::class.java)
                if (duplicate) playerCheckpointMan.remove(current.name)
            } else {
                checkpointText.setText("")
                checkpointTimer.setToEnd()
            }
        }

        beamIn = BeamInView(game)
        deathFade = DeathFadeOut(game)
        respawn = RespawnRoutine(
            RespawnContext(game, deathFade, beamIn, resetLevel = { resetLevelForRespawn() }, levelMusic = { music })
        )
        bossSpawnEventHandler = BossSpawnEventHandler(game)

        playerStatsHandler = PlayerStatsHandler(game, levelStateHandler)
        playerStatsHandler.init()

        bossHealthHandler = BossHealthHandler(game)

        cameraFollow = CameraFollow(0.25f * ConstVals.PPM, { 20f * Gdx.graphics.deltaTime })
        roomTransition = CameraRoomTransition(
            ROOM_DISTANCE_ON_TRANSITION * ConstVals.PPM,
            ConstVals.ROOM_TRANS_DELAY_DURATION,
            ConstVals.ROOM_TRANS_DURATION
        )
        roomBounds = CameraRoomBounds(
            cameraFollow,
            roomTransition,
            Vector2(TRANSITION_SCANNER_SIZE * ConstVals.PPM, TRANSITION_SCANNER_SIZE * ConstVals.PPM)
        )
        cameraShake = CameraShake(ConstVals.PPM.toFloat())
        game.cameraController.addMover(roomBounds)
        game.cameraController.addMover(roomTransition)
        game.cameraController.addMover(cameraFollow)
        val cameraHold = {
            game.cameraView.rotating || game.getSystem(WorldSystem::class)?.on == false || gateRunning ||
                fights.skipsWorld || !anyInPlay
        }
        val limitStage = CameraLimitStage(
            game.cameraView,
            cameraFollow,
            roomBounds,
            game.cameraController.settledPosition,
            ConstVals.CAMERA_LIMIT_EASE_SPEED * ConstVals.PPM,
            cameraHold
        )
        cameraZones = CameraZones(cameraFollow)
        limitStage.addRule(cameraZones)
        cameraScroll = CameraScroll(
            game.cameraView,
            cameraFollow,
            roomBounds,
            game.cameraController.settledPosition,
            { game.gravity.direction.getOpposite() },
            { cameraHold() || !anyAlive }
        )
        limitStage.addRule(cameraScroll)
        game.cameraController.addMover(cameraScroll)
        game.cameraController.addMover(limitStage)
        game.cameraController.addMover(CameraRoomClamp(game.cameraView, limitStage))
        game.cameraController.addMover(CameraRoomScan(roomBounds))
        game.cameraController.addEffect(game.cameraRotation)
        game.cameraController.addEffect(cameraShake)
        game.cameraController.addEffect(cameraFollow.stopRule)
        game.cameraController.addEffect(
            CameraEdgeBlocks(limitStage, { anyInPlay && !roomTransition.transitioning }) { direction, edge ->
                if (player.inPlay && isPastCameraEdge(player.body.getBounds(), direction, edge))
                    player.depleteHealth()
            }
        )

        // TODO: the view edge rules are off in a turned room and in a room with a camera zone or scroll, because a
        //  section can move the view into a player; a later phase of the shared screen sets the rule there (item 047,
        //  ticket #87)
        val viewEdgesOn = {
            anyInPlay && !roomTransition.transitioning && !game.cameraView.rotating &&
                game.cameraRotation.direction == Direction.UP && !roomHasCameraSection()
        }
        val warpSpots = WarpSpotTest(
            ppm = ConstVals.PPM.toFloat(),
            rules = game.services.rules,
            world = { game.levelState.worldContainer }
        )
        val partnerSpot = PartnerSpot(
            spots = warpSpots,
            view = game.cameraView,
            viewCenter = game.cameraController.settledPosition
        )
        val viewEdges = if (game.players.get(PlayerSlot(1)) != null) CameraViewEdges(
            game.cameraView,
            game.cameraController.settledPosition,
            game.players,
            game.services.rules.viewEdges,
            ViewEdgeHazard(game.services).also {
                it.init()
                it.initialized = true
                it.damage = game.services.rules.viewEdges.damage
            },
            partnerSpot,
            { roomBounds.currentGameRoom?.rectangle },
            viewEdgesOn
        ) else null
        this.viewEdges = viewEdges
        val slotRespawnRule = game.services.rules.slotRespawn
        slotRespawn = if (slotRespawnRule != SlotRespawnRule.OFF && viewEdges != null) SlotRespawn(
            services = game.services,
            rule = slotRespawnRule,
            spots = partnerSpot,
            beams = Array(game.players.capacity) { BeamDown(game.assets) { game.addDrawable(it) } },
            spawnProps = ::slotRespawnProps,
            hold = { playerMovesHeld() || blackHoleFall.hasFallingPlayer }
        ) else null
        blackHoleFall = BlackHoleFall(
            services = game.services,
            partnerSpot = partnerSpot,
            dropSpots = warpSpots,
            playerMovesHeld = ::playerMovesHeld,
            takeRefused = {
                fights.active || !endLevelEventHandler.finished || slotRespawnRule == SlotRespawnRule.AT_SPAWN ||
                    (viewEdges != null && game.players.any { viewEdges.isHeld(it) })
            },
            worldSteps = { game.getSystem(WorldSystem::class)!!.stepSerial },
            returnToCheckpoint = ::returnToCheckpoint,
            checkpointProps = ::slotRespawnProps,
            closestOutlet = { point ->
                blackHoleOutlets.closest(
                    checkpoint = playerCheckpointMan.currentSpawn!!,
                    point = point
                )
            }
        )
        blackHoleShaftView = BlackHoleShaftView(game.assets)
        val playersFocus = viewEdges?.let { edges ->
            PlayersFocus(
                players = game.players,
                view = game.cameraView,
                edges = game.services.rules.viewEdges,
                keepActive = viewEdgesOn,
                excluded = { edges.isHeld(it) || blackHoleFall.isAway(it) }
            )
        }
        // TODO: the room exits hold the players only in an upright room; in a turned room a side exit is not a left or
        //  right room edge (item 047, ticket #87)
        val roomExits = viewEdges?.let { edges ->
            CameraRoomExits(
                players = game.players,
                roomBounds = roomBounds,
                enabled = {
                    anyInPlay && !roomTransition.transitioning && !game.cameraView.rotating &&
                        game.cameraRotation.direction == Direction.UP
                },
                held = { edges.isHeld(it) || blackHoleFall.isAway(it) }
            )
        }
        if (playersFocus != null) {
            game.cameraController.addEffect(playersFocus)
            game.cameraController.addEffect(viewEdges)
            game.cameraController.addEffect(roomExits!!)
        }
        this.playersFocus = playersFocus
        this.roomExits = roomExits
        cameraDrawOffset = CameraDrawOffset(
            game.cameraView,
            cameraFollow,
            limitStage,
            game.cameraController.settledPosition,
            game.bodyInterpolation
        )
        game.cameraController.addEffect(cameraDrawOffset)
        cameraSubject = CameraSubject(gameCamera, cameraFollow, roomBounds, cameraDrawOffset)
        playersCameraSubject = PlayersCameraSubject(game.players, playersFocus)
        game.cameraController.reset()

        roomHandler = LevelRoomHandler(
            game.services, roomBounds, roomTransition, { game.players.firstLive() ?: player }
        ) {
            game.getSystem(BehaviorsSystem::class)?.on = it
        }

        pauseScreen.init()

        EntityFactories.init()

        levelPointsText = MegaFontHandle(
            { levelPointsTextCache.get(game.levelState.levelPoints) },
            positionX = (ConstVals.VIEW_WIDTH - 0.5f) * ConstVals.PPM,
            positionY = ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )
        levelPointsText.attachment = Position.TOP_RIGHT

        coinsText = MegaFontHandle(
            { coinsTextCache.get(game.levelState.coins) },
            positionX = 0.5f * ConstVals.PPM,
            positionY = ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )
        coinsText.attachment = Position.TOP_LEFT
    }

    override fun start(tmxMapSource: String) {
        if (!initialized) throw IllegalStateException("must call init() before start()")
        playersCameraSubject.applyTo(cameraSubject)
        super.start(tmxMapSource)

        game.resetAutoPerfGracePeriod()

        eventsMan.addListener(this)
        engine.systems.forEach { it.on = true }
        music?.let { audioMan.playMusic(it, it.loop) }

        game.levelState.roomsSupplier = { roomBounds.gameRooms }
        game.levelState.currentRoomSupplier = { roomBounds.currentGameRoom }
        // TODO: temporary, removed with LevelState.roomExitSideSupplier (178j)
        game.levelState.roomExitSideSupplier = { player -> roomExits?.exitSideOf(player) }

        if (tiledMapLoadResult == null) throw IllegalStateException("no tiled map load result found in level screen")
        game.levelState.tiledMapLoadResult = tiledMapLoadResult!!
        game.levelState.groundGraph = GroundGraphBuilder.build(
            layers = tiledMapLoadResult!!.map.layers,
            worldWidth = tiledMapLoadResult!!.worldWidth,
            worldHeight = tiledMapLoadResult!!.worldHeight,
            cellSize = ConstVals.PPM.toFloat(),
            profile = MegamanValues.GROUND_MOVE_PROFILE
        )

        val worldContainer: IWorldContainer

        when (game.params.worldContainer) {
            "simple" -> worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
            "quadtree" -> {
                val tmr = tiledMapLoadResult!!
                val worldWidthPx = (tmr.worldWidth * tmr.tileWidth).toFloat()
                val worldHeightPx = (tmr.worldHeight * tmr.tileHeight).toFloat()

                // Each quadtree subdivision halves both dimensions simultaneously, so after d levels the
                // tight node size is (worldWidth / 2^d) x (worldHeight / 2^d) in tiles. We want the
                // smallest of those two dimensions to be >= 1 tile, which gives:
                //   min(worldWidth, worldHeight) / 2^maxDepth >= 1
                //   maxDepth <= log2(min(worldWidth, worldHeight))
                // We take the floor via the bit trick: floor(log2(n)) = 31 - numberOfLeadingZeros(n).
                // Example: a 600x150 tile map gives floor(log2(150)) = 7, so leaf tight nodes are
                // ~4.7 x 1.2 tiles and, with loosenessFactor=2, loose nodes are ~9.4 x 2.3 tiles.
                val minDimTiles = minOf(tmr.worldWidth, tmr.worldHeight)
                val maxDepth = 31 - Integer.numberOfLeadingZeros(minDimTiles)

                worldContainer = LooseQuadtreeWorldContainer(
                    ppm = tmr.tileWidth,
                    worldMinX = 0f,
                    worldMinY = 0f,
                    worldMaxX = worldWidthPx,
                    worldMaxY = worldHeightPx,
                    maxDepth = maxDepth,
                    loosenessFactor = 1.5f
                )
            }

            else -> throw IllegalArgumentException("Invalid world container type: ${game.params.worldContainer}")
        }

        game.levelState.worldContainer = worldContainer

        respawn.startAtRespawn()
        deathFade.setToEnd()

        endLevelEventHandler.reset()

        cameraFollow.stopSmoothFollow()
        camerasSetToGameCamera = false
        gameCameraPriorPosition.setZero()
        gameCamera.position.set(ConstFuncs.getGameCamInitPos())
        uiCamera.position.set(ConstFuncs.getGameCamInitPos())

        cameraFollow.minX = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f
        cameraFollow.maxX = tiledMapLoadResult!!.worldWidth * ConstVals.PPM.toFloat()

        GameLogger.debug(
            TAG,
            "start(): set camera follow min and max: " +
                "${cameraFollow.minX}, ${cameraFollow.maxX}"
        )

        /*
        if (DISPLAY_ROOMS_DEBUG_TEXT) {
            val roomsTextSupplier: () -> String = {
                "current=${roomBounds.currentGameRoom?.name} / " +
                    "prior=${roomBounds.priorGameRoom?.name}"
            }
            game.setDebugTextSupplier(roomsTextSupplier)
        }
         */

        game.levelState.coins = 0
        game.levelState.levelPoints = 0
        game.levelState.timeSinceLastFloatingPoints = 0f
    }

    override fun getLayerBuilders() =
        MegaMapLayerBuilders(MegaMapLayerBuildersParams(game, spawnCameraBounds))

    override fun buildLevel(result: Properties) {
        backgrounds = result.get(ConstKeys.BACKGROUNDS) as Array<Background>? ?: Array()
        backgrounds.forEach {
            game.events.addListener(it)
            disposables.add { game.events.removeListener(it) }
        }
        backgroundsToHide =
            result.get("${ConstKeys.HIDDEN}_${ConstKeys.BACKGROUNDS}") as ObjectSet<String>? ?: ObjectSet()

        val playerSpawns =
            result.get("${ConstKeys.PLAYER}_${ConstKeys.SPAWNS}") as Array<RectangleMapObject>? ?: Array()
        playerCheckpointMan.set(playerSpawns)

        val gameRooms = result.get(ConstKeys.GAME_ROOMS) as Array<RectangleMapObject>? ?: Array()
        roomBounds.gameRooms = gameRooms
        roomExits?.gates?.let { gates ->
            gates.clear()
            tiledMapLoadResult!!.map.layers.get(ConstKeys.SENSORS)?.objects?.forEach {
                if (it.name == Gate.TAG && it is RectangleMapObject) gates.add(Rectangle(it.rectangle))
            }
        }
        @Suppress("UNCHECKED_CAST")
        val zones = result.get(ConstKeys.CAMERA_SECTIONS) as Array<CameraZone>?
        cameraZones.zones = zones ?: Array()
        @Suppress("UNCHECKED_CAST")
        val scrolls = result.get(ConstKeys.CAMERA_SCROLLS) as Array<CameraScrollSection>?
        cameraScroll.sections = scrolls ?: Array()

        @Suppress("UNCHECKED_CAST")
        val outlets = result.get(ConstKeys.BLACK_HOLE_OUTLETS) as Array<BlackHoleOutlet>?
        blackHoleOutlets = BlackHoleOutlets(outlets ?: Array())

        game.consumeLaunchRoom()?.let { startAtLaunchRoom(it, playerSpawns, gameRooms) }

        val spawners = result.get(ConstKeys.SPAWNERS) as Array<ISpawner>? ?: Array()
        spawnsMan.setSpawners(spawners)

        val disposables = result.get(ConstKeys.DISPOSABLES) as Array<Disposable>? ?: Array()
        this.disposables.addAll(disposables)
    }

    private fun startAtLaunchRoom(
        roomName: String,
        playerSpawns: Array<RectangleMapObject>,
        gameRooms: Array<RectangleMapObject>
    ) {
        val center = Vector2()
        fun spawnsIn(room: RectangleMapObject) = playerSpawns
            .filter { room.rectangle.contains(it.rectangle.getCenter(center)) }
            .sortedWith { o1, o2 -> o1.name.compareTo(o2.name) }

        val room = gameRooms.firstOrNull { it.name == roomName }
        val spawn = room?.let { spawnsIn(it).firstOrNull() }
        if (spawn == null) {
            val roomsWithSpawns = gameRooms.filter { spawnsIn(it).isNotEmpty() }.map { it.name }
            throw IllegalStateException(
                "Launch option --room: no player spawn in room '$roomName'. " +
                    "Rooms with player spawns: ${roomsWithSpawns.joinToString(", ")}"
            )
        }

        GameLogger.log(TAG, "startAtLaunchRoom(): room=$roomName, spawn=${spawn.name}")
        playerCheckpointMan.startAt(spawn)
    }

    private fun roomHasCameraSection(): Boolean {
        val room = roomBounds.currentGameRoom?.rectangle ?: return false
        return cameraZones.zones.any { it.bounds.overlaps(room) } || cameraScroll.sections.any { it.bounds.overlaps(room) }
    }

    private fun checkpointSpawnProps() =
        playerCheckpointMan.currentSpawnProps ?: throw IllegalStateException("Megaman spawn props are null")

    private fun slotRespawnProps(slot: PlayerSlot): Properties {
        val spawnProps = checkpointSpawnProps()
        return if (slot == PlayerSlot(0)) spawnProps else slotSpawnProps(slot, spawnProps)
    }

    private fun playerMovesHeld() =
        !respawn.finished || game.levelState.roomTransition || game.cameraView.rotating || gateRunning

    /** The gravity is set after the camera is turned, so that the players do not start a camera turn. */
    private fun returnToCheckpoint() {
        val spawnProps = checkpointSpawnProps()
        GameLogger.debug(TAG, "returnToCheckpoint(): spawnProps=$spawnProps")

        val gravity = Direction.valueOf(
            spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase()
        )
        val cameraDirection = gravity.toCameraDirection()
        for (index in 0 until backgrounds.size) backgrounds[index].immediateRotation(cameraDirection)
        game.cameraRotation.snap(cameraDirection)
        game.cameraController.reset()
        game.cameraController.applyOrientation()
        game.gravity.set(gravity)
        cameraFollow.stopSmoothFollow()
        if (!cameraShake.isFinished) cameraShake.stop()
        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        val priorRoom = roomBounds.currentGameRoom
        val room = gameRoomAt(center)
        if (room == null || room == priorRoom) return
        eventsMan.submitEvent(
            Event(
                key = EventType.SET_TO_ROOM_NO_TRANS,
                properties = props(
                    ConstKeys.ROOM pairTo room,
                    ConstKeys.PRIOR pairTo priorRoom
                )
            )
        )
        eventsMan.submitEvent(Event(EventType.PLAYER_RETURNED_TO_CHECKPOINT))
    }

    private fun gameRoomAt(point: Vector2): RectangleMapObject? {
        val gameRooms = roomBounds.gameRooms ?: return null
        for (index in 0 until gameRooms.size)
            if (gameRooms[index].rectangle.contains(point)) return gameRooms[index]
        return null
    }

    private fun resetLevelForRespawn() {
        GameLogger.debug(TAG, "resetLevelForRespawn(): reset the room bounds and spawn the players")

        backgrounds.forEach { background -> background.immediateRotation(Direction.UP) }
        game.cameraController.reset()

        fights.cancel()
        bossHealthHandler.unset()

        engine.systems.forEach { it.on = true }

        cameraFollow.stopSmoothFollow()
        game.levelState.roomTransition = false
        gateRunning = false
        game.getSystem(WorldSystem::class)?.let { GateWorldSkip.end(it) }

        slotRespawn?.reset()
        blackHoleFall.reset()

        MegaGameEntities.getOfType(EntityType.ENEMY).forEach { it.destroy() }
        spawnsMan.rearm()

        val spawnProps = checkpointSpawnProps()
        GameLogger.debug(TAG, "resetLevelForRespawn(): spawn Megaman: $spawnProps")
        engine.spawn(player, spawnProps)
        for (i in 1 until game.players.capacity) {
            val slot = PlayerSlot(i)
            game.players.get(slot)?.let { engine.spawn(it, slotSpawnProps(slot, spawnProps)) }
        }

        if (!cameraShake.isFinished) cameraShake.stop()
    }

    override fun onEvent(event: Event) {
        GameLogger.log(TAG, "event(): event=$event")

        when (event.key) {
            EventType.GAME_PAUSE -> {
                GameLogger.debug(
                    MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): game pause --> pause the game"
                )

                game.pause()
            }

            EventType.GAME_RESUME -> {
                GameLogger.debug(
                    MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): game resume --> resume the game"
                )

                game.resume()
            }

            EventType.PLAYER_JUST_DIED -> {
                val slot = event.getProperty(PlayerEventKeys.SLOT, PlayerSlot::class)!!
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): player just died: slot=$slot")

                val startRoutine =
                    slotRespawn?.onDeath(game.players.get(slot)!!, !respawn.finished, respawn.defeatRunning)
                        ?: (slot == PlayerSlot(0))
                if (startRoutine) respawn.startAtDeath()
            }

            EventType.PLAYER_IN_BLACK_HOLE -> {
                val slot = event.getProperty(PlayerEventKeys.SLOT, PlayerSlot::class)!!
                if (blackHoleFall.take(game.players.get(slot)!!)) event.getProperty(PlayerEventKeys.ON_TAKEN)!!.invoke()
            }

            EventType.ADD_WEAPON_ENERGY -> {
                val ammo = event.getProperty(ConstKeys.VALUE, Int::class)!!
                val slot = event.getProperty(PlayerEventKeys.SLOT, PlayerSlot::class)!!
                val weapons = game.players.get(slot)!!.weapons
                if (weapons != null) playerStatsHandler.addWeaponEnergy(weapons, ammo)
            }

            EventType.ADD_PLAYER_HEALTH -> {
                val health = event.properties.get(ConstKeys.VALUE) as Int
                val slot = event.getProperty(PlayerEventKeys.SLOT, PlayerSlot::class)!!
                playerStatsHandler.addHealth(game.players.get(slot)!!, health)
            }

            EventType.ADD_CURRENCY -> {
                val currency = event.getProperty(ConstKeys.VALUE, Int::class)!!
                game.gameState.addCurrency(currency)
            }

            EventType.ATTAIN_HEART_TANK -> {
                val heartTank = event.getProperty(ConstKeys.VALUE, MegaHeartTank::class)!!
                playerStatsHandler.attain(heartTank)
            }

            EventType.ATTAIN_HEALTH_TANK -> {
                val healthTank = event.getProperty(ConstKeys.VALUE, MegaHealthTank::class)!!
                playerStatsHandler.attain(healthTank)
            }

            EventType.NEXT_ROOM_REQ -> {
                val roomName = event.properties.get(ConstKeys.ROOM) as String

                // TODO: a wrap room has no room transitions; revisit in item 111
                if (roomBounds.currentGameRoom?.isWrapRoom() == true) {
                    GameLogger.error(
                        MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG,
                        "onEvent(): next room req --> refused in a wrap room: $roomName"
                    )
                    return
                }

                val transDirection = event.getProperty("${ConstKeys.TRANS}_${ConstKeys.DIRECTION}", Direction::class)
                val axisOnly = event.getProperty(RoomTransitionEventKeys.AXIS_ONLY)!!
                val isTrans = roomBounds.transitionToRoom(gameCamera, roomName, transDirection, axisOnly)

                if (isTrans) GameLogger.debug(
                    MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG,
                    "onEvent(): next room req --> starting transition to room: $roomName"
                ) else GameLogger.error(
                    MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG,
                    "onEvent(): next room req --> could not start transition to room: $roomName"
                )
            }

            EventType.GATE_INIT_OPENING -> {
                gateRunning = true
                GameLogger.debug(
                    MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): gate init opening --> start room transition"
                )

                game.getSystem(WorldSystem::class)?.let { GateWorldSkip.begin(it) }
                val systemsToTurnOff = gdxArrayOf(
                    MotionSystem::class,
                    BehaviorsSystem::class,
                    AsyncPathfindingSystem::class,
                    SimplePathfindingSystem::class,
                )
                systemsToTurnOff.forEach { game.getSystem(it)?.on = false }
            }

            EventType.GATE_INIT_CLOSING -> {
                gateRunning = false
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): gate init closing")

                game.getSystem(WorldSystem::class)?.let { GateWorldSkip.end(it) }
                val systemsToTurnOn = gdxArrayOf(
                    MotionSystem::class,
                    BehaviorsSystem::class,
                    SimplePathfindingSystem::class,
                    AsyncPathfindingSystem::class
                )
                systemsToTurnOn.forEach { game.getSystem(it)?.on = true }
            }

            EventType.ENTER_BOSS_ROOM -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): enter boss room")

                val bossRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!
                val bossMapObject = bossRoom.properties.get(ConstKeys.OBJECT, RectangleMapObject::class.java)
                val bossSpawnProps = bossMapObject.properties.toProps()

                val plan = FightPlans.find(bossMapObject.name, bossSpawnProps)

                // if this fight ends the level, then check if the victory event should be triggered (when the
                // boss is already defeated)
                if (plan.endsLevel && game.gameState.isLevelCompleted(game.levelState.currentLevel!!)) {
                    eventsMan.submitEvent(Event(EventType.VICTORY_EVENT))
                    return
                }

                bossSpawnProps.put(ConstKeys.BOUNDS, GameRectangle(bossMapObject.rectangle))

                FightPlans.resolve(plan, bossSpawnProps)

                val boss = bossSpawnEventHandler.init(bossMapObject.name, bossSpawnProps)
                fights.start(boss, plan, game.services, bossHealthHandler) { music }
            }

            EventType.VICTORY_EVENT -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): victory event")

                endLevelEventHandler.init()
            }

            EventType.SHAKE_CAM -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): request to shake game cam")
                if (cameraShake.isFinished) {
                    val duration = event.properties.get(ConstKeys.DURATION, Float::class)!!
                    val interval = event.properties.get(ConstKeys.INTERVAL, Float::class)!!
                    val shakeX = event.properties.get(ConstKeys.X, Float::class)!!
                    val shakeY = event.properties.get(ConstKeys.Y, Float::class)!!
                    cameraShake.startShake(duration, interval, shakeX, shakeY)
                }
            }

            EventType.END_LEVEL -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): end level")

                eventsMan.submitEvent(Event(EventType.TURN_CONTROLLER_ON))

                val level = game.levelState.currentLevel!!
                if (!game.levelState.isInExtraLevel) game.gameState.addLevelCompleted(level)

                val nextScreen = screenOnCompletion.invoke(game.levelState)
                game.setCurrentScreen(nextScreen)
            }

            EventType.GAME_COMPLETE -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): game complete")

                game.setCurrentScreen(ScreenEnum.ENDING_SCREEN.name)
            }

            EventType.EDIT_TILED_MAP -> {
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): edit tiled map")
                val editor = event.getProperty(ConstKeys.EDIT)!! as (TiledMap) -> Unit
                tiledMapLoadResult?.map?.let {
                    GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): invoking editor")
                    editor.invoke(it)
                }
            }

            EventType.SHOW_BACKGROUNDS -> {
                val backgroundKeys = event.getProperty(ConstKeys.BACKGROUNDS, String::class)!!.split(",")
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): show backgrounds: $backgroundKeys")
                backgroundKeys.forEach { backgroundsToHide.remove(it) }
            }

            EventType.HIDE_BACKGROUNDS -> {
                val backgroundKeys = event.getProperty(ConstKeys.BACKGROUNDS, String::class)!!.split(",")
                GameLogger.debug(MEGA_LEVEL_SCREEN_EVENT_LISTENER_TAG, "onEvent(): hide backgrounds: $backgroundKeys")
                backgroundKeys.forEach { backgroundsToHide.add(it) }
            }

            EventType.START_GAME_CAM_ROTATION -> {
                val direction = event.getProperty(ConstKeys.DIRECTION, Direction::class)!!
                game.cameraRotation.start(direction, ConstVals.GAME_CAM_ROTATE_TIME)
                backgrounds.forEach { background ->
                    background.startRotation(
                        direction,
                        ConstVals.GAME_CAM_ROTATE_TIME
                    )
                }
            }
        }
    }

    override fun render(delta: Float) {
        /*
        game.setDebugText(
            "${roomTransition.transitioning} / " +
                "${roomBounds.currentGameRoom?.name} / " +
                "${roomBounds.priorGameRoom?.name}"
        )
         */

        // do not allow pausing if Megaman is dead
        if (isPauseRequested(
                paused = game.clock.paused,
                alive = anyAlive,
                inPlay = anyInPlay || blackHoleFall.inShaft,
                locked = game.inputLocked,
                playerFrame = player.input,
                // TODO: Esc is pause in gameplay for now; consider another action for Esc in gameplay later (031
                //  decision of 2026-10-25)
                backStatus = game.systemInput.getStatus(SystemButton.BACK),
                // TODO: SELECT is always X's dash for now, so it never pauses for X; see the dash input TODO in
                //  MegamanXMoves.kt (item 081)
                selectAction = if (player is MegamanX) SelectButtonAction.NEXT_WEAPON
                else game.players.settings(player.slot).selectButtonAction
            )
        ) {
            GameLogger.debug(TAG, "render(): pause game")
            queuePause(game.runQueue, { game.inputLocked }, { game.pause() })
        }

        // force resume game if megaman is dead
        if (game.clock.paused && !anyAlive) game.runQueue.addLast { game.resume() }

        playerStatsHandler.update(delta)

        if (!game.clock.paused && (blackHoleFall.coversWorld || endLevelEventHandler.finished))
            blackHoleFall.update(delta)
        val worldRuns = !blackHoleFall.inShaft

        if (!game.clock.paused && worldRuns) {
            if (endLevelEventHandler.finished) {
                respawn.update(delta)
                slotRespawn?.update(delta)
            }

            spawnCameraBounds.set(game.cameraView.getRotatedBounds())
            spawnsMan.update(delta)

            fights.update(delta)

            if (!endLevelEventHandler.finished) endLevelEventHandler.update(delta)

            if (anyAlive) deathFade.setInactive()
        }

        if (worldRuns) engine.update(delta)

        if (!game.clock.paused && worldRuns) {
            if (!blackHoleFall.coversWorld) playerCheckpointMan.run()

            backgrounds.forEach { it.update(delta) }
            game.cameraController.update(delta)

            val timeSinceLastFloatingPoints = game.levelState.timeSinceLastFloatingPoints
            game.levelState.timeSinceLastFloatingPoints = timeSinceLastFloatingPoints + delta
        }

        playerStatsHandler.updateHudBars(delta)
        bossHealthHandler.updateHudBar(delta)

        val gameCamDeltaX = gameCamera.position.x - gameCameraPriorPosition.x
        val gameCamDeltaY = gameCamera.position.y - gameCameraPriorPosition.y
        backgrounds.forEach { it.move(gameCamDeltaX, gameCamDeltaY) }
        gameCameraPriorPosition.set(gameCamera.position)

        if (game.clock.paused) pauseScreen.render(delta)

        // sort backgrounds in drawing order before calling draw()
        backgrounds.sort()

        checkpointTimer.update(delta)
    }

    override fun draw(drawer: Batch) {
        drawer.begin()

        // each background has its own viewport instance which is applied when the background is drawn,
        // so wait until after all backgrounds are drawn before applying the game viewport
        val cameraOffset = cameraDrawOffset.offset
        backgrounds.forEach {
            if (backgroundsToHide.contains(it.key)) return@forEach
            it.cameraDrawOffset.set(cameraOffset)
            it.draw(batch)
        }

        val cameraX = gameCamera.position.x
        val cameraY = gameCamera.position.y
        gameCamera.position.x += cameraOffset.x
        gameCamera.position.y += cameraOffset.y
        if (game.isPixelPerfect()) gameCamera.position.roundXYToWholeUnits()
        game.viewports.get(ConstKeys.GAME).apply()
        drawer.projectionMatrix = gameCamera.combined

        val backgroundSprites = drawables.get(DrawingSection.BACKGROUND)
        while (!backgroundSprites.isEmpty()) {
            val backgroundSprite = backgroundSprites.poll()!!
            backgroundSprite.draw(drawer)
        }

        tiledMapLevelRenderer?.render(gameCamera)

        val playgroundSprites = drawables.get(DrawingSection.PLAYGROUND)
        while (!playgroundSprites.isEmpty()) {
            val playgroundSprite = playgroundSprites.poll()!!
            playgroundSprite.draw(drawer)
        }

        val foregroundSprites = drawables.get(DrawingSection.FOREGROUND)
        while (!foregroundSprites.isEmpty()) {
            val foregroundSprite = foregroundSprites.poll()!!
            foregroundSprite.draw(drawer)
        }

        gameCamera.position.x = cameraX
        gameCamera.position.y = cameraY
        gameCamera.update()

        game.viewports.get(ConstKeys.UI).apply()
        drawer.projectionMatrix = uiCamera.combined

        if (blackHoleFall.coversWorld) blackHoleShaftView.draw(
            drawer = drawer,
            fall = blackHoleFall,
            players = game.players
        )

        if (game.levelState.isInMarioLevel) {
            levelPointsText.draw(batch)
            coinsText.draw(batch)
        }

        bossHealthHandler.draw(drawer)
        playerStatsHandler.draw(drawer)

        if (!beamIn.finished) beamIn.draw(drawer)

        if (!anyAlive) deathFade.draw(drawer)

        if (game.clock.paused) pauseScreen.draw(drawer)

        if (!checkpointTimer.isFinished()) {
            val alpha = when {
                checkpointTimer.time < CHECKPOINT_ALPHA_DELAY -> 1f
                else -> ConstVals.ONE.minus(
                    (checkpointTimer.time.minus(CHECKPOINT_ALPHA_DELAY))
                        .div(checkpointTimer.duration.minus(CHECKPOINT_ALPHA_DELAY))
                )
            }
            checkpointText.setAlpha(alpha)
            checkpointText.draw(drawer)
        }

        drawer.end()
    }

    override fun draw(renderer: ShapeRenderer) {
        val cameraOffset = cameraDrawOffset.offset
        val cameraX = gameCamera.position.x
        val cameraY = gameCamera.position.y
        gameCamera.position.x += cameraOffset.x
        gameCamera.position.y += cameraOffset.y
        gameCamera.update()
        val shapeType = renderer.currentType
        renderer.end()
        renderer.projectionMatrix = gameCamera.combined
        renderer.begin(shapeType)

        while (!shapes.isEmpty) {
            val shape = shapes.pop()
            shape.draw(renderer)
        }

        if (DRAW_CAMERA_SECTIONS) {
            renderer.set(ShapeType.Line)

            renderer.color = Color.GREEN
            cameraScroll.sections.forEach { renderer.rect(it.bounds.x, it.bounds.y, it.bounds.width, it.bounds.height) }

            renderer.color = Color.CYAN
            cameraZones.zones.forEach { renderer.rect(it.bounds.x, it.bounds.y, it.bounds.width, it.bounds.height) }

            renderer.color = Color.RED
            cameraScroll.sections.forEach { section ->
                section.crushSurfaces.forEach { renderer.rect(it.getX(), it.getY(), it.getWidth(), it.getHeight()) }
            }
            cameraZones.zones.forEach { zone ->
                zone.crushSurfaces.forEach { renderer.rect(it.getX(), it.getY(), it.getWidth(), it.getHeight()) }
            }
        }

        viewEdges?.let {
            renderer.set(ShapeType.Line)
            it.drawWarpGuides(renderer)
        }

        if (game.params.debugShapes) {
            val gameCamBounds = game.cameraView.getRotatedBounds()
            gameCamBounds.translate(0.1f * ConstVals.PPM, 0.1f * ConstVals.PPM)
            gameCamBounds.translateSize(-0.2f * ConstVals.PPM, -0.2f * ConstVals.PPM)

            renderer.color = Color.BLUE
            renderer.set(ShapeType.Line)

            renderer.rect(
                gameCamBounds.getX(),
                gameCamBounds.getY(),
                gameCamBounds.getWidth(),
                gameCamBounds.getHeight()
            )
        }

        gameCamera.position.x = cameraX
        gameCamera.position.y = cameraY
        gameCamera.update()
    }

    override fun reset() {
        GameLogger.debug(TAG, "reset(): Resetting level screen")

        eventsMan.removeListener(this)

        // TODO: disable clearing entity factories as an optimization
        // MegaEntityFactory.reset()

        // TODO: should replace EntityFactories with MegaEntityFactory
        // EntityFactories.clear()

        fights.cancel()
        engine.reset()
        audioMan.stopAllLoopingSounds()
        levelStateHandler.clear()

        spawnsMan.reset()
        playerCheckpointMan.reset()

        respawn.cancel()
        slotRespawn?.reset()
        blackHoleFall.reset()
        beamIn.reset()
        deathFade.setToEnd()

        endLevelEventHandler.reset()

        backgrounds.forEach { background -> background.reset() }

        game.cameraController.reset()
        game.cameraRotation.snap(Direction.UP)
        game.cameraController.applyOrientation()

        audioMan.unsetMusic()

        game.levelState.roomTransition = false
        game.levelState.groundGraph = null
        game.levelState.roomExitSideSupplier = null
        gateRunning = false
        game.getSystem(WorldSystem::class)?.let { GateWorldSkip.end(it) }
        eventsMan.submitEvent(Event(EventType.TURN_CONTROLLER_ON))

        cameraFollow.stopSmoothFollow()
    }

    override fun dispose() {
        GameLogger.debug(TAG, "dispose(): Disposing level screen")
        super.dispose()

        disposables.forEach { it.dispose() }
        disposables.clear()

        pauseScreen.dispose()
    }

    override fun pause() {
        levelStateHandler.pause()
        pauseScreen.show()
    }

    override fun resume() {
        levelStateHandler.resume()
        pauseScreen.reset()
    }

    override fun resize(width: Int, height: Int) =
        backgrounds.forEach { background -> background.updateViewportSize(width, height) }

}
