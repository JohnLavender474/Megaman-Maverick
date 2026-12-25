package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.state.EnumStateMachineBuilder
import com.maverick.game.engine.state.StateMachine
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.GutsTankFist
import com.megaman.maverick.game.entities.blocks.GroundSlope
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.hazards.MetHelmet
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.PurpleBlast
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.entities.utils.GroundAhead
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.HalfDomeShield
import com.megaman.maverick.game.entities.utils.JumpPlan
import com.megaman.maverick.game.entities.utils.JumpPlanner
import com.megaman.maverick.game.entities.utils.WallKickDef
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.abs

class Met(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IFaceable, IDirectional,
    IEventListener {

    enum class MetState {
        SHIELDING, POP_UP, RUNNING, JUMP_CROUCH, JUMPING, STUNNED, HELMET_LAND, FETCH_HELMET, PICKUP_HELMET, CRY,
        DESPERATE_WIND_UP, DESPERATE_RUN, DESPERATE_PAUSE, SHELTERING, BLOWN_AWAY, WALL_CLING
    }

    companion object {
        const val TAG = "Met"

        /**
         * The Met's starting behavior, not a lasting type: it runs and shields only until a push blows it away. From
         * then on it is a plain Met (cry, helmet fetch or desperate run) until it spawns again.
         */
        const val RUN_ONLY = "run_only"
        const val RUNNING_ALLOWED = "running_allowed"

        /**
         * Boolean spawn prop, default true. With false the Met spawns as one whose helmet is broken: no helmet, no
         * cry, straight to [MetState.DESPERATE_RUN]. It does not combine with [RUN_ONLY], which has a helmet to show.
         */
        const val HELMET = "helmet"

        private var atlas: TextureAtlas? = null

        private const val SHIELDING_DURATION = 1.15f
        private const val SHIELDING_DURATION_HARD = 0.8f
        private const val RUNNING_DURATION = 0.5f
        private const val RUNNING_DURATION_HARD = 1f
        private const val POP_UP_DURATION = 0.5f
        private const val MAX_JUMP_DURATION = 2f
        private const val JUMP_CROUCH_DURATION = 0.2f

        private const val WALL_CLING_DURATION = 0.15f
        private const val WALL_CLING_FALL_SPEED = 1.5f
        private const val WALL_CLING_PRESS_SPEED = 4f
        private const val WALL_KICK_SPEED_AWAY = 8f
        private const val WALL_KICK_SPEED_UP = 14f
        private const val SIDE_WIDTH = 0.1f
        private const val SIDE_HEIGHT = 0.5f

        private const val HELMET_APEX_HALF = 1.5f
        private const val HELMET_APEX_FULL = 3f
        private const val STUN_MAX_MARGIN = 0.5f
        private val STUN_MIN = MetHelmet.flightTime(HELMET_APEX_HALF)
        private val STUN_MAX = MetHelmet.flightTime(HELMET_APEX_FULL) + STUN_MAX_MARGIN
        private const val HELMET_LAND_FRAME_DURATION = 0.08f
        private const val HELMET_LAND_FRAMES = 3
        private const val FETCH_TIMEOUT = 4f
        private const val PICKUP_FRAME_DURATION = 0.1f
        private const val PICKUP_FRAMES = 3
        private const val CRY_DURATION = 1f
        private const val WIND_UP_FRAMES = 3
        private const val WIND_UP_FRAME_DURATION = 0.1f

        private const val DESPERATE_RUN_DURATION = 2f
        private const val DESPERATE_PAUSE_DURATION = 0.3f
        private const val DESPERATE_SPEED_SCALAR = 1.25f

        private const val JUMP_CHECK_DELAY = 0.25f
        private const val JUMP_CHECK_DELAY_DESPERATE = 0.1f
        private const val MAX_SAFE_DROP = 4f
        private const val PLAYER_ABOVE_MIN = 1.5f
        private const val PLAYER_ABOVE_MAX_DX = 6f
        private const val PLAYER_ON_WALL_DELAY = 0.3f
        private const val PLAYER_MAX_TIME_BETWEEN_WALLS = 1f
        private const val MAX_TIME_WITHOUT_SUCCESS = 2f
        private const val SUCCESS_MIN_APPROACH = 0.5f
        private const val WAIT_ARRIVAL_TOLERANCE = 0.1f
        private const val WAIT_MIN_FOLLOW_DISTANCE = 0.5f
        private const val GAP_MIN_PROGRESS = 1.5f
        private const val STEP_MIN_RISE = 0.5f
        private const val PLATFORM_MIN_RISE = 1f
        private const val LANDING_MAX_OVERHANG = 0.1f
        private const val LANDING_FLOOR_TOLERANCE = 0.1f
        private const val LANDING_EDGE_TOLERANCE = 0.01f
        private const val FEET_WIDTH = 0.5f
        private const val LEDGE_SLIDE_SPEED = 4f

        private const val DODGE_RANGE = 4f
        private const val DODGE_CHANCE_DENOMINATOR = 3

        private const val RUN_SPEED = 8f

        private const val STORM_PUSH_SCALE = 5f / STORM_PUSH_SPEED
        private val BLOW_AWAY_KIND = PushKind.STORM
        private const val SHELTER_HOLD_AFTER_GUST = 1f
        private const val HEADWIND_RUN_DECELERATION_SCALE = 3.2f
        private const val RUN_SPEED_RECOVERY = 16f

        private const val BLOWN_RISE_SPEED = 8f
        private const val BLOWN_GRAVITY = 12f
        private const val BLOWN_MAX_FALL_SPEED = 5f
        private const val BLOWN_HELMET_APEX = 2f
        private const val BLOWN_ANGLE_SPREAD_DEGREES = 6f
        private const val BLOWN_CRY_DURATION = 0.45f
        private const val BLOWN_CRY_EASE_DURATION = 0.15f
        private const val BLOWN_FRAMES = 8
        private const val BLOWN_FRAME_DURATION = 0.075f
        private const val BLOWN_CRY_FRAMES = 2
        private const val BLOWN_CRY_FRAME_DURATION = 0.1f
        private const val JUMP_CROUCH_FRAMES = 3
        private const val JUMP_CROUCH_FRAME_DURATION = 0.06f
        private const val JUMP_FRAMES = 2
        private const val JUMP_FRAME_DURATION = 0.1f

        private const val GRAVITY_IN_AIR = 37.5f
        private const val GRAVITY_ON_GROUND = 1.5f

        private const val BULLET_TRAJECTORY_X = 15f
        private const val BULLET_TRAJECTORY_Y = 0.25f

        /** A player who jumps from the floor of the Met is at most 3 tiles from the line of the shot. */
        private const val SHOT_MAX_GAP = 4f

        private const val VELOCITY_CLAMP_X = 8f
        private const val VELOCITY_CLAMP_Y = 18f

        private val GAP_JUMPS = gdxArrayOf(Vector2(4f, 10f), Vector2(6f, 10f), Vector2(8f, 10f), Vector2(8f, 12f))
        private val STEP_JUMPS = gdxArrayOf(Vector2(2f, 10f), Vector2(3f, 12f), Vector2(4f, 13f))
        private val PLATFORM_JUMPS = gdxArrayOf(Vector2(2f, 16f), Vector2(3f, 16f), Vector2(4f, 16f), Vector2(5f, 16f))
        private val WIDE_TOUCH_JUMPS = gdxArrayOf(Vector2(8f, 16f), Vector2(8f, 12f), Vector2(8f, 8f))
        private val TOUCH_JUMPS = Array(PLATFORM_JUMPS).also { it.addAll(WIDE_TOUCH_JUMPS) }
        private val HOP_JUMPS = gdxArrayOf(Vector2(0f, 10f), Vector2(2f, 10f), Vector2(-2f, 10f))

        private val TRANSITIONS = objectMapOf(
            MetState.SHIELDING pairTo gdxArrayOf(
                MetState.POP_UP, MetState.RUNNING, MetState.STUNNED, MetState.DESPERATE_RUN, MetState.SHELTERING
            ),
            MetState.POP_UP pairTo gdxArrayOf(
                MetState.SHIELDING, MetState.RUNNING, MetState.JUMP_CROUCH, MetState.JUMPING, MetState.STUNNED,
                MetState.DESPERATE_RUN, MetState.SHELTERING
            ),
            MetState.RUNNING pairTo gdxArrayOf(
                MetState.SHIELDING, MetState.JUMP_CROUCH, MetState.JUMPING, MetState.STUNNED, MetState.DESPERATE_RUN,
                MetState.SHELTERING
            ),
            MetState.JUMP_CROUCH pairTo gdxArrayOf(
                MetState.JUMPING, MetState.RUNNING, MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN
            ),
            MetState.JUMPING pairTo gdxArrayOf(
                MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN, MetState.FETCH_HELMET, MetState.CRY,
                MetState.WALL_CLING
            ),
            MetState.WALL_CLING pairTo gdxArrayOf(
                MetState.JUMPING, MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN, MetState.FETCH_HELMET,
                MetState.CRY
            ),
            MetState.STUNNED pairTo gdxArrayOf(
                MetState.HELMET_LAND, MetState.FETCH_HELMET, MetState.CRY, MetState.DESPERATE_RUN
            ),
            MetState.HELMET_LAND pairTo gdxArrayOf(MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN),
            MetState.FETCH_HELMET pairTo gdxArrayOf(
                MetState.PICKUP_HELMET, MetState.JUMPING, MetState.CRY
            ),
            MetState.PICKUP_HELMET pairTo gdxArrayOf(MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN),
            MetState.CRY pairTo gdxArrayOf(MetState.DESPERATE_WIND_UP),
            MetState.DESPERATE_WIND_UP pairTo gdxArrayOf(MetState.DESPERATE_RUN),
            MetState.DESPERATE_RUN pairTo gdxArrayOf(MetState.DESPERATE_PAUSE, MetState.JUMPING),
            MetState.DESPERATE_PAUSE pairTo gdxArrayOf(MetState.DESPERATE_RUN, MetState.JUMPING),
            MetState.SHELTERING pairTo gdxArrayOf(
                MetState.POP_UP, MetState.SHIELDING, MetState.STUNNED, MetState.DESPERATE_RUN
            ),
            MetState.BLOWN_AWAY pairTo gdxArrayOf(MetState.FETCH_HELMET, MetState.CRY, MetState.DESPERATE_RUN)
        )

        private val TYPES = MET_TYPE_FOLDERS.orderedKeys()
        private val TYPE_POSE_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, MetPose.entries.map { type + it.suffix }.toTypedArray())
            }
        }
    }

    private enum class MetPose(val suffix: String) {
        LAY_DOWN("LayDown"), POP_UP("PopUp"), RUN("Run"), JUMP_CROUCH("JumpCrouch"), JUMP("Jump"),
        NO_HELMET_JUMP("NoHelmetJump"), STUNNED("Stunned"), HELMET_LAND("HelmetLand"), WORRIED_RUN("WorriedRun"),
        PICKUP("Pickup"), CRY("Cry"), NO_HELMET_STAND("NoHelmetStand"), NO_HELMET_RUN("NoHelmetRun"),
        NO_HELMET_WIND_UP("NoHelmetWindUp"), BLOWN("Blown"), BLOWN_CRY("BlownCry"),
        WALL_CLING("WallCling"), NO_HELMET_WALL_CLING("NoHelmetWallCling")
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.PUSH_HAZARD_PHASE)

    override lateinit var facing: Facing

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)
    private lateinit var stateMachine: StateMachine<MetState>
    private val state: MetState
        get() = stateMachine.getCurrentElement()
    private var requestedState: MetState? = null
    private val noParams = Array<Any?>()
    private val stateTimer = Timer(SHIELDING_DURATION)
    private lateinit var type: String
    private lateinit var typePoseKeys: kotlin.Array<String>

    private var runOnly = false
    private var runningAllowed = false
    private var runSpeed = RUN_SPEED
    private var leftGround = false
    private var blockedAhead = false
    private var frameDelta = 0f
    private var crouchedForStepJump = false
    private val jumpCheckTimer = Timer(JUMP_CHECK_DELAY)
    private lateinit var groundProbe: GroundProbe
    private lateinit var jumpPlanner: JumpPlanner
    private val jumpPlan = JumpPlan()
    private var jumpGoal: ((GameRectangle) -> Boolean)? = null
    private var jumpGoalFacing = Facing.RIGHT
    private var jumpMinLandingY = 0f
    private var jumpDirection = Direction.UP
    private val planStart = GameRectangle()
    private val localLanding = GameRectangle()
    private val localTarget = GameRectangle()
    private val localFoot = GameRectangle()
    private val worldFoot = GameRectangle()
    private val worldBounds = GameRectangle()
    private val localBody = GameRectangle()
    private val supportBounds = GameRectangle()
    private val localSupport = GameRectangle()
    private val playerBounds = GameRectangle()
    private val localPlayer = GameRectangle()
    private var watchedPlayer: IPlayer? = null
    private val playerOnWallTimer = Timer(PLAYER_ON_WALL_DELAY)
    private val playerBetweenWallsTimer = Timer(PLAYER_MAX_TIME_BETWEEN_WALLS)
    private val withoutSuccessTimer = Timer(MAX_TIME_WITHOUT_SUCCESS)
    private var nearestDistanceToPlayer = Float.POSITIVE_INFINITY

    private val gapGoal: (GameRectangle) -> Boolean = { landing ->
        GravityFrame.toLocal(direction, landing, localLanding)
        (localLanding.getX() - planStart.getX()) * jumpGoalFacing.value >= GAP_MIN_PROGRESS * ConstVals.PPM &&
            landsOnBothFeet(localLanding)
    }
    private val stepGoal: (GameRectangle) -> Boolean = { landing ->
        GravityFrame.toLocal(direction, landing, localLanding)
        localLanding.getY() - planStart.getY() >= STEP_MIN_RISE * ConstVals.PPM &&
            (localLanding.getX() - planStart.getX()) * jumpGoalFacing.value > 0f && landsOnBothFeet(localLanding)
    }
    private val platformGoal: (GameRectangle) -> Boolean = { landing ->
        GravityFrame.toLocal(direction, landing, localLanding)
        localLanding.getY() - planStart.getY() >= PLATFORM_MIN_RISE * ConstVals.PPM &&
            abs(centerX(localLanding) - centerX(localTarget)) <
            abs(centerX(planStart) - centerX(localTarget)) && landsOnBothFeet(localLanding)
    }
    private val touchPlayerGoal: (GameRectangle) -> Boolean = { false }
    private val hopGoal: (GameRectangle) -> Boolean = { landing ->
        GravityFrame.toLocal(direction, landing, localLanding)
        landsOnBothFeet(localLanding)
    }

    private var helmetHits = 0
    private var wearingHelmet = true
    private var helmetBroken = false
    private var fetching = false
    private var helmetSeated = false
    private var helmet: MetHelmet? = null
    private val helmetBounds = GameRectangle()
    private var stunFull = false
    private var stunTime = 0f
    private var stunShot: ChargedShot? = null
    private val stunShotBounds = GameRectangle()
    private val stunMetBounds = GameRectangle()
    private val judgedShots = ObjectSet<MegaGameEntity>()
    private val shotsToForget = Array<MegaGameEntity>()

    private var shelterHazard: PushHazard? = null
    private var shelterTelegraph = false
    private var runningToLee = false
    private val shelterHoldTimer = Timer(SHELTER_HOLD_AFTER_GUST)
    private val shelterTarget = GameRectangle()
    private val metCenter = Vector2()

    private lateinit var pushComponent: PushComponent
    private var liftedByPush = false
    private var heldOnGround = false
    private var jumpPushCancelX = 0f
    private var runSpeedLostToHeadwind = 0f
    private var blownCryCarriedVelocityX = 0f

    private val shielded: Boolean
        get() = state == MetState.SHIELDING || state == MetState.HELMET_LAND ||
            (state == MetState.STUNNED && stunShotTouchesMe()) || (state == MetState.SHELTERING && !runningToLee)
    private val desperate: Boolean
        get() = state == MetState.DESPERATE_RUN || state == MetState.DESPERATE_PAUSE
    private val waitsBelowPlayer: Boolean
        get() = withoutSuccessTimer.isFinished()
    private val hardMode: Boolean
        get() = services.gameState.getDifficultyMode() == DifficultyMode.HARD

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        if (atlas == null) atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
        MetHelmet.loadPieces(services)
        addComponent(defineAnimationsComponent())
        damageOverrides.put(GutsTankFist::class, dmgNeg(ConstVals.MAX_HEALTH))
        damageOverrides.put(BigAssMaverickRobotOrb::class, dmgNeg(ConstVals.MAX_HEALTH))
        damageOverrides.put(PurpleBlast::class, dmgNeg(ConstVals.MAX_HEALTH))
        groundProbe = GroundProbe(this, services.levelState)
        jumpPlanner = JumpPlanner(
            owner = this,
            probe = groundProbe,
            gravity = GRAVITY_IN_AIR,
            maxSpeedForward = VELOCITY_CLAMP_X,
            maxSpeedUp = VELOCITY_CLAMP_Y,
            maxFlightTime = MAX_JUMP_DURATION,
            fixedStep = { services.settings.performance.fixedStep },
            wallKick = WallKickDef(
                speedAway = WALL_KICK_SPEED_AWAY,
                speedUp = WALL_KICK_SPEED_UP,
                clingDuration = WALL_CLING_DURATION,
                clingFallSpeed = WALL_CLING_FALL_SPEED
            )
        )
        stateMachine = buildStateMachine()
        pushComponent = PushComponent(body, objectMapOf(BLOW_AWAY_KIND pairTo STORM_PUSH_SCALE))
        addComponent(pushComponent)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = if (spawnProps.containsKey(ConstKeys.BOUNDS)) {
            val bounds = spawnProps.get(ConstKeys.BOUNDS) as GameRectangle
            bounds.getPositionPoint(Position.BOTTOM_CENTER)
        } else spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setBottomCenterToPoint(spawn)

        runningAllowed = spawnProps.getOrDefault(RUNNING_ALLOWED, true, Boolean::class)
        runOnly = spawnProps.getOrDefault(RUN_ONLY, false, Boolean::class)
        runSpeed = spawnProps.getOrDefault(ConstKeys.SPEED, RUN_SPEED, Float::class)

        type = spawnProps.getOrDefault(ConstKeys.TYPE, "", String::class)
        typePoseKeys = TYPE_POSE_KEYS[type] ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no animations for type '$type'. Use one of ${TYPES.joinToString { "'$it'" }}."
        )

        val sheltersFromStorm = spawnProps.getOrDefault(ConstKeys.SHELTER, false, Boolean::class)
        val spawnsWithHelmet = spawnProps.getOrDefault(HELMET, true, Boolean::class)
        if (!spawnsWithHelmet && runOnly) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $HELMET=false and $RUN_ONLY=true. A run-only Met wears its helmet: " +
                "remove one of the two."
        )
        if (sheltersFromStorm && runOnly) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.SHELTER}=true and $RUN_ONLY=true. A run-only Met does not " +
                "shelter: remove one of the two."
        )
        shelterHazard = null
        shelterTelegraph = false
        runningToLee = false
        shelterHoldTimer.setToEnd()
        if (sheltersFromStorm) services.events.addListener(this)

        val right = spawnProps.getOrDefault(ConstKeys.RIGHT, targetPlayer.body.getX() > body.getX(), Boolean::class)
        facing = if (right) Facing.RIGHT else Facing.LEFT

        direction = Direction.UP

        frozen = false

        helmetHits = 0
        wearingHelmet = spawnsWithHelmet
        helmetBroken = !spawnsWithHelmet
        fetching = false
        stunFull = false
        stunTime = 0f
        helmetSeated = false
        helmet = null
        stunShot = null
        leftGround = false
        jumpGoal = null
        watchedPlayer = null
        playerOnWallTimer.reset()
        playerBetweenWallsTimer.reset()
        forgetLackOfSuccess()
        liftedByPush = false
        runSpeedLostToHeadwind = 0f
        blownCryCarriedVelocityX = 0f
        heldOnGround = false
        requestedState = null
        judgedShots.clear()
        jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY)
        stateMachine.reset()
        if (spawnsWithHelmet) enterState(MetState.SHIELDING) else requestState(MetState.DESPERATE_RUN)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        shelterHazard = null
        frozen = false
        judgedShots.clear()
        watchedPlayer = null
        helmet?.release()
        helmet = null
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        if (damageOverrides.containsKey(damager::class)) return true
        return super.canBeDamagedBy(damager)
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        if (damageOverrides.containsKey(damager::class)) explode()
        val damaged = super.takeDamageFrom(damager)
        if (damaged && damager is ChargedShot && !isHealthDepleted()) onChargedHit(damager)
        return damaged
    }

    override fun onEvent(event: Event) {
        if (event.key != EventType.PUSH_HAZARD_PHASE) return
        val hazard = event.getProperty(ConstKeys.SOURCE, PushHazard::class)!!
        if (hazard.pushKind != BLOW_AWAY_KIND) return
        when (event.getProperty(ConstKeys.PHASE, PushHazardPhase::class)!!) {
            PushHazardPhase.WARNING -> if (hazard.covers(body.getBounds(worldBounds).getCenter(metCenter))) {
                shelterHazard = hazard
                shelterTelegraph = true
                shelterHoldTimer.setToEnd()
            }
            PushHazardPhase.CLEAR -> if (hazard === shelterHazard) {
                shelterTelegraph = false
                shelterHoldTimer.reset()
            }
            PushHazardPhase.ACTIVE -> if (hazard === shelterHazard) shelterTelegraph = false
        }
    }

    fun onHelmetBroken() {
        GameLogger.debug(TAG, "onHelmetBroken()")
        helmet = null
        helmetBroken = true
        if (state == MetState.FETCH_HELMET) requestState(MetState.CRY)
    }

    fun onHelmetLost(lost: MetHelmet) {
        if (lost !== helmet) return
        GameLogger.debug(TAG, "onHelmetLost()")
        helmet = null
        if (state == MetState.FETCH_HELMET) requestState(MetState.CRY)
    }

    fun onHelmetSeated() {
        GameLogger.debug(TAG, "onHelmetSeated()")
        helmetSeated = true
    }

    private fun onHitByProjectile(projectile: IProjectileEntity) {
        if (projectile is ChargedShot && shielded) onChargedHit(projectile)
    }

    private fun onChargedHit(shot: ChargedShot) {
        if (runOnly || frozen || !wearingHelmet || state == MetState.BLOWN_AWAY) return
        GameLogger.debug(TAG, "onChargedHit(): fullyCharged=${shot.fullyCharged}")
        helmetHits++
        if (helmetHits >= MetHelmet.HITS_TO_BREAK) breakHelmet() else stun(shot)
    }

    private fun stun(shot: ChargedShot) {
        stunFull = shot.fullyCharged
        stunShot = shot
        requestState(MetState.STUNNED)
    }

    private fun stunShotTouchesMe(): Boolean {
        val shot = stunShot ?: return false
        if (!shot.existenceState.liveNow) return false
        return shot.body.getBounds(stunShotBounds).overlaps(body.getBounds(stunMetBounds))
    }

    private fun launchHelmet(shot: ChargedShot?, apex: Float) {
        val launched = MegaEntityFactory.fetch(MetHelmet::class)!!
        val launchProps = props(
            ConstKeys.OWNER pairTo this,
            ConstKeys.TYPE pairTo type,
            ConstKeys.COUNT pairTo helmetHits,
            ConstKeys.HEIGHT pairTo apex
        )
        if (shot != null) {
            launchProps.put(ConstKeys.SOURCE, shot)
        } else {
            launchProps.put(ConstKeys.ANGLE, randomBlownAngleOffset())
            launchProps.put(ConstKeys.PUSH, pushComponent.sourceVelocityX(BLOW_AWAY_KIND))
        }
        launched.spawn(launchProps)
        wearingHelmet = false
        if (shot != null) helmet = launched
    }

    private fun randomBlownAngleOffset() =
        services.random.nextFloat(-BLOWN_ANGLE_SPREAD_DEGREES, BLOWN_ANGLE_SPREAD_DEGREES)

    private fun putOnHelmet() {
        val worn = helmet!!
        helmetHits = worn.hits
        wearingHelmet = true
        fetching = false
        worn.consume()
        helmet = null
    }

    private fun breakHelmet() {
        GameLogger.debug(TAG, "breakHelmet()")
        MetHelmet.throwPieces(
            type = type,
            position = body.getCenter(),
            random = services.random
        )
        wearingHelmet = false
        requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, loop = false)
        requestState(MetState.DESPERATE_RUN)
    }

    /** The world velocity of the shot: [BULLET_TRAJECTORY_X] along the facing and [BULLET_TRAJECTORY_Y] up. */
    private fun shotTrajectory(): Vector2 = (when (direction) {
        Direction.UP -> GameObjectPools.fetch(Vector2::class).set(BULLET_TRAJECTORY_X * facing.value, BULLET_TRAJECTORY_Y)
        Direction.DOWN -> GameObjectPools.fetch(Vector2::class).set(BULLET_TRAJECTORY_X * facing.value, -BULLET_TRAJECTORY_Y)
        Direction.LEFT -> GameObjectPools.fetch(Vector2::class).set(BULLET_TRAJECTORY_Y, BULLET_TRAJECTORY_X * facing.value)
        Direction.RIGHT -> GameObjectPools.fetch(Vector2::class).set(BULLET_TRAJECTORY_Y, -BULLET_TRAJECTORY_X * facing.value)
    }).scl(ConstVals.PPM.toFloat())

    /**
     * The shot flies straight, so it matters to the player (it can hit him, or it is a hazard near him that he must
     * dodge) only when its line passes within [SHOT_MAX_GAP] of his body, measured along the up axis of the Met.
     * Otherwise the player is too far above or below the line for the shot to change his choices.
     */
    private fun shotCanMatter(): Boolean {
        val velocity = GravityFrame.velocityToLocal(
            direction = direction,
            world = shotTrajectory(),
            out = GameObjectPools.fetch(Vector2::class)
        )
        GravityFrame.toLocal(
            direction = direction,
            world = body.getBounds(worldBounds),
            out = localBody
        )
        val originX = centerX(localBody)
        val originY = localBody.getY() + localBody.getHeight() / 2f
        GravityFrame.toLocal(
            direction = direction,
            world = targetPlayer.body.getBounds(playerBounds),
            out = localBody
        )
        val lineY = originY + velocity.y / velocity.x * (centerX(localBody) - originX)
        val gap = maxOf(localBody.getY() - lineY, lineY - localBody.getMaxY(), 0f)
        return gap <= SHOT_MAX_GAP * ConstVals.PPM
    }

    private fun shoot() {
        GameLogger.debug(TAG, "shoot()")

        val trajectory = shotTrajectory()

        val offset = 0.1f * ConstVals.PPM
        val spawn = body.getCenter().add(offset * facing.value, if (direction == Direction.DOWN) offset else -offset)

        val spawnProps = props(
            ConstKeys.OWNER pairTo this, ConstKeys.TRAJECTORY pairTo trajectory, ConstKeys.POSITION pairTo spawn
        )
        val bullet = MegaEntityFactory.fetch(Bullet::class)!!
        bullet.spawn(spawnProps)

        requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, loop = false)
    }

    private fun buildStateMachine(): StateMachine<MetState> {
        val builder = EnumStateMachineBuilder.create<MetState>()
            .initialState(MetState.SHIELDING)
            .onChangeState { current, _ -> enterState(current) }
        TRANSITIONS.forEach { entry ->
            entry.value.forEach { to -> builder.transition(entry.key, to) { requestedState == to } }
            if (canBeBlownAway(entry.key)) {
                builder.transition(
                    fromState = entry.key,
                    toState = MetState.BLOWN_AWAY,
                    condition = { requestedState == MetState.BLOWN_AWAY }
                )
            }
        }
        return builder.build()
    }

    private fun canBeBlownAway(state: MetState) =
        state != MetState.STUNNED && state != MetState.BLOWN_AWAY

    private fun requestState(next: MetState) {
        val previous = state
        requestedState = next
        stateMachine.next(noParams)
        requestedState = null
        if (state != next)
            throw IllegalStateException("$TAG: no transition $previous -> $next; add it to TRANSITIONS")
    }

    private fun enterState(next: MetState) {
        GameLogger.debug(TAG, "enterState(): $next")
        jumpPushCancelX = 0f
        when (next) {
            MetState.SHIELDING -> {
                if (!runOnly) stopRunning()
                stateTimer.resetDuration(if (hardMode) SHIELDING_DURATION_HARD else SHIELDING_DURATION)
            }
            MetState.POP_UP -> stateTimer.resetDuration(POP_UP_DURATION)
            MetState.RUNNING -> {
                if (hardMode && !runOnly) facePlayer()
                stateTimer.resetDuration(if (hardMode) RUNNING_DURATION_HARD else RUNNING_DURATION)
            }
            MetState.JUMP_CROUCH -> {
                stopRunning()
                stateTimer.resetDuration(JUMP_CROUCH_DURATION)
            }
            MetState.JUMPING -> {
                leftGround = false
                facing = jumpPlan.facing
                body.physics.velocity.set(jumpPlan.worldVelocity)
                cancelPushOnJumpTrack()
                stateTimer.resetDuration(MAX_JUMP_DURATION)
            }
            MetState.WALL_CLING -> {
                facing = jumpPlan.facing
                GravityFrame.velocityToWorld(
                    direction = direction,
                    localX = -facing.value * WALL_CLING_PRESS_SPEED * ConstVals.PPM,
                    localY = -WALL_CLING_FALL_SPEED * ConstVals.PPM,
                    out = body.physics.velocity
                )
                cancelPushOnJumpTrack()
                stateTimer.resetDuration(WALL_CLING_DURATION)
            }
            MetState.STUNNED -> {
                stopRunning()
                stunTime = 0f
                helmetSeated = false
                helmetBroken = false
                launchHelmet(stunShot!!, if (stunFull) HELMET_APEX_FULL else HELMET_APEX_HALF)
            }
            MetState.HELMET_LAND -> {
                stopRunning()
                putOnHelmet()
                stateTimer.resetDuration(HELMET_LAND_FRAME_DURATION * HELMET_LAND_FRAMES)
            }
            MetState.FETCH_HELMET -> {
                fetching = true
                jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY)
                stateTimer.resetDuration(FETCH_TIMEOUT)
            }
            MetState.PICKUP_HELMET -> {
                stopRunning()
                putOnHelmet()
                stateTimer.resetDuration(PICKUP_FRAME_DURATION * PICKUP_FRAMES)
            }
            MetState.CRY -> {
                stopRunning()
                fetching = false
                helmet?.release()
                helmet = null
                stateTimer.resetDuration(CRY_DURATION)
            }
            MetState.DESPERATE_WIND_UP -> {
                stopRunning()
                facePlayer()
                stateTimer.resetDuration(WIND_UP_FRAME_DURATION * WIND_UP_FRAMES)
            }
            MetState.DESPERATE_RUN -> {
                facePlayer()
                blockedAhead = !canWalkOn(runSpeed * DESPERATE_SPEED_SCALAR)
                stateTimer.resetDuration(DESPERATE_RUN_DURATION)
            }
            MetState.DESPERATE_PAUSE -> {
                stopRunning()
                stateTimer.resetDuration(DESPERATE_PAUSE_DURATION)
            }
            MetState.SHELTERING -> {
                runningToLee = shelterTelegraph &&
                    shelterHazard!!.findNearestCover(
                        bounds = body.getBounds(worldBounds),
                        out = shelterTarget
                    ) &&
                    shelterTarget.getX() != body.getX()
                if (runningToLee) faceTarget(shelterTarget) else stopRunning()
            }
            MetState.BLOWN_AWAY -> {
                runOnly = false
                liftedByPush = true
                fetching = false
                helmet?.stopHomingToOwner()
                if (wearingHelmet) {
                    blownCryCarriedVelocityX = body.physics.velocity.x + pushComponent.pushVelocityX(BLOW_AWAY_KIND)
                    body.physics.velocity.set(blownCryCarriedVelocityX, 0f)
                    stateTimer.resetDuration(BLOWN_CRY_DURATION)
                } else {
                    stateTimer.setToEnd()
                    liftOff()
                }
            }
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            frameDelta = delta
            freezeHandler.update(delta)
            if (stunShot?.existenceState?.liveNow == false) stunShot = null

            if (state == MetState.BLOWN_AWAY) {
                updateBlownAway(delta)
                return@add
            }

            if (runOnly) {
                if (!frozen) {
                    updateRunSpeedLostToHeadwind(delta)
                    if (blowAwayIfFullPush()) return@add
                }
                updateRunOnly()
                return@add
            }

            if (frozen) {
                if (wearingHelmet && state != MetState.SHIELDING && state != MetState.STUNNED)
                    requestState(MetState.SHIELDING)
                else if (state == MetState.WALL_CLING) endJump()
                if (body.isSensing(BodySense.FEET_ON_GROUND)) stopRunning()
                return@add
            }

            updateRunSpeedLostToHeadwind(delta)
            if (blowAwayIfFullPush()) return@add
            watchPlayerOnWall(delta)
            watchLackOfSuccess(delta)
            if (hardMode) dodgeIncomingShots()
            if (shelterHazard != null) updateStormShelter(delta)

            when (state) {
                MetState.SHIELDING -> updateShielding(delta)
                MetState.POP_UP -> updatePopUp(delta)
                MetState.RUNNING -> updateRunning(delta)
                MetState.JUMP_CROUCH -> updateJumpCrouch(delta)
                MetState.JUMPING -> updateJumping(delta)
                MetState.STUNNED -> updateStunned(delta)
                MetState.HELMET_LAND -> updateHelmetLand(delta)
                MetState.FETCH_HELMET -> updateFetchHelmet(delta)
                MetState.PICKUP_HELMET -> updatePickupHelmet(delta)
                MetState.CRY -> updateCry(delta)
                MetState.DESPERATE_WIND_UP -> updateDesperateWindUp(delta)
                MetState.DESPERATE_RUN -> updateDesperateRun(delta)
                MetState.DESPERATE_PAUSE -> updateDesperatePause(delta)
                MetState.SHELTERING -> updateSheltering(delta)
                MetState.WALL_CLING -> updateWallCling(delta)
                MetState.BLOWN_AWAY -> {}
            }
        }
    }

    /** The hold time adds up over the hops between walls: a player who kicks between walls counts too. */
    private fun watchPlayerOnWall(delta: Float) {
        val player = targetPlayer
        if (player !== watchedPlayer) {
            watchedPlayer = player
            playerOnWallTimer.reset()
        }
        if (player.isBehaviorActive(BehaviorType.WALL_SLIDING)) {
            playerOnWallTimer.update(delta)
            playerBetweenWallsTimer.reset()
            return
        }
        playerBetweenWallsTimer.update(delta)
        val leftWall = playerBetweenWallsTimer.isFinished() || player.body.isSensing(BodySense.FEET_ON_GROUND) ||
            player.isBehaviorActive(BehaviorType.CLIMBING)
        if (leftWall) playerOnWallTimer.reset()
    }

    /**
     * Success is a touch of the player, a jump at the player, or a new smallest distance to the player. Once the Met
     * waits, the distance no longer counts: a player who slides down toward it must not make it run again.
     */
    private fun watchLackOfSuccess(delta: Float) {
        val jumping = state == MetState.JUMPING || state == MetState.WALL_CLING
        if (!playerOnWallTimer.isFinished() || !(desperate || jumping)) {
            forgetLackOfSuccess()
            return
        }
        if ((jumping && jumpGoal === touchPlayerGoal) || touchesPlayer()) {
            withoutSuccessTimer.reset()
            return
        }
        if (waitsBelowPlayer) return
        val distance = body.getCenter().dst(targetPlayer.body.getCenter())
        if (distance <= nearestDistanceToPlayer - SUCCESS_MIN_APPROACH * ConstVals.PPM) {
            nearestDistanceToPlayer = distance
            withoutSuccessTimer.reset()
            return
        }
        withoutSuccessTimer.update(delta)
    }

    private fun forgetLackOfSuccess() {
        withoutSuccessTimer.reset()
        nearestDistanceToPlayer = Float.POSITIVE_INFINITY
    }

    private fun blowAwayIfFullPush(): Boolean {
        if (type.isNotEmpty() || direction != Direction.UP || !canBeBlownAway(state) ||
            !pushComponent.isFullPush(BLOW_AWAY_KIND) || runsAgainstPush()
        ) return false

        facing = if (pushComponent.pushVelocityX(BLOW_AWAY_KIND) > 0f) Facing.RIGHT else Facing.LEFT
        requestState(MetState.BLOWN_AWAY)
        return true
    }

    private fun updateRunSpeedLostToHeadwind(delta: Float) {
        val headwind =
            if (direction.isVertical()) -pushComponent.pushVelocityXOfAllKinds() * facing.value / ConstVals.PPM else 0f
        val change = if (headwind > 0f) HEADWIND_RUN_DECELERATION_SCALE * headwind else -RUN_SPEED_RECOVERY
        runSpeedLostToHeadwind =
            (runSpeedLostToHeadwind + change * delta).coerceIn(0f, runSpeed * DESPERATE_SPEED_SCALAR)
    }

    private fun runsAgainstPush(): Boolean {
        val running = state == MetState.RUNNING || state == MetState.FETCH_HELMET || state == MetState.DESPERATE_RUN
        return running && body.physics.velocity.x * pushComponent.pushVelocityX(BLOW_AWAY_KIND) < 0f
    }

    private fun blownCryCarryLeft() = 1f - minOf(stateTimer.time / BLOWN_CRY_EASE_DURATION, 1f)

    private fun liftOff() {
        if (wearingHelmet) {
            helmetBroken = false
            launchHelmet(
                shot = null,
                apex = BLOWN_HELMET_APEX
            )
        }
        body.physics.velocity.set(0f, BLOWN_RISE_SPEED * ConstVals.PPM)
    }

    private fun updateBlownAway(delta: Float) {
        if (!overlapsGameCamera()) {
            GameLogger.debug(TAG, "updateBlownAway(): left the camera view")
            destroy()
            return
        }

        if (!pushComponent.isActivePush(BLOW_AWAY_KIND)) liftedByPush = false
        if (!stateTimer.isFinished()) {
            if (!frozen) stateTimer.update(delta)
            if (stateTimer.isFinished()) liftOff()
            return
        }

        if (!liftedByPush && landedFromBlownAway()) {
            body.physics.velocity.setZero()
            requestState(stateWithoutHelmet())
        }
    }

    private fun landedFromBlownAway(): Boolean {
        if (body.physics.velocity.y > 0f || !body.isSensing(BodySense.FEET_ON_GROUND)) return false
        val footY = body.getY()
        val centerX = body.getX() + body.getWidth() / 2f
        val tolerance = LANDING_FLOOR_TOLERANCE * ConstVals.PPM
        val edge = LANDING_EDGE_TOLERANCE * ConstVals.PPM
        for (block in body.getFeetBlocks()) {
            val support = block.body
            if (centerX < support.getX() - edge || centerX > support.getMaxX() + edge) continue
            val floorY = if (block is GroundSlope) block.surfaceAt(centerX) else support.getMaxY()
            if (abs(footY - floorY) <= tolerance) return true
        }
        return false
    }

    private fun stateWithoutHelmet() = when {
        helmet != null -> MetState.FETCH_HELMET
        helmetBroken -> MetState.DESPERATE_RUN
        else -> MetState.CRY
    }

    private fun updateStormShelter(delta: Float) {
        if (!shelterHoldTimer.isFinished()) {
            shelterHoldTimer.update(delta)
            if (!shelterHoldTimer.isFinished()) return
            shelterHazard = null
            if (state == MetState.SHELTERING) requestState(MetState.POP_UP)
            return
        }
        val canShelter = state == MetState.SHIELDING || state == MetState.POP_UP || state == MetState.RUNNING
        if (canShelter && body.isSensing(BodySense.FEET_ON_GROUND)) requestState(MetState.SHELTERING)
    }

    private fun updateSheltering(delta: Float) {
        if (!runningToLee) {
            stopRunning()
            return
        }
        val arrived = (shelterTarget.getX() - body.getX()) * facing.value <= 0f
        val step = maxOf(delta, services.settings.performance.fixedStep)
        val ahead = groundProbe.checkAhead(
            facing, direction, lead = runSpeed * step * ConstVals.PPM, maxDrop = MAX_SAFE_DROP * ConstVals.PPM
        )
        if (arrived || !body.isSensing(BodySense.FEET_ON_GROUND) || ahead != GroundAhead.FLOOR) {
            runningToLee = false
            stopRunning()
            return
        }
        setRunVelocity(runSpeed)
    }

    private fun updateRunOnly() {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            if (state != MetState.SHIELDING) requestState(MetState.SHIELDING)
            return
        }
        if (state != MetState.RUNNING) requestState(MetState.RUNNING)
        setRunVelocity(maxOf(runSpeed - runSpeedLostToHeadwind, 0f))
    }

    private fun updateShielding(delta: Float) {
        stopRunning()
        if (!isMegamanShootingAtMe() && body.isSensing(BodySense.FEET_ON_GROUND)) stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.POP_UP)
    }

    private fun updatePopUp(delta: Float) {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            requestState(MetState.SHIELDING)
            return
        }

        facePlayer()
        if (stateTimer.isAtBeginning() && shotCanMatter()) shoot()
        stateTimer.update(delta)
        if (!stateTimer.isFinished()) return

        when {
            !runningAllowed -> requestState(MetState.SHIELDING)
            tryJumpUpToPlayer() -> jumpUpToLedge(stepJump = false)
            !runOrJumpAhead(runSpeed, delta, targetPlayer.body.getBounds(playerBounds)) -> requestState(MetState.SHIELDING)
            state == MetState.POP_UP -> requestState(MetState.RUNNING)
        }
    }

    private fun updateRunning(delta: Float) {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            requestState(MetState.SHIELDING)
            return
        }

        jumpCheckTimer.update(delta)
        if (jumpCheckTimer.isFinished()) {
            jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY)
            if (tryJumpUpToPlayer()) {
                jumpUpToLedge(stepJump = false)
                return
            }
        }

        if (!runOrJumpAhead(runSpeed, delta, targetPlayer.body.getBounds(playerBounds))) {
            requestState(MetState.SHIELDING)
            return
        }
        if (state != MetState.RUNNING) return

        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.SHIELDING)
    }

    private fun jumpUpToLedge(stepJump: Boolean) {
        crouchedForStepJump = stepJump
        requestState(if (wearingHelmet) MetState.JUMP_CROUCH else MetState.JUMPING)
    }

    private fun updateJumpCrouch(delta: Float) {
        stopRunning()
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            requestState(MetState.SHIELDING)
            return
        }
        stateTimer.update(delta)
        if (!stateTimer.isFinished()) return
        requestState(if (planCrouchedJumpAgain()) MetState.JUMPING else MetState.RUNNING)
    }

    private fun planCrouchedJumpAgain() =
        if (crouchedForStepJump) planStepJump(targetPlayer.body.getBounds(playerBounds)) else tryJumpUpToPlayer()

    private fun updateJumping(delta: Float) {
        stateTimer.update(delta)
        endClimbAtTouch()
        val onGround = body.isSensing(BodySense.FEET_ON_GROUND)
        if (!onGround) leftGround = true
        if (!(leftGround && onGround && !rising()) && !stateTimer.isFinished()) {
            if (leftGround && !onGround && planKickFromTouchedWall()) requestState(MetState.WALL_CLING)
            return
        }
        endJump()
    }

    private fun endJump() {
        stopRunning()
        requestState(
            when {
                wearingHelmet -> MetState.SHIELDING
                fetching && helmet != null -> MetState.FETCH_HELMET
                fetching -> MetState.CRY
                else -> MetState.DESPERATE_RUN
            }
        )
    }

    private fun endClimbAtTouch() {
        if (jumpGoal === touchPlayerGoal && touchesPlayer()) jumpGoal = null
    }

    private fun touchesPlayer() =
        targetPlayer.body.getBounds(playerBounds).overlaps(body.getBounds(worldBounds))

    /**
     * Plans again in each frame that slides down a wall face, not once per contact: the side fixture touches the wall
     * before the planned arc does, and from that higher place the last kick can just miss a narrow ledge.
     */
    private fun planKickFromTouchedWall(): Boolean {
        val goal = jumpGoal ?: return false
        if (direction != jumpDirection) return false
        val track = GameObjectPools.fetch(Vector2::class).set(body.physics.velocity)
        track.x -= jumpPushCancelX
        val local = GravityFrame.velocityToLocal(
            direction = direction,
            world = track,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val side = if (local.x > 0f) Facing.RIGHT else Facing.LEFT
        if (local.x == 0f || local.y > 0f || !isTouchingWall(side)) return false
        if (goal === touchPlayerGoal) {
            if (!playerOnWallTimer.isFinished()) return false
            aimAtPlayer()
        }
        return jumpPlanner.planKick(
            side = side,
            direction = direction,
            localVelocityX = local.x,
            localVelocityY = local.y,
            minLandingY = jumpMinLandingY,
            goal = goal,
            out = jumpPlan,
            touchTarget = if (goal === touchPlayerGoal) localPlayer else null
        )
    }

    /** [side] is in the frame of [GravityFrame], which mirrors DOWN and RIGHT; the side fixtures only rotate. */
    private fun isTouchingWall(side: Facing): Boolean {
        val mirrored = direction == Direction.DOWN || direction == Direction.RIGHT
        val leftFixture = (side == Facing.LEFT) != mirrored
        return body.isSensing(
            if (leftFixture) BodySense.SIDE_TOUCHING_BLOCK_LEFT else BodySense.SIDE_TOUCHING_BLOCK_RIGHT
        )
    }

    private fun updateWallCling(delta: Float) {
        endClimbAtTouch()
        val holdsWall = direction == jumpDirection && !body.isSensing(BodySense.FEET_ON_GROUND) &&
            jumpPlanner.canCling(
                side = facing.opposite(),
                direction = direction
            )
        if (!holdsWall) {
            endJump()
            return
        }
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.JUMPING)
    }

    /**
     * Runs on entering JUMPING or WALL_CLING and in the body postProcess, where the push of the step is recorded: the
     * push is a move in processContacts, after the move by speed, so the cancel speed undoes it on the next step (one
     * step late). It keeps any other change to the speed, and the X clamp makes room for it in both states. Only for UP
     * and DOWN gravity: the push is along world x, so for LEFT and RIGHT gravity it acts along the fall, and the Met
     * drifts as before.
     */
    private fun cancelPushOnJumpTrack() {
        if ((state != MetState.JUMPING && state != MetState.WALL_CLING) || !direction.isVertical()) return
        val cancelX = -pushComponent.pushVelocityXOfAllKinds()
        body.physics.velocity.x += cancelX - jumpPushCancelX
        jumpPushCancelX = cancelX
    }

    /** The feet fixture touches a one-way platform that the Met rises through during a jump, before the jump lands. */
    private fun rising() =
        GravityFrame.velocityToLocal(
            direction = direction,
            world = body.physics.velocity,
            out = GameObjectPools.fetch(Vector2::class)
        ).y > 0f

    private fun updateStunned(delta: Float) {
        stopRunning()

        stunTime += delta
        if (stunTime < STUN_MIN) return
        val flying = helmet
        when {
            flying == null -> requestState(stateWithoutHelmet())
            helmetSeated -> requestState(MetState.HELMET_LAND)
            flying.status == MetHelmet.HelmetStatus.RESTING || stunTime >= STUN_MAX ->
                requestState(stateWithoutHelmet())
        }
    }

    private fun updateFetchHelmet(delta: Float) {
        val target = helmet
        if (target == null) {
            requestState(MetState.CRY)
            return
        }
        if (target.body.getBounds(helmetBounds).overlaps(body.getBounds(worldBounds))) {
            requestState(MetState.PICKUP_HELMET)
            return
        }
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            stopRunning()
            return
        }

        stateTimer.update(delta)
        if (stateTimer.isFinished()) {
            requestState(MetState.CRY)
            return
        }

        jumpCheckTimer.update(delta)
        if (jumpCheckTimer.isFinished()) {
            jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY)
            if (tryJumpUpTo(helmetBounds)) {
                jumpUpToLedge(stepJump = false)
                return
            }
        }

        faceTarget(helmetBounds)
        if (!runOrJumpAhead(runSpeed, delta, helmetBounds)) requestState(MetState.CRY)
    }

    private fun updatePickupHelmet(delta: Float) {
        stopRunning()
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.SHIELDING)
    }

    private fun updateCry(delta: Float) {
        stopRunning()
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.DESPERATE_WIND_UP)
    }

    private fun updateDesperateWindUp(delta: Float) {
        stopRunning()
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.DESPERATE_RUN)
    }

    private fun updateHelmetLand(delta: Float) {
        stopRunning()
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.SHIELDING)
    }

    private fun updateDesperateRun(delta: Float) {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            stopRunning()
            return
        }

        jumpCheckTimer.update(delta)
        val planNow = jumpCheckTimer.isFinished()
        if (planNow) {
            jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY_DESPERATE)
            if (tryJumpUpToPlayer(runSpeed * DESPERATE_SPEED_SCALAR)) {
                jumpUpToLedge(stepJump = false)
                return
            }
        }

        if (waitsBelowPlayer) {
            runBelowPlayer(delta)
            return
        }

        blockedAhead = !runOrJumpAhead(
            runSpeed * DESPERATE_SPEED_SCALAR, delta, targetPlayer.body.getBounds(playerBounds), mayPlanJumps = planNow
        )
        if (state != MetState.DESPERATE_RUN) return
        if (blockedAhead) facePlayer()

        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.DESPERATE_PAUSE)
    }

    private fun updateDesperatePause(delta: Float) {
        stopRunning()
        if (waitsBelowPlayer) {
            updateWaitBelowPlayer(delta)
            return
        }
        facePlayer()
        stateTimer.update(delta)
        if (stateTimer.isFinished()) requestState(MetState.DESPERATE_RUN)
    }

    /** The stateTimer goes to its end, so that the Met runs at once when the wait ends. */
    private fun updateWaitBelowPlayer(delta: Float) {
        stateTimer.setToEnd()
        val distance = sidewaysDistanceToPlayer()
        if (distance > WAIT_ARRIVAL_TOLERANCE * ConstVals.PPM) faceTarget(playerBounds)
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return

        jumpCheckTimer.update(delta)
        if (jumpCheckTimer.isFinished()) {
            jumpCheckTimer.resetDuration(JUMP_CHECK_DELAY_DESPERATE)
            if (tryJumpUpToPlayer(runSpeed * DESPERATE_SPEED_SCALAR)) {
                jumpUpToLedge(stepJump = false)
                return
            }
        }

        val playerMovedAway = distance > WAIT_MIN_FOLLOW_DISTANCE * ConstVals.PPM &&
            targetPlayer.isBehaviorActive(BehaviorType.WALL_SLIDING)
        if (!playerMovedAway) return
        val canFollow = hasFloorAhead(
            speed = runSpeed * DESPERATE_SPEED_SCALAR,
            delta = delta
        )
        if (canFollow) requestState(MetState.DESPERATE_RUN)
    }

    /** Stays on the present ground, also at a safe drop, so that the Met does not leave a ledge below the player. */
    private fun runBelowPlayer(delta: Float) {
        val distance = sidewaysDistanceToPlayer()
        val step = maxOf(delta, services.settings.performance.fixedStep)
        val speed = minOf(runSpeed * DESPERATE_SPEED_SCALAR, distance / (step * ConstVals.PPM))
        faceTarget(playerBounds)
        val hasFloorAhead = hasFloorAhead(
            speed = speed,
            delta = delta
        )
        if (distance <= WAIT_ARRIVAL_TOLERANCE * ConstVals.PPM || !hasFloorAhead) {
            requestState(MetState.DESPERATE_PAUSE)
            return
        }
        blockedAhead = false
        setRunVelocity(maxOf(speed - runSpeedLostToHeadwind, 0f))
    }

    private fun sidewaysDistanceToPlayer(): Float {
        GravityFrame.toLocal(
            direction = direction,
            world = targetPlayer.body.getBounds(playerBounds),
            out = localTarget
        )
        GravityFrame.toLocal(
            direction = direction,
            world = body.getBounds(worldBounds),
            out = planStart
        )
        return abs(centerX(localTarget) - centerX(planStart))
    }

    private fun hasFloorAhead(speed: Float, delta: Float) =
        groundAhead(
            speed = speed,
            delta = delta
        ) == GroundAhead.FLOOR

    private fun groundAhead(speed: Float, delta: Float): GroundAhead {
        val step = maxOf(delta, services.settings.performance.fixedStep)
        return groundProbe.checkAhead(
            facing = facing,
            direction = direction,
            lead = speed * step * ConstVals.PPM,
            maxDrop = MAX_SAFE_DROP * ConstVals.PPM
        )
    }

    private fun canWalkOn(speed: Float): Boolean {
        val ahead = groundAhead(
            speed = speed,
            delta = frameDelta
        )
        return ahead == GroundAhead.FLOOR || ahead == GroundAhead.SAFE_DROP
    }

    private fun runOrJumpAhead(speed: Float, delta: Float, target: GameRectangle, mayPlanJumps: Boolean = true): Boolean {
        val ahead = groundAhead(
            speed = speed,
            delta = delta
        )
        when (ahead) {
            GroundAhead.FLOOR, GroundAhead.SAFE_DROP -> {
                setRunVelocity(maxOf(speed - runSpeedLostToHeadwind, 0f))
                return true
            }
            GroundAhead.PIT -> if (mayPlanJumps && isPastFront(target) && planGapJump(target)) {
                requestState(MetState.JUMPING)
                return true
            }
            GroundAhead.WALL -> if (mayPlanJumps && planStepJump(target)) {
                jumpUpToLedge(stepJump = true)
                return true
            }
        }

        stopRunning()
        return false
    }

    private fun tryJumpUpTo(target: GameRectangle, speed: Float = runSpeed): Boolean {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return false
        GravityFrame.toLocal(direction, target, localTarget)
        GravityFrame.toLocal(direction, body.getBounds(worldBounds), planStart)
        if (localTarget.getY() - planStart.getY() < PLAYER_ABOVE_MIN * ConstVals.PPM) return false
        if (abs(centerX(localTarget) - centerX(planStart)) > PLAYER_ABOVE_MAX_DX * ConstVals.PPM) return false
        val previousFacing = facing
        facing = if (centerX(localTarget) > centerX(planStart)) Facing.RIGHT else Facing.LEFT
        val planned = planJump(
            candidates = PLATFORM_JUMPS,
            goal = platformGoal,
            target = target,
            minRise = PLATFORM_MIN_RISE,
            mayKick = !canWalkOn(speed)
        )
        if (planned) return true
        facing = previousFacing
        return false
    }

    private fun tryJumpUpToPlayer(speed: Float = runSpeed): Boolean {
        val target = targetPlayer.body.getBounds(playerBounds)
        return tryJumpUpTo(
            target = target,
            speed = speed
        ) || (playerOnWallTimer.isFinished() && tryJumpAtPlayer())
    }

    /** The Met does not look at its own fall after it touches the player: the owner wants it to risk its death. */
    private fun tryJumpAtPlayer(): Boolean {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return false
        aimAtPlayer()
        GravityFrame.toLocal(
            direction = direction,
            world = body.getBounds(worldBounds),
            out = planStart
        )
        if (localPlayer.getY() < planStart.getMaxY()) return false
        val dx = centerX(localPlayer) - centerX(planStart)
        if (abs(dx) > PLAYER_ABOVE_MAX_DX * ConstVals.PPM) return false
        val towardPlayer = if (dx > 0f) Facing.RIGHT else Facing.LEFT
        jumpGoal = touchPlayerGoal
        jumpDirection = direction
        val planned = jumpPlanner.planWithKicks(
            facing = towardPlayer,
            direction = direction,
            candidates = TOUCH_JUMPS,
            minLandingY = jumpMinLandingY,
            goal = touchPlayerGoal,
            out = jumpPlan,
            touchTarget = localPlayer
        )
        if (planned) facing = towardPlayer
        return planned
    }

    /** A Met whose top is below the player's feet cannot touch the player, so its lowest useful y is one body lower. */
    private fun aimAtPlayer() {
        GravityFrame.toLocal(
            direction = direction,
            world = targetPlayer.body.getBounds(playerBounds),
            out = localPlayer
        )
        jumpMinLandingY = localPlayer.getY() - body.getHeight()
    }

    private fun planGapJump(target: GameRectangle) = planJump(
        candidates = GAP_JUMPS,
        goal = gapGoal,
        target = target,
        minRise = Float.NEGATIVE_INFINITY
    )

    private fun planStepJump(target: GameRectangle) = planJump(
        candidates = STEP_JUMPS,
        goal = stepGoal,
        target = target,
        minRise = STEP_MIN_RISE,
        mayKick = isPastFront(target)
    )

    /**
     * The [goal] reads [jumpGoalFacing], [planStart] and [localTarget] again at each wall contact of the jump, so
     * nothing may write them while the Met is in JUMPING or WALL_CLING.
     */
    private fun planJump(
        candidates: Array<Vector2>,
        goal: (GameRectangle) -> Boolean,
        target: GameRectangle,
        minRise: Float,
        mayKick: Boolean = true
    ): Boolean {
        GravityFrame.toLocal(direction, target, localTarget)
        GravityFrame.toLocal(direction, body.getBounds(worldBounds), planStart)
        jumpGoal = goal
        jumpGoalFacing = facing
        jumpDirection = direction
        jumpMinLandingY = planStart.getY() + minRise * ConstVals.PPM
        if (!mayKick) {
            return jumpPlanner.plan(
                facing = facing,
                direction = direction,
                candidates = candidates,
                goal = goal,
                out = jumpPlan
            )
        }
        return jumpPlanner.planWithKicks(
            facing = facing,
            direction = direction,
            candidates = candidates,
            minLandingY = jumpMinLandingY,
            goal = goal,
            out = jumpPlan
        )
    }

    private fun planHop(): Boolean {
        jumpGoal = null
        return jumpPlanner.plan(
            facing = facing,
            direction = direction,
            candidates = HOP_JUMPS,
            goal = hopGoal,
            out = jumpPlan
        )
    }

    private fun dodgeIncomingShots() {
        val exposed = state == MetState.POP_UP || state == MetState.RUNNING || desperate
        forgetDeadShots()
        if (!exposed || !body.isSensing(BodySense.FEET_ON_GROUND)) return

        GravityFrame.toLocal(direction, body.getBounds(worldBounds), planStart)
        for (entity in MegaGameEntities.getOfType(EntityType.PROJECTILE)) {
            if (entity !is IProjectileEntity || entity !is IBodyEntity || judgedShots.contains(entity)) continue
            if (entity.owner.asPlayer == null || !isShotComing(entity)) continue
            judgedShots.add(entity)
            if (services.random.nextInt(1, DODGE_CHANCE_DENOMINATOR) != 1) continue
            dodge()
            return
        }
    }

    private fun isShotComing(shot: IBodyEntity): Boolean {
        GravityFrame.toLocal(direction, shot.body.getBounds(worldBounds), localLanding)
        val dx = centerX(localLanding) - centerX(planStart)
        if (abs(dx) > DODGE_RANGE * ConstVals.PPM) return false
        if (localLanding.getMaxY() < planStart.getY() || localLanding.getY() > planStart.getMaxY()) return false
        val localVelocity =
            GravityFrame.velocityToLocal(direction, shot.body.physics.velocity, GameObjectPools.fetch(Vector2::class))
        return localVelocity.x * dx < 0f
    }

    private fun dodge() {
        GameLogger.debug(TAG, "dodge(): wearingHelmet=$wearingHelmet")
        if (wearingHelmet) {
            requestState(MetState.SHIELDING)
            return
        }
        if (planHop()) requestState(MetState.JUMPING)
    }

    private fun forgetDeadShots() {
        judgedShots.forEach { if (!it.existenceState.liveNow) shotsToForget.add(it) }
        shotsToForget.forEach { judgedShots.remove(it) }
        shotsToForget.clear()
    }

    /** A target beside the Met, or between it and a wall ahead, is not past its front: a jump on would only leave it. */
    private fun isPastFront(target: GameRectangle): Boolean {
        GravityFrame.toLocal(direction, target, localTarget)
        GravityFrame.toLocal(direction, body.getBounds(worldBounds), planStart)
        return (centerX(localTarget) - centerX(planStart)) * facing.value > planStart.getWidth() / 2f
    }

    private fun faceTarget(target: GameRectangle) {
        GravityFrame.toLocal(direction, target, localTarget)
        GravityFrame.toLocal(direction, body.getBounds(worldBounds), planStart)
        facing = if (centerX(localTarget) > centerX(planStart)) Facing.RIGHT else Facing.LEFT
    }

    private fun landsOnBothFeet(landing: GameRectangle): Boolean {
        val overhang = LANDING_MAX_OVERHANG * ConstVals.PPM
        val edge = LANDING_EDGE_TOLERANCE * ConstVals.PPM
        return footOnGround(landing.getX() + edge, landing.getY(), overhang - edge) &&
            footOnGround(landing.getMaxX() - overhang, landing.getY(), overhang - edge)
    }

    private fun footOnGround(localX: Float, localFootY: Float, width: Float): Boolean {
        val floorTolerance = LANDING_FLOOR_TOLERANCE * ConstVals.PPM
        localFoot.set(localX, localFootY - floorTolerance, width, 2f * floorTolerance)
        val surface = groundProbe.findGroundSurface(GravityFrame.toWorld(direction, localFoot, worldFoot), direction)
        return surface != GroundProbe.NO_GROUND
    }

    private fun centerX(rect: GameRectangle) = rect.getX() + rect.getWidth() / 2f

    private fun facePlayer() {
        facing = when (direction) {
            Direction.UP, Direction.DOWN -> if (targetPlayer.body.getX() > body.getX()) Facing.RIGHT else Facing.LEFT
            Direction.LEFT, Direction.RIGHT -> if (targetPlayer.body.getY() > body.getY()) Facing.RIGHT else Facing.LEFT
        }
    }

    private fun setRunVelocity(speed: Float) {
        val impulse = ConstVals.PPM * facing.value * if (body.isSensing(BodySense.IN_WATER)) (speed / 2f) else speed
        when (direction) {
            Direction.UP, Direction.DOWN -> body.physics.velocity.x = impulse
            Direction.LEFT, Direction.RIGHT -> body.physics.velocity.y = impulse
        }
    }

    private fun stopRunning() {
        when (direction) {
            Direction.UP, Direction.DOWN -> body.physics.velocity.x = 0f
            Direction.LEFT, Direction.RIGHT -> body.physics.velocity.y = 0f
        }
    }

    /**
     * The world finds contacts after the move and before the floor pushes the Met back up, so a speed into the floor
     * lowers the shield dome under a standing player's shot. On a slope the speed is the run speed, which follows it. On
     * flat ground it is 0: a Met that sinks as far as it runs in a step is pushed out sideways at each block seam, as if
     * at a wall, and never crosses it.
     * [releaseGroundHold] drops it on the first step off the ground, or a run off a ledge starts its fall at that speed.
     * The feet sense the floor before the body reaches it, so the hold also closes [gapAboveFeetBlocks] in one step.
     */
    private fun holdOnGround() {
        val local = GravityFrame.velocityToLocal(
            direction = direction,
            world = body.physics.velocity,
            out = GameObjectPools.fetch(Vector2::class)
        )
        heldOnGround = local.y <= 0f
        if (!heldOnGround) return
        val followSlopeSpeed = if (body.getFeetBlocks().any { it is GroundSlope }) abs(local.x) else 0f
        val closeGapSpeed = gapAboveFeetBlocks() / services.settings.performance.fixedStep
        GravityFrame.velocityToWorld(
            direction = direction,
            localX = local.x,
            localY = -maxOf(followSlopeSpeed, closeGapSpeed),
            out = body.physics.velocity
        )
    }

    private fun gapAboveFeetBlocks(): Float {
        val feetBlocks = body.getFeetBlocks()
        if (feetBlocks.isEmpty) return 0f
        GravityFrame.toLocal(
            direction = direction,
            world = body.getBounds(worldBounds),
            out = localBody
        )
        var supportTop = Float.NEGATIVE_INFINITY
        for (block in feetBlocks) {
            GravityFrame.toLocal(
                direction = direction,
                world = block.body.getBounds(supportBounds),
                out = localSupport
            )
            supportTop = maxOf(supportTop, localSupport.getMaxY())
        }
        return maxOf(localBody.getY() - supportTop, 0f)
    }

    /**
     * `StandardCollisionHandler` lifts a falling body back onto a block corner that it overlaps by more than one fall
     * step, so a Met that does not stand on the block (its feet off it, or when blown away, its centre past the edge)
     * would hang there in the air; this slides it off, away from the block.
     */
    private fun slideOffLedge(standWidth: Float) {
        if (rising()) return
        GravityFrame.toLocal(direction, body.getBounds(worldBounds), localBody)
        val centerX = centerX(localBody)
        val footY = localBody.getY()
        if (footOnGround(centerX - standWidth / 2f, footY, standWidth)) return
        val groundOnLeft = footOnGround(localBody.getX(), footY, centerX - localBody.getX())
        val groundOnRight = footOnGround(centerX, footY, localBody.getMaxX() - centerX)
        val slideDirection = when {
            groundOnLeft && groundOnRight -> facing.value
            groundOnLeft -> 1
            groundOnRight -> -1
            else -> return
        }
        val step = LEDGE_SLIDE_SPEED * services.settings.performance.fixedStep * ConstVals.PPM
        body.translate(
            GravityFrame.velocityToWorld(
                direction = direction,
                localX = slideDirection * step,
                localY = 0f,
                out = GameObjectPools.fetch(Vector2::class)
            )
        )
    }

    private fun releaseGroundHold() {
        heldOnGround = false
        val local = GravityFrame.velocityToLocal(
            direction = direction,
            world = body.physics.velocity,
            out = GameObjectPools.fetch(Vector2::class)
        )
        GravityFrame.velocityToWorld(
            direction = direction,
            localX = local.x,
            localY = maxOf(local.y, 0f),
            out = body.physics.velocity
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(FEET_WIDTH * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture = addSideFixture(
            body = body,
            side = ConstKeys.LEFT
        )
        val rightFixture = addSideFixture(
            body = body,
            side = ConstKeys.RIGHT
        )
        debugShapes.add { if (leftFixture.isActive()) leftFixture else null }
        debugShapes.add { if (rightFixture.isActive()) rightFixture else null }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val clinging = state == MetState.WALL_CLING
            leftFixture.setActive(clinging || state == MetState.JUMPING)
            rightFixture.setActive(clinging || state == MetState.JUMPING)

            val blownAway = state == MetState.BLOWN_AWAY
            val waitingForLiftOff = blownAway && !stateTimer.isFinished()
            val clampX = when {
                desperate -> VELOCITY_CLAMP_X * DESPERATE_SPEED_SCALAR
                waitingForLiftOff -> maxOf(VELOCITY_CLAMP_X, abs(blownCryCarriedVelocityX) / ConstVals.PPM)
                else -> VELOCITY_CLAMP_X + abs(jumpPushCancelX) / ConstVals.PPM
            }
            body.physics.velocityClamp.set(
                when {
                    direction.isVertical() -> GameObjectPools.fetch(Vector2::class).set(clampX, VELOCITY_CLAMP_Y)
                    else -> GameObjectPools.fetch(Vector2::class).set(VELOCITY_CLAMP_Y, clampX)
                }
            ).scl(ConstVals.PPM.toFloat())

            val poweredRise = blownAway && liftedByPush && !frozen
            val gravity = when {
                waitingForLiftOff || poweredRise || clinging -> 0f
                blownAway -> BLOWN_GRAVITY
                body.isSensing(BodySense.FEET_ON_GROUND) -> GRAVITY_ON_GROUND
                else -> GRAVITY_IN_AIR
            }
            val gravityVec = GameObjectPools.fetch(Vector2::class)
            when (direction) {
                Direction.UP -> gravityVec.set(0f, -gravity)
                Direction.DOWN -> gravityVec.set(0f, gravity)
                Direction.LEFT -> gravityVec.set(gravity, 0f)
                Direction.RIGHT -> gravityVec.set(-gravity, 0f)
            }.scl(ConstVals.PPM.toFloat())
            body.physics.gravity.set(gravityVec)
            when {
                blownAway -> heldOnGround = false
                body.isSensing(BodySense.FEET_ON_GROUND) -> holdOnGround()
                heldOnGround -> releaseGroundHold()
            }
            if (blownAway && !waitingForLiftOff) {
                body.physics.velocity.y = if (poweredRise) BLOWN_RISE_SPEED * ConstVals.PPM
                else maxOf(body.physics.velocity.y, -BLOWN_MAX_FALL_SPEED * ConstVals.PPM)
            }
            if (waitingForLiftOff)
                body.physics.velocity.x = if (frozen) 0f else blownCryCarriedVelocityX * blownCryCarryLeft()
            when {
                blownAway -> if (!waitingForLiftOff && !liftedByPush)
                    slideOffLedge(2f * LANDING_EDGE_TOLERANCE * ConstVals.PPM)
                !body.isSensing(BodySense.FEET_ON_GROUND) -> slideOffLedge(FEET_WIDTH * ConstVals.PPM)
            }

            pushComponent.setScale(BLOW_AWAY_KIND, if (waitingForLiftOff) 0f else STORM_PUSH_SCALE)
            body.fixtures.get(FixtureType.SHIELD).first().setActive(shielded)
            body.fixtures.get(FixtureType.DAMAGEABLE).first().setActive(!shielded)
        }
        body.postProcess.put(ConstKeys.DEFAULT) { cancelPushOnJumpTrack() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        HalfDomeShield(body, MetHelmet.DOME_RADIUS * ConstVals.PPM, direction = { direction }, passes = { false })
        val component = BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
        body.fixtures.get(FixtureType.SHIELD).first().setReceiver(Receivers.HIT_BY_PROJECTILE, ::onHitByProjectile)
        return component
    }

    /** Active only in a jump: the fixture finds wall faces, and it must not carry the Met along with a moving block. */
    private fun addSideFixture(body: Body, side: String): Fixture {
        val fixture = Fixture(
            body = body,
            type = FixtureType.SIDE,
            rawShape = GameRectangle().setSize(SIDE_WIDTH * ConstVals.PPM, SIDE_HEIGHT * ConstVals.PPM),
            active = false
        )
        fixture.putProperty(ConstKeys.SIDE, side)
        fixture.offsetFromBodyAttachment.x = (if (side == ConstKeys.LEFT) -1f else 1f) * body.getWidth() / 2f
        fixture.setReceiver(Receivers.STICK_TO_BLOCK) { _, _ -> false }
        fixture.setReceiver(Receivers.FILTER) { it.getType() == FixtureType.BLOCK }
        fixture.drawingColor = Color.YELLOW
        body.addFixture(fixture)
        return fixture
    }

    private fun airborneNoHelmetPoseOr(groundPose: MetPose) =
        if (body.isSensing(BodySense.FEET_ON_GROUND)) groundPose else MetPose.NO_HELMET_JUMP

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 4))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = damageBlink

            val facesLeft = facing == Facing.LEFT
            // TODO: the sprite faces the wrong way for RIGHT gravity in the other states
            val flipX = if (state == MetState.WALL_CLING && direction == Direction.RIGHT) !facesLeft else facesLeft
            val flipY = direction == Direction.DOWN
            sprite.setFlip(flipX, flipY)

            val rotation = when (direction) {
                Direction.UP, Direction.DOWN -> 0f
                Direction.LEFT -> 90f
                Direction.RIGHT -> 270f
            }
            sprite.setOriginCenter()
            sprite.rotation = rotation

            val position = when (direction) {
                Direction.UP -> Position.BOTTOM_CENTER
                Direction.DOWN -> Position.TOP_CENTER
                Direction.LEFT -> Position.CENTER_RIGHT
                Direction.RIGHT -> Position.CENTER_LEFT
            }
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)
        }

        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            if (frozen) "frozen"
            else {
                val pose = when (state) {
                    MetState.SHIELDING -> MetPose.LAY_DOWN
                    MetState.POP_UP -> MetPose.POP_UP
                    MetState.RUNNING -> MetPose.RUN
                    MetState.JUMP_CROUCH -> MetPose.JUMP_CROUCH
                    MetState.JUMPING -> if (wearingHelmet) MetPose.JUMP else MetPose.NO_HELMET_JUMP
                    MetState.WALL_CLING -> if (wearingHelmet) MetPose.WALL_CLING else MetPose.NO_HELMET_WALL_CLING
                    MetState.STUNNED -> MetPose.STUNNED
                    MetState.HELMET_LAND -> MetPose.HELMET_LAND
                    MetState.FETCH_HELMET -> airborneNoHelmetPoseOr(MetPose.WORRIED_RUN)
                    MetState.PICKUP_HELMET -> MetPose.PICKUP
                    MetState.CRY -> MetPose.CRY
                    MetState.DESPERATE_WIND_UP -> airborneNoHelmetPoseOr(MetPose.NO_HELMET_WIND_UP)
                    MetState.DESPERATE_RUN ->
                        airborneNoHelmetPoseOr(if (blockedAhead) MetPose.NO_HELMET_STAND else MetPose.NO_HELMET_RUN)
                    MetState.DESPERATE_PAUSE -> MetPose.NO_HELMET_STAND
                    MetState.SHELTERING -> if (runningToLee) MetPose.RUN else MetPose.LAY_DOWN
                    MetState.BLOWN_AWAY -> if (stateTimer.isFinished()) MetPose.BLOWN else MetPose.BLOWN_CRY
                }
                typePoseKeys[pose.ordinal]
            }
        }
        val animations = objectMapOf<String, IAnimation>("frozen" pairTo Animation(atlas!!.findRegion("Met/frozen"), loop = false))
        // TODO: the SnowMet frames are not NES palette colors (art.md); recolor them in a future art branch
        MET_TYPE_FOLDERS.forEach { entry ->
            val prefix = entry.key
            val folder = entry.value
            animations.put("${prefix}Run", Animation(atlas!!.findRegion("$folder/Run"), 1, 2, 0.125f, loop = true))
            animations.put("${prefix}PopUp", Animation(atlas!!.findRegion("$folder/PopUp"), loop = false))
            animations.put("${prefix}LayDown", Animation(atlas!!.findRegion("$folder/LayDown"), loop = false))
            animations.put(
                "${prefix}JumpCrouch",
                Animation(
                    atlas!!.findRegion("$folder/JumpCrouch"), 1, JUMP_CROUCH_FRAMES, JUMP_CROUCH_FRAME_DURATION,
                    loop = false
                )
            )
            animations.put(
                "${prefix}Jump",
                Animation(atlas!!.findRegion("$folder/Jump"), 1, JUMP_FRAMES, JUMP_FRAME_DURATION, loop = true)
            )
            animations.put("${prefix}WallCling", Animation(atlas!!.findRegion("$folder/WallCling"), loop = false))
            animations.put(
                "${prefix}NoHelmetWallCling",
                Animation(atlas!!.findRegion("$folder/NoHelmetWallCling"), loop = false)
            )
            animations.put("${prefix}Stunned", Animation(atlas!!.findRegion("$folder/Stunned"), 1, 4, 0.1f, loop = true))
            animations.put(
                "${prefix}HelmetLand",
                Animation(atlas!!.findRegion("$folder/HelmetLand"), 1, HELMET_LAND_FRAMES, HELMET_LAND_FRAME_DURATION, loop = false)
            )
            animations.put("${prefix}NoHelmetRun", Animation(atlas!!.findRegion("$folder/NoHelmetRun"), 1, 2, 0.1f, loop = true))
            animations.put("${prefix}NoHelmetStand", Animation(atlas!!.findRegion("$folder/NoHelmetStand"), loop = false))
            animations.put(
                "${prefix}NoHelmetWindUp",
                Animation(
                    region = atlas!!.findRegion("$folder/NoHelmetWindUp"),
                    rows = 1,
                    columns = WIND_UP_FRAMES,
                    frameDuration = WIND_UP_FRAME_DURATION,
                    loop = false
                )
            )
            animations.put("${prefix}WorriedRun", Animation(atlas!!.findRegion("$folder/WorriedRun"), 1, 2, 0.1f, loop = true))
            animations.put(
                "${prefix}Pickup",
                Animation(atlas!!.findRegion("$folder/Pickup"), 1, PICKUP_FRAMES, PICKUP_FRAME_DURATION, loop = false)
            )
            animations.put("${prefix}Cry", Animation(atlas!!.findRegion("$folder/Cry"), 1, 2, 0.15f, loop = true))
            animations.put("${prefix}NoHelmetJump", Animation(atlas!!.findRegion("$folder/NoHelmetJump"), loop = false))
        }
        animations.put(
            "BlownCry",
            Animation(atlas!!.findRegion("Met/BlownCry"), 1, BLOWN_CRY_FRAMES, BLOWN_CRY_FRAME_DURATION, loop = true)
        )
        animations.put(
            "Blown", Animation(atlas!!.findRegion("Met/Blown"), 1, BLOWN_FRAMES, BLOWN_FRAME_DURATION, loop = true)
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }
}
