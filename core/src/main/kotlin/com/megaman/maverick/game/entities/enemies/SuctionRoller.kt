package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.isAnyBehaviorActive
import com.maverick.game.engine.players.PlayerSlot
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
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFlattenable
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getOpposingPosition
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A hit area in texels of the unflipped 32x32 frame: x from the left edge, y from the bottom edge. */
private class HitTexels(val x: Int, val y: Int, val width: Int, val height: Int)

class SuctionRoller(services: MegaServices) : AbstractEnemy(
    services = services,
    size = Size.SMALL
), IFreezableEntity, IFaceable, IDirectional, IFlattenable {

    companion object {
        const val TAG = "SuctionRoller"

        internal const val GRAVITY = 15.0f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = 0f,
            air = GRAVITY
        )
        internal const val VEL_X = 2.5f
        private const val VEL_Y = 2.5f
        private const val HOP_LIFT = 0.1f
        private const val HOP_DUR = 0.5f
        private const val LOOK_AHEAD_MARGIN = 0.05f
        private const val PROBE_INSET = 0.01f
        private const val HEAD_PROBE_INSET = 0.1f
        private const val WALL_PROBE_REACH = 0.07f
        private const val WALL_SETTLE_DEPTH = 0.1f
        internal const val SIDE_SENSOR_BELOW_CENTER = 0.25f
        internal const val SIDE_SENSOR_ABOVE_CENTER = 0.75f
        private const val STALL_DUR = 0.25f
        private const val STALL_DIST = 0.1f
        private const val WALK_FRAMES = 5
        private const val REACH_REFRESH_DUR = 0.5f
        private const val UNREACHABLE_CONFIRM_DUR = 0.3f
        private const val STARE_MIN_DUR = 0.5f
        private const val STARE_ARRIVE_DIST = 0.1f
        private const val STARE_LEASH_SLACK = 1.5f
        private const val WALK_LIFT_FRAME = 2
        private const val TEXELS_PER_TILE = 16
        private const val HIT_AREAS_MAX = 3
        private const val PLANT_SWING_DUR = 0.05f
        private const val PLANT_DROP_DUR = 0.05f
        private const val PLANT_SLAM_DUR = 0.1f
        private const val PLANT_REBOUND_DUR = 0.1f
        private val PLANT_KEYS = arrayOf(
            "plant_cup_back",
            "plant_cup_top",
            "plant_cup_front"
        )
        private const val STARE_EYE_OPEN_DUR = 1.4f
        private const val STARE_SQUINT_DUR = 0.05f
        private const val STARE_SHUT_DUR = 0.1f
        private const val STARE_BLINK_DUR = STARE_SQUINT_DUR + STARE_SHUT_DUR
        private const val STARE_LOOKS = 5
        private const val STARE_LOOK_UP_DEG = 67.5f
        private const val STARE_LOOK_SLANT_DEG = 22.5f
        private val STARE_BLINK_KEYS = arrayOf(
            "stare_blink",
            "stare_blink_flat",
            "stare_blink_left"
        )
        private val STARE_LOOK_KEYS = arrayOf(
            "stare_up",
            "stare_up_forward",
            "stare_forward",
            "stare_down_forward",
            "stare_down"
        )
        // The slanted and forward looks with the glint on the right while the eye looks left (the roller unflipped).
        // Look i (1 to 3) of STARE_LOOK_KEYS has its left-looking twin at index i - 1 here. The flat looks have no twin.
        private val STARE_LEFT_LOOK_KEYS = arrayOf(
            "stare_up_forward_left",
            "stare_forward_left",
            "stare_down_forward_left"
        )
        private val FLAT_STARE_KEYS = arrayOf("stare_up", "stare_down", "stare_blink_flat")
        private const val VISITED_NODES = 64
        private const val NO_NODE = -1

        private const val FLATTEN_FLOOR_TOLERANCE = 0.25f
        private const val FLATTEN_FINISH_SPEED = 3f
        private const val FLATTEN_UNPRESSED_FRAMES = 2
        private const val FLATTENED_SPRITE_PRIORITY_VALUE = -1
        private const val PANCAKE_DUR = 1.5f
        private const val PANCAKE_BLINK_DUR = 0.6f
        private const val PANCAKE_BLINK_INTERVAL = 0.1f

        private const val FLATTEN_SINK_START = 2f / 3f
        private const val DRUM_REST_HEIGHT_MAX = 0.5f
        private const val DRUM_REST_HEIGHT_PANCAKE = 0.3125f

        private val FLATTEN_KEYS = gdxArrayOf("flatten1", "flatten2", "flatten3", "pancake")

        private val EYE_SQUAT = HitTexels(x = 10, y = 0, width = 12, height = 16)
        private val EYE_HALF_UP = HitTexels(x = 10, y = 0, width = 12, height = 20)
        private val EYE_UP = HitTexels(x = 10, y = 0, width = 12, height = 22)
        private val CUPS_FLAT = HitTexels(x = 1, y = 0, width = 30, height = 5)
        private val SQUAT = arrayOf(EYE_SQUAT, CUPS_FLAT)
        private val STEP_RIGHT = arrayOf(
            EYE_UP,
            HitTexels(x = 4, y = 0, width = 16, height = 5),
            HitTexels(x = 23, y = 13, width = 6, height = 17)
        )
        private val STEP_LEFT = arrayOf(
            EYE_UP,
            HitTexels(x = 12, y = 0, width = 16, height = 5),
            HitTexels(x = 3, y = 13, width = 6, height = 17)
        )
        private val SWING_RIGHT = arrayOf(
            EYE_HALF_UP,
            HitTexels(x = 2, y = 0, width = 16, height = 5),
            HitTexels(x = 24, y = 10, width = 8, height = 4)
        )
        private val SWING_LEFT = arrayOf(
            EYE_HALF_UP,
            HitTexels(x = 14, y = 0, width = 16, height = 5),
            HitTexels(x = 0, y = 10, width = 8, height = 4)
        )

        /**
         * The eye and the cups drawn in each frame, eye first: change them with the art. A key not here is squat.
         * The plant rebound frames have stray cup pixels that no area covers.
         */
        private val HIT_AREAS = objectMapOf(
            "walk" pairTo arrayOf(
                SQUAT,
                SQUAT,
                STEP_RIGHT,
                arrayOf(
                    EYE_UP,
                    HitTexels(x = 8, y = 0, width = 16, height = 5),
                    HitTexels(x = 8, y = 24, width = 16, height = 7)
                ),
                STEP_LEFT
            ),
            "plant_cup_back" pairTo arrayOf(SWING_RIGHT, SQUAT, SQUAT),
            "plant_cup_top" pairTo arrayOf(STEP_LEFT, SWING_LEFT, SQUAT, SQUAT),
            "plant_cup_front" pairTo arrayOf(SWING_LEFT, SQUAT, SQUAT)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf(
            "walk" pairTo AnimationDef(1, 5, 0.1f, true),
            "frozen" pairTo AnimationDef(),
            "flatten1" pairTo AnimationDef(),
            "flatten2" pairTo AnimationDef(),
            "flatten3" pairTo AnimationDef(),
            "pancake" pairTo AnimationDef()
        )
    }

    private enum class SurfaceState { SPAWN, WALK, CLIMB, HOP, FALL, LATCH, STARE }

    override lateinit var facing: Facing

    /**
     * Reads the frame of the surface the roller holds; a write only requests a gravity. On a surface the frame stays
     * until the roller leaves that surface, so the two can differ for as long as it holds on.
     */
    override var direction: Direction
        get() = body.direction
        set(value) = onGravityRequest(
            value = value,
            sensesOfThisStepStale = true
        )

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)
    private lateinit var groundProbe: GroundProbe

    private var state = SurfaceState.SPAWN
    private var latchedOf = SurfaceState.WALK
    private var turnSeen = false
    private val latchTimer = Timer(ConstVals.GAME_CAM_ROTATE_TIME)
    private val hopTimer = Timer(HOP_DUR)
    private var hopLiftPending = false

    /** Set by a frame turn until the feet touch: the turned side sensors can sit inside the surface left behind. */
    private var wallsIgnored = false

    private var gravityDirection = Direction.UP
    private var lastWorldGravity = Direction.UP

    private var lastReadSerial = Body.NO_STEP

    /** A step whose contacts were found with the fixtures of the frame before a turn: its senses must not be read. */
    private var staleSerial = Body.NO_STEP

    private val progressAnchor = Vector2()
    private val stallTimer = Timer(STALL_DUR)

    private var travel = Direction.RIGHT
    private val bodyBounds = GameRectangle()
    private val blockBounds = GameRectangle()
    private val localBounds = GameRectangle()
    private val probeArea = GameRectangle()
    private var feetEdge = Float.NEGATIVE_INFINITY
    private var feetSurface = 0f

    private lateinit var reach: SuctionRollerReach
    private val viewBounds = GameRectangle()
    private val playerBounds = GameRectangle()
    private val reachRefreshTimer = Timer(REACH_REFRESH_DUR)
    private val unreachableConfirmTimer = Timer(UNREACHABLE_CONFIRM_DUR)
    private var unreachablePending = false
    private var unreachableConfirmed = false

    private var lastRunReachable = true
    private var reachPlayersKey = 0
    private var reachViewX = Int.MIN_VALUE
    private var reachViewY = Int.MIN_VALUE
    private var reachGravity = Direction.UP
    private var reachTarget = -1
    private var realNode = NO_NODE
    private val visitedNodes = IntArray(VISITED_NODES)
    private var visitedCount = 0
    private val stareTimer = Timer(STARE_MIN_DUR)
    private var stareSettled = false
    private var stareLeash = 0f

    /** Cleared by the key-change listener when the animator leaves the plant (end, freeze, flatten, latch, roll). */
    private var plantKey: String? = null
    private var animKey: String? = null
    private lateinit var animations: ObjectMap<String, IAnimation>
    private var stareEyeClock = 0f
    private var stareLook = 2

    private var isBeingFlattened = false
    private var flattenProgress = 0f
    private var drumFromLeft = false
    private var framesSincePressed = 0
    private val pancakeTimer = Timer(PANCAKE_DUR + PANCAKE_BLINK_DUR)
    private val pancakeBlinkTimer = Timer(PANCAKE_BLINK_INTERVAL)
    private var pancakeHidden = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            val walk = regions["walk"]
            regions.put("latch", TextureRegion(walk, 0, 0, walk.regionWidth / WALK_FRAMES, walk.regionHeight))
            STARE_BLINK_KEYS.forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            PLANT_KEYS.forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            val stareLeft = atlas.findRegion("$TAG/stare_left")
            val leftWidth = stareLeft.regionWidth / STARE_LEFT_LOOK_KEYS.size
            for (look in STARE_LEFT_LOOK_KEYS.indices) regions.put(
                STARE_LEFT_LOOK_KEYS[look],
                TextureRegion(stareLeft, look * leftWidth, 0, leftWidth, stareLeft.regionHeight)
            )
            val stare = atlas.findRegion("$TAG/stare")
            val lookWidth = stare.regionWidth / STARE_LOOKS
            for (look in 0 until STARE_LOOKS) regions.put(
                STARE_LOOK_KEYS[look],
                TextureRegion(stare, look * lookWidth, 0, lookWidth, stare.regionHeight)
            )
        }
        super.init()
        addComponent(defineAnimationsComponent())
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
        reach = SuctionRollerReach(this)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.positionOnPoint(spawn, Position.BOTTOM_CENTER)

        body.direction = Direction.UP
        gravityDirection = Direction.UP
        lastWorldGravity = Direction.UP
        facing = if (targetPlayer.body.getX() > body.getX()) Facing.RIGHT else Facing.LEFT

        state = SurfaceState.SPAWN
        latchedOf = SurfaceState.WALK
        turnSeen = false
        hopLiftPending = false
        wallsIgnored = false
        lastReadSerial = body.stepSerial
        staleSerial = body.stepSerial
        resetProgress()

        reach.ensurePlayerCapacity(services.players.capacity)
        reach.resetPlayers()
        resetReachability()
        reachRefreshTimer.reset()
        reachViewX = Int.MIN_VALUE
        reachViewY = Int.MIN_VALUE
        realNode = NO_NODE
        visitedCount = 0
        stareSettled = false
        stareLeash = 0f
        stareEyeClock = 0f
        stareLook = 2
        plantKey = null
        animKey = null

        frozen = false
        isBeingFlattened = false
        flattenProgress = 0f
        drumFromLeft = false
        framesSincePressed = 0
        pancakeTimer.reset()
        pancakeBlinkTimer.reset()
        pancakeHidden = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun canDamage(damageable: IDamageableEntity) = !isBeingFlattened && super.canDamage(damageable)

    override fun canBeDamagedBy(damager: IDamagerEntity) = !isBeingFlattened && super.canBeDamagedBy(damager)

    override fun flattenUnder(drum: GameRectangle): Float {
        if (!isBeingFlattened) {
            if (!canStartFlatten(drum)) return 0f
            startFlatten(drum)
        }

        framesSincePressed = 0
        flattenProgress = max(flattenProgress, axleProgress(drum))
        return drumRestHeight()
    }

    private fun canStartFlatten(drum: GameRectangle): Boolean {
        // TODO: a frozen SuctionRoller is not flattened; this may need tuning (ticket #118)
        if (frozen) return false
        return standsUprightOnFloor() && !isHealthDepleted() &&
            abs(drum.getY() - body.getY()) <= FLATTEN_FLOOR_TOLERANCE * ConstVals.PPM
    }

    private fun standsUprightOnFloor() = state != SurfaceState.CLIMB && state != SurfaceState.LATCH &&
        keepsMasterRules() && !latchPending() && body.stepSerial != staleSerial &&
        body.isSensing(BodySense.FEET_ON_GROUND)

    private fun startFlatten(drum: GameRectangle) {
        GameLogger.debug(TAG, "startFlatten()")
        isBeingFlattened = true
        flattenProgress = 0f
        drumFromLeft = axleX(drum) < body.getCenter().x
        setVelocityAlongFloor(0f)
        requestToPlaySound(
            source = SoundAsset.PANCAKE_SOUND,
            loop = false
        )
    }

    private fun axleX(drum: GameRectangle) = drum.getX() + drum.getWidth() / 2f

    private fun axleProgress(drum: GameRectangle): Float {
        val reach = (drum.getWidth() + body.getWidth()) / 2f
        val offset = body.getCenter().x - axleX(drum)
        val axleToCenter = if (drumFromLeft) offset else -offset
        return (1f - axleToCenter / reach).coerceIn(0f, 1f)
    }

    private fun drumRestHeight(): Float {
        if (flattenProgress <= FLATTEN_SINK_START) return DRUM_REST_HEIGHT_MAX * ConstVals.PPM
        val sunk = (flattenProgress - FLATTEN_SINK_START) / (1f - FLATTEN_SINK_START)
        return (DRUM_REST_HEIGHT_MAX + (DRUM_REST_HEIGHT_PANCAKE - DRUM_REST_HEIGHT_MAX) * sunk) * ConstVals.PPM
    }

    private fun flattenStage() = when {
        flattenProgress >= 1f -> 3
        flattenProgress > FLATTEN_SINK_START -> 2
        flattenProgress > 1f / 3f -> 1
        else -> 0
    }

    private fun updateFlatten(delta: Float) {
        setVelocityAlongFloor(0f)

        if (flattenProgress < 1f) {
            framesSincePressed++
            if (framesSincePressed > FLATTEN_UNPRESSED_FRAMES)
                flattenProgress = min(1f, flattenProgress + FLATTEN_FINISH_SPEED * delta)
            return
        }

        pancakeTimer.update(delta)
        if (pancakeTimer.time > PANCAKE_DUR) {
            pancakeBlinkTimer.update(delta)
            if (pancakeBlinkTimer.isFinished()) {
                pancakeHidden = !pancakeHidden
                pancakeBlinkTimer.reset()
            }
        }
        if (pancakeTimer.isFinished()) destroy()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (isBeingFlattened) {
                updateFlatten(delta)
                return@add
            }

            if (frozen) {
                setVelocityAlongFloor(0f)
                return@add
            }

            if (state == SurfaceState.LATCH) updateLatch(delta)

            val stepSerial = body.stepSerial
            if (stepSerial != lastReadSerial && stepSerial != staleSerial) {
                lastReadSerial = stepSerial
                updateSurfaceState(delta)
            }

            if (state == SurfaceState.STARE && stareSettled) updateStareEyes(delta)
            syncWorldGravity(sensesOfThisStepStale = true)
        }
    }

    private fun updateLatch(delta: Float) {
        latchTimer.update(delta)
        if (services.gameCamera.rotating) turnSeen = true
        else if (turnSeen || latchTimer.isFinished()) {
            state = latchedOf
            resetProgress()
        }
    }

    private fun updateSurfaceState(delta: Float) {
        val previous = state
        if (previous == SurfaceState.LATCH) return

        val feet = body.isSensing(BodySense.FEET_ON_GROUND)
        if (feet) wallsIgnored = false
        val wall = !wallsIgnored && FacingUtils.isFacingBlock(this)

        hopLiftPending = false
        if (previous == SurfaceState.HOP) hopTimer.update(delta)

        state = when {
            previous == SurfaceState.STARE && feet -> SurfaceState.STARE
            wall -> SurfaceState.CLIMB
            previous == SurfaceState.CLIMB -> SurfaceState.HOP
            feet -> SurfaceState.WALK
            previous == SurfaceState.HOP && !hopTimer.isFinished() -> SurfaceState.HOP
            else -> SurfaceState.FALL
        }
        if (previous != SurfaceState.CLIMB && state == SurfaceState.CLIMB) settleAgainstWall()
        if (previous == SurfaceState.CLIMB && state == SurfaceState.HOP) {
            hopLiftPending = true
            hopTimer.reset()
        }

        if (previous == SurfaceState.SPAWN && body.direction != gravityDirection) {
            if (holdsSurface()) startLatch() else letGo(sensesOfThisStepStale = true)
            return
        }

        if (feet && state != SurfaceState.STARE && targetPlayer.existenceState.liveAfterUpdate) facePlayer()

        when (state) {
            SurfaceState.CLIMB -> lookAheadOnWall(delta)
            SurfaceState.WALK -> {
                val outerEdge = SuctionRollerRules.atOuterEdge(
                    frame = body.direction,
                    gravity = gravityDirection
                )
                if (outerEdge == SuctionRollerOuterEdge.WRAP) lookAheadAtEdge(delta)
            }
            SurfaceState.FALL -> if (body.direction != gravityDirection) letGo(sensesOfThisStepStale = true)
            else -> {}
        }

        updateReachability(delta)
        when {
            state == SurfaceState.WALK && unreachableConfirmed -> enterStare()
            state == SurfaceState.STARE && lastRunReachable && stareTimer.isFinished() -> leaveStare()
        }
        if (state == SurfaceState.STARE) updateStare(delta)

        updateProgress(delta)
    }

    private fun updateReachability(delta: Float) {
        reachRefreshTimer.update(delta)
        if (unreachablePending) unreachableConfirmTimer.update(delta)
        if (state == SurfaceState.STARE) stareTimer.update(delta)
        if (services.gameCamera.rotating) return

        val players = services.players
        for (index in 0 until players.capacity) {
            val player = players.get(PlayerSlot(index))
            if (player == null || !players.isLive(player)) {
                reach.dropPlayer(index)
                continue
            }
            reach.updatePlayer(
                index = index,
                grounded = player.body.isSensing(BodySense.FEET_ON_GROUND) ||
                    player.isAnyBehaviorActive(BehaviorType.WALL_SLIDING, BehaviorType.CLIMBING),
                playerBounds = player.body.getBounds(playerBounds)
            )
        }

        val ppm = ConstVals.PPM.toFloat()
        services.gameCamera.getRotatedBounds(viewBounds)
        val viewX = MathUtils.floor(viewBounds.getX() / ppm)
        val viewY = MathUtils.floor(viewBounds.getY() / ppm)
        val playersKey = reach.playersKey()
        val target = targetPlayer.slot.index
        val keyChanged = playersKey != reachPlayersKey || viewX != reachViewX || viewY != reachViewY ||
            gravityDirection != reachGravity || target != reachTarget
        if (keyChanged) {
            reachPlayersKey = playersKey
            reachViewX = viewX
            reachViewY = viewY
            reachGravity = gravityDirection
            reachTarget = target
            visitedCount = 0
        }

        val node = currentNode()
        val nodeEntered = node != realNode
        realNode = node
        if (node == NO_NODE) return
        if (nodeEntered) logDrift(node)
        val runs = keyChanged || reachRefreshTimer.isFinished() || (nodeEntered && state != SurfaceState.STARE)
        if (!runs) return

        reachRefreshTimer.reset()
        val container = services.levelState.worldContainer
            ?: throw IllegalStateException("No world container: the level screen sets it at level start")
        reach.fill(
            container = container,
            viewBounds = viewBounds
        )
        val center = body.getCenter()
        val end = reach.run(
            centerX = center.x,
            centerY = center.y,
            frame = body.direction,
            climbing = state == SurfaceState.CLIMB,
            facing = facing,
            gravity = gravityDirection
        )
        if (end == SuctionRollerReachEnd.NO_START) return
        applyVerdict(end == SuctionRollerReachEnd.ARRIVE)
    }

    private fun applyVerdict(reachable: Boolean) {
        lastRunReachable = reachable
        if (state == SurfaceState.STARE) return
        when {
            reachable -> {
                unreachablePending = false
                unreachableConfirmed = false
            }
            !unreachablePending -> {
                unreachablePending = true
                unreachableConfirmTimer.reset()
            }
            unreachableConfirmTimer.isFinished() -> unreachableConfirmed = true
        }
    }

    private fun resetReachability() {
        unreachablePending = false
        unreachableConfirmed = false
        lastRunReachable = true
    }

    private fun currentNode(): Int {
        val climbing = state == SurfaceState.CLIMB
        if (!climbing && state != SurfaceState.WALK && state != SurfaceState.STARE) return NO_NODE
        val ppm = ConstVals.PPM.toFloat()
        val center = body.getCenter()
        val cell = ((MathUtils.floor(center.x / ppm) and 0xFFF) shl 12) or (MathUtils.floor(center.y / ppm) and 0xFFF)
        val mode = if (climbing) 1 else 0
        val facingBit = if (facing == Facing.RIGHT) 1 else 0
        return ((cell * 4 + body.direction.ordinal) * 2 + mode) * 2 + facingBit
    }

    private fun logDrift(node: Int) {
        if (state == SurfaceState.STARE) return
        for (index in 0 until visitedCount) {
            if (visitedNodes[index] != node) continue
            if (lastRunReachable) GameLogger.debug(
                tag = TAG,
                message = "rollout drift: node $node repeats while the rollout said reachable"
            )
            visitedCount = 0
            break
        }
        if (visitedCount == VISITED_NODES) visitedCount = 0
        visitedNodes[visitedCount] = node
        visitedCount++
    }

    private fun enterStare() {
        state = SurfaceState.STARE
        stareSettled = false
        plantKey = null
        stareEyeClock = 0f
        stareTimer.reset()
        unreachablePending = false
        unreachableConfirmed = false
        lastRunReachable = false
        resetProgress()
    }

    private fun leaveStare() {
        state = SurfaceState.WALK
        stareSettled = false
        resetReachability()
        resetProgress()
    }

    private fun updateStare(delta: Float) {
        if (!targetPlayer.existenceState.liveAfterUpdate || !reach.hasAnchor(targetPlayer.slot.index)) {
            stareSettled = true
            return
        }
        val ppm = ConstVals.PPM.toFloat()
        val along = body.direction.getRotatedClockwise()
        val target = targetPlayer.slot.index
        val spotX = reach.anchorCenterX(target) * ppm
        val spotY = reach.anchorCenterY(target) * ppm
        val center = body.getCenter()
        val offset = (spotX - center.x) * along.unitX() + (spotY - center.y) * along.unitY()
        if (stareSettled && plantKey == null && abs(offset) > stareLeash) stareSettled = false
        if (!stareSettled) {
            if (abs(offset) < STARE_ARRIVE_DIST * ppm) {
                settleStare(offset)
            } else {
                facing = if (offset > 0f) Facing.RIGHT else Facing.LEFT
                if (FacingUtils.isFacingBlock(this) || stareStopsAtEdge(delta)) settleStare(offset)
            }
        }
        if (stareSettled && plantKey == null) facePlayer()
    }

    private fun settleStare(offset: Float) {
        stareSettled = true
        stareLeash = abs(offset) + STARE_LEASH_SLACK * ConstVals.PPM
        val walkIndex = animations["walk"].getIndex()
        plantKey =
            if (animKey == "walk" && walkIndex >= WALK_LIFT_FRAME) PLANT_KEYS[walkIndex - WALK_LIFT_FRAME] else null
    }

    private fun settledStareKey(): String {
        val plant = plantKey
        return if (plant != null && !animations[plant].isFinished()) plant else stareKey()
    }

    private fun updateStareEyes(delta: Float) {
        stareEyeClock = (stareEyeClock + delta) % (STARE_EYE_OPEN_DUR + STARE_BLINK_DUR)
        val center = body.getCenter()
        val player = targetPlayer.body.getCenter()
        val dx = player.x - center.x
        val dy = player.y - center.y
        val up = body.direction
        val along = up.getRotatedClockwise()
        val forward = abs((dx * along.unitX() + dy * along.unitY()) * facing.value)
        val upward = dx * up.unitX() + dy * up.unitY()
        val angle = MathUtils.atan2(upward, forward) * MathUtils.radiansToDegrees
        stareLook = when {
            angle > STARE_LOOK_UP_DEG -> 0
            angle > STARE_LOOK_SLANT_DEG -> 1
            angle > -STARE_LOOK_SLANT_DEG -> 2
            angle > -STARE_LOOK_UP_DEG -> 3
            else -> 4
        }
    }

    // Settled, the glint stays on the roller's right: facing left draws the left-looking art unflipped, and facing
    // right draws the plain art flipped (see the sprite pre-process). The flat looks are always flipped.
    private fun stareKey(): String {
        val flat = stareLook == 0 || stareLook == STARE_LOOKS - 1
        val left = facing == Facing.LEFT
        return when {
            stareEyeClock < STARE_EYE_OPEN_DUR ->
                if (left && !flat) STARE_LEFT_LOOK_KEYS[stareLook - 1] else STARE_LOOK_KEYS[stareLook]

            flat -> "stare_blink_flat"
            left -> "stare_blink_left"
            else -> "stare_blink"
        }
    }

    private fun stareStopsAtEdge(delta: Float): Boolean {
        travel = travelAxis()
        findFeetEdge()
        if (feetEdge == Float.NEGATIVE_INFINITY) return false
        val ppm = ConstVals.PPM.toFloat()
        val center = body.getCenter()
        val frontAlongTravel = center.x * travel.unitX() + center.y * travel.unitY() + 0.5f * ppm
        if (frontAlongTravel + VEL_X * ppm * delta < feetEdge) return false
        val floorBeyond = setProbeArea(
            travelMin = feetEdge + PROBE_INSET * ppm,
            travelMax = feetEdge + 0.5f * ppm,
            upMin = feetSurface - 0.5f * ppm,
            upMax = feetSurface - PROBE_INSET * ppm
        )
        return !groundProbe.overlapsBlockingSolid(floorBeyond)
    }

    private fun holdsSurface() =
        state == SurfaceState.WALK || state == SurfaceState.CLIMB || state == SurfaceState.STARE

    /**
     * A world gravity change that this roller will latch on in its next body pre-process. A roller that updates before
     * the gravity switch in update order reads the change one tick later than one that updates after it; without this
     * its key would show the walk for that tick.
     */
    private fun latchPending(): Boolean {
        val worldGravity = services.gravity.direction
        return holdsSurface() && worldGravity != lastWorldGravity && worldGravity != gravityDirection
    }

    private fun keepsMasterRules() = body.direction == Direction.UP && gravityDirection == Direction.UP

    private fun syncWorldGravity(sensesOfThisStepStale: Boolean) {
        val worldGravity = services.gravity.direction
        if (worldGravity == lastWorldGravity) return
        lastWorldGravity = worldGravity
        onGravityRequest(
            value = worldGravity,
            sensesOfThisStepStale = sensesOfThisStepStale
        )
    }

    private fun onGravityRequest(value: Direction, sensesOfThisStepStale: Boolean) {
        if (isBeingFlattened || value == gravityDirection) return
        gravityDirection = value
        resetReachability()
        when (state) {
            SurfaceState.SPAWN -> {}
            SurfaceState.WALK, SurfaceState.CLIMB -> startLatch()
            SurfaceState.STARE -> {
                startLatch()
                latchedOf = SurfaceState.WALK
                stareSettled = false
            }
            SurfaceState.LATCH -> {
                latchTimer.reset()
                turnSeen = services.gameCamera.rotating
            }
            SurfaceState.HOP, SurfaceState.FALL ->
                if (body.direction != gravityDirection) letGo(sensesOfThisStepStale)
        }
    }

    private fun startLatch() {
        latchedOf = state
        state = SurfaceState.LATCH
        latchTimer.reset()
        turnSeen = services.gameCamera.rotating
        hopLiftPending = false
    }

    private fun letGo(sensesOfThisStepStale: Boolean) {
        facing = SuctionRollerRules.facingAfterLetGo(
            facing = facing,
            frame = body.direction,
            gravity = gravityDirection,
            fromClimb = state == SurfaceState.CLIMB
        )
        turnFrame(
            newDirection = gravityDirection,
            sensesOfThisStepStale = sensesOfThisStepStale
        )
        state = SurfaceState.FALL
    }

    private fun releaseSurface() {
        if (body.direction != gravityDirection) {
            letGo(sensesOfThisStepStale = true)
            return
        }
        facing = facing.opposite()
        state = SurfaceState.FALL
        resetProgress()
    }

    private fun turnFrame(newDirection: Direction, sensesOfThisStepStale: Boolean) {
        body.direction = newDirection
        body.physics.velocity.setZero()
        hopLiftPending = false
        wallsIgnored = true
        if (sensesOfThisStepStale) staleSerial = body.stepSerial
        resetProgress()
    }

    private fun settleAgainstWall() {
        travel = travelAxis()
        val ppm = ConstVals.PPM.toFloat()
        body.getBounds(bodyBounds)
        val front = bodyBounds.maxToward(travel)
        val center = bodyBounds.maxToward(body.direction) - 0.5f * ppm
        val wallFrame = travel.getOpposite()
        val face = groundProbe.findGroundSurface(
            area = setProbeArea(
                travelMin = front - WALL_SETTLE_DEPTH * ppm,
                travelMax = front + WALL_PROBE_REACH * ppm,
                upMin = center - SIDE_SENSOR_BELOW_CENTER * ppm,
                upMax = center + SIDE_SENSOR_ABOVE_CENTER * ppm
            ),
            direction = wallFrame
        )
        if (face == GroundProbe.NO_GROUND) return
        val frontInWallFrame = GravityFrame.toLocal(
            direction = wallFrame,
            world = bodyBounds,
            out = localBounds
        ).getY()
        val gap = frontInWallFrame - face
        body.translate(
            x = travel.unitX() * gap,
            y = travel.unitY() * gap
        )
    }

    private fun lookAheadOnWall(delta: Float) {
        if (!FacingUtils.isFacingBlock(this)) return

        travel = travelAxis()
        val up = body.direction
        val ppm = ConstVals.PPM.toFloat()
        body.getBounds(bodyBounds)
        val front = bodyBounds.maxToward(travel)
        val back = bodyBounds.minToward(travel)
        val top = bodyBounds.maxToward(up)
        val rise = VEL_Y * ppm * delta
        val nextCenter = top - 0.5f * ppm + rise

        val wallNextFrame = groundProbe.overlapsBlockingSolid(
            setProbeArea(
                travelMin = front + PROBE_INSET * ppm,
                travelMax = front + WALL_PROBE_REACH * ppm,
                upMin = nextCenter + LOOK_AHEAD_MARGIN * ppm - SIDE_SENSOR_BELOW_CENTER * ppm,
                upMax = nextCenter + SIDE_SENSOR_ABOVE_CENTER * ppm
            )
        )
        if (!wallNextFrame) {
            if (targetPlayer.existenceState.liveAfterUpdate && playerBehind()) turnFromWallTop()
            return
        }

        val headArea = setProbeArea(
            travelMin = back + HEAD_PROBE_INSET * ppm,
            travelMax = front - HEAD_PROBE_INSET * ppm,
            upMin = top - PROBE_INSET * ppm,
            upMax = top + rise + LOOK_AHEAD_MARGIN * ppm
        )
        if (keepsMasterRules() && !unreachableConfirmed) return
        if (!groundProbe.overlapsBlockingSolid(headArea)) return
        val surface = groundProbe.findGroundSurface(
            area = headArea,
            direction = body.direction.getOpposite()
        )
        val ceilingChoice = SuctionRollerRules.atCeiling(
            frame = body.direction,
            gravity = gravityDirection,
            ceilingStandable = surface != GroundProbe.NO_GROUND
        )
        when (ceilingChoice) {
            SuctionRollerCeiling.PRESS -> if (unreachableConfirmed) {
                releaseSurface()
                wallsIgnored = true
            }
            SuctionRollerCeiling.TURN -> turnOntoCeiling(surface)
            SuctionRollerCeiling.RELEASE -> releaseSurface()
        }
    }

    private fun turnFromWallTop() {
        facing = facing.opposite()
        body.physics.velocity.setZero()
        state = SurfaceState.FALL
        if (body.direction != gravityDirection) letGo(sensesOfThisStepStale = true)
    }

    private fun turnOntoCeiling(surface: Float) {
        val ceilingFrame = body.direction.getOpposite()
        val headInCeilingFrame = GravityFrame.toLocal(
            direction = ceilingFrame,
            world = body.getBounds(bodyBounds),
            out = localBounds
        ).getY()
        translateAwayFromFloor(headInCeilingFrame - surface)
        turnFrame(
            newDirection = ceilingFrame,
            sensesOfThisStepStale = true
        )
        state = SurfaceState.WALK
    }

    private fun lookAheadAtEdge(delta: Float) {
        travel = travelAxis()
        val ppm = ConstVals.PPM.toFloat()
        findFeetEdge()
        val edge = feetEdge
        val surface = feetSurface
        if (edge == Float.NEGATIVE_INFINITY) return

        val center = body.getCenter()
        val centerAlongTravel = center.x * travel.unitX() + center.y * travel.unitY()
        if (centerAlongTravel + VEL_X * ppm * delta + LOOK_AHEAD_MARGIN * ppm < edge) return

        val roundCorner = setProbeArea(
            travelMin = edge + PROBE_INSET * ppm,
            travelMax = edge + ppm - PROBE_INSET * ppm,
            upMin = surface - 0.5f * ppm + PROBE_INSET * ppm,
            upMax = surface + 0.5f * ppm - PROBE_INSET * ppm
        )
        if (groundProbe.overlapsBlockingSolid(roundCorner)) return

        wrapRoundCorner(
            edge = edge,
            surface = surface
        )
    }

    /** Reads [travel]: set it first. Sets [feetEdge] (NEGATIVE_INFINITY with no feet block) and [feetSurface]. */
    private fun findFeetEdge() {
        val up = body.direction
        feetEdge = Float.NEGATIVE_INFINITY
        feetSurface = 0f
        for (block in body.getFeetBlocks()) {
            block.body.getBounds(blockBounds)
            val blockEdge = blockBounds.maxToward(travel)
            if (blockEdge > feetEdge) {
                feetEdge = blockEdge
                feetSurface = blockBounds.maxToward(up)
            }
        }
    }

    private fun wrapRoundCorner(edge: Float, surface: Float) {
        val up = body.direction
        val centerAlongTravel = edge + 0.5f * ConstVals.PPM
        body.setCenter(
            x = travel.unitX() * centerAlongTravel + up.unitX() * surface,
            y = travel.unitY() * centerAlongTravel + up.unitY() * surface
        )
        turnFrame(
            newDirection = travel,
            sensesOfThisStepStale = true
        )
        state = SurfaceState.WALK
    }

    private fun updateProgress(delta: Float) {
        if (state == SurfaceState.LATCH || state == SurfaceState.STARE || keepsMasterRules()) {
            resetProgress()
            return
        }
        if (body.getCenter().dst(progressAnchor) > STALL_DIST * ConstVals.PPM) {
            resetProgress()
            return
        }
        stallTimer.update(delta)
        if (stallTimer.isFinished()) releaseSurface()
    }

    private fun resetProgress() {
        progressAnchor.set(body.getCenter())
        stallTimer.reset()
    }

    private fun travelAxis(): Direction {
        val along = body.direction.getRotatedClockwise()
        return if (facing == Facing.RIGHT) along else along.getOpposite()
    }

    private fun playerBehind(): Boolean {
        val player = targetPlayer.body.getBounds()
        val bounds = body.getBounds(bodyBounds)
        return SuctionRollerRules.dropsAtWallTop(
            playerMax = player.maxToward(travel),
            selfMin = bounds.minToward(travel)
        )
    }

    // TODO: greedy only, so a player reachable only by a detour counts as unreachable; detours may fit a later item
    private fun facePlayer() {
        val along = body.direction.getRotatedClockwise()
        val player = targetPlayer.body.getBounds()
        val bounds = body.getBounds(bodyBounds)
        facing = SuctionRollerRules.faceOnFloor(
            facing = facing,
            playerMin = player.minToward(along),
            playerMax = player.maxToward(along),
            selfMin = bounds.minToward(along),
            selfMax = bounds.maxToward(along)
        )
    }

    private fun setProbeArea(travelMin: Float, travelMax: Float, upMin: Float, upMax: Float): GameRectangle {
        val up = body.direction
        val horizontalMin = if (travel.isHorizontal()) travelMin else upMin
        val horizontalMax = if (travel.isHorizontal()) travelMax else upMax
        val horizontalAxis = if (travel.isHorizontal()) travel else up
        val verticalMin = if (travel.isHorizontal()) upMin else travelMin
        val verticalMax = if (travel.isHorizontal()) upMax else travelMax
        val verticalAxis = if (travel.isHorizontal()) up else travel
        val minX = if (horizontalAxis == Direction.RIGHT) horizontalMin else -horizontalMax
        val maxX = if (horizontalAxis == Direction.RIGHT) horizontalMax else -horizontalMin
        val minY = if (verticalAxis == Direction.UP) verticalMin else -verticalMax
        val maxY = if (verticalAxis == Direction.UP) verticalMax else -verticalMin
        return probeArea.set(
            x = minX,
            y = minY,
            width = maxX - minX,
            height = maxY - minY
        )
    }

    private fun GameRectangle.maxToward(axis: Direction) = when (axis) {
        Direction.UP -> getMaxY()
        Direction.DOWN -> -getY()
        Direction.LEFT -> -getX()
        Direction.RIGHT -> getMaxX()
    }

    private fun GameRectangle.minToward(axis: Direction) = -maxToward(axis.getOpposite())

    private fun Direction.unitX() = when (this) {
        Direction.LEFT -> -1f
        Direction.RIGHT -> 1f
        else -> 0f
    }

    private fun Direction.unitY() = when (this) {
        Direction.UP -> 1f
        Direction.DOWN -> -1f
        else -> 0f
    }

    private fun setVelocityAlongFloor(speed: Float) {
        when (direction) {
            Direction.UP -> body.physics.velocity.x = speed
            Direction.DOWN -> body.physics.velocity.x = -speed
            Direction.LEFT -> body.physics.velocity.y = speed
            Direction.RIGHT -> body.physics.velocity.y = -speed
        }
    }

    private fun setVelocityAwayFromFloor(speed: Float) {
        when (direction) {
            Direction.UP -> body.physics.velocity.y = speed
            Direction.DOWN -> body.physics.velocity.y = -speed
            Direction.LEFT -> body.physics.velocity.x = -speed
            Direction.RIGHT -> body.physics.velocity.x = speed
        }
    }

    private fun translateAwayFromFloor(distance: Float) {
        when (direction) {
            Direction.UP -> body.translate(
                x = 0f,
                y = distance
            )
            Direction.DOWN -> body.translate(
                x = 0f,
                y = -distance
            )
            Direction.LEFT -> body.translate(
                x = -distance,
                y = 0f
            )
            Direction.RIGHT -> body.translate(
                x = distance,
                y = 0f
            )
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(
            body,
            FixtureType.BODY,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(bodyFixture)
        bodyFixture.drawingColor = Color.BLUE
        debugShapes.add { bodyFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture =
            Fixture(
                body = body,
                type = FixtureType.SIDE,
                rawShape = GameRectangle().setSize(
                    width = 0.1f * ConstVals.PPM,
                    height = ConstVals.PPM.toFloat()
                )
            )
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.ORANGE
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(
            body,
            FixtureType.SIDE,
            GameRectangle().setSize(0.1f * ConstVals.PPM, ConstVals.PPM.toFloat())
        )
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.ORANGE
        debugShapes.add { rightFixture }

        val damageableFixtures = Array<Fixture>()
        val damagerFixtures = Array<Fixture>()
        for (i in 0 until HIT_AREAS_MAX) {
            val damageableFixture = Fixture(
                body = body,
                type = FixtureType.DAMAGEABLE,
                rawShape = GameRectangle()
            )
            body.addFixture(damageableFixture)
            damageableFixtures.add(damageableFixture)

            val damagerFixture = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle()
            )
            body.addFixture(damagerFixture)
            damagerFixtures.add(damagerFixture)
            debugShapes.add { if (damagerFixture.isActive()) damagerFixture else null }
        }

        body.preProcess.put(ConstKeys.DIRECTION) {
            if (!frozen && !isBeingFlattened) syncWorldGravity(sensesOfThisStepStale = false)
        }
        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            if (isBeingFlattened) setVelocityAlongFloor(0f)
            else if (!frozen) when (state) {
                SurfaceState.LATCH -> {
                    body.physics.velocity.setZero()
                    body.physics.gravity.setZero()
                }
                SurfaceState.CLIMB -> {
                    setVelocityAlongFloor(0f)
                    setVelocityAwayFromFloor(VEL_Y * ConstVals.PPM)
                }
                SurfaceState.HOP -> {
                    if (hopLiftPending) translateAwayFromFloor(HOP_LIFT * ConstVals.PPM)
                    setVelocityAlongFloor(VEL_X * ConstVals.PPM * facing.value)
                }
                SurfaceState.SPAWN, SurfaceState.WALK, SurfaceState.FALL ->
                    setVelocityAlongFloor(VEL_X * ConstVals.PPM * facing.value)
                SurfaceState.STARE ->
                    setVelocityAlongFloor(if (stareSettled) 0f else VEL_X * ConstVals.PPM * facing.value)
            }
        }

        body.preProcess.put(ConstKeys.SIZE) {
            val areas = drawnHitAreas()
            for (i in 0 until HIT_AREAS_MAX) {
                val area = areas.getOrNull(i)
                fitToDrawn(damageableFixtures[i], area)
                fitToDrawn(damagerFixtures[i], area)
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun drawnHitAreas(): kotlin.Array<HitTexels> {
        val key = animKey ?: return SQUAT
        val frames = HIT_AREAS[key] ?: return SQUAT
        return frames[animations[key].getIndex()]
    }

    private fun fitToDrawn(fixture: Fixture, area: HitTexels?) {
        fixture.setActive(area != null)
        if (area == null) return

        val texel = ConstVals.PPM.toFloat() / TEXELS_PER_TILE
        val shape = fixture.rawShape as GameRectangle
        var alongBase = (area.x + 0.5f * area.width - TEXELS_PER_TILE) * texel
        if (spriteFlipped()) alongBase = -alongBase
        val upFromBase = (area.y + 0.5f * area.height) * texel
        val halfBody = 0.5f * ConstVals.PPM
        when {
            !inWallPose() -> {
                shape.setSize(
                    width = area.width * texel,
                    height = area.height * texel
                )
                fixture.offsetFromBodyAttachment.set(alongBase, upFromBase - halfBody)
            }
            else -> {
                shape.setSize(
                    width = area.height * texel,
                    height = area.width * texel
                )
                when (facing) {
                    Facing.LEFT -> fixture.offsetFromBodyAttachment.set(upFromBase - halfBody, -alongBase)
                    Facing.RIGHT -> fixture.offsetFromBodyAttachment.set(halfBody - upFromBase, alongBase)
                }
            }
        }
    }

    private fun spriteFlipped() = facing == Facing.RIGHT || animKey in FLAT_STARE_KEYS

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setFlip(spriteFlipped(), false)
            sprite.hidden = damageBlink || pancakeHidden
            sprite.priority.value = if (isBeingFlattened) FLATTENED_SPRITE_PRIORITY_VALUE else 0

            val position = when {
                inWallPose() -> if (facing == Facing.LEFT) worldSideOfLocalLeft() else worldSideOfLocalLeft().opposite()
                else -> direction.getOpposingPosition()
            }

            val bodyPosition = body.getPositionPoint(position)

            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = surfaceRotation()
        }
        return component
    }

    private fun inWallPose() =
        state == SurfaceState.CLIMB || (state == SurfaceState.LATCH && latchedOf == SurfaceState.CLIMB)

    private fun surfaceRotation() = direction.rotation + when {
        inWallPose() -> if (facing == Facing.LEFT) -90f else 90f
        else -> 0f
    }

    private fun worldSideOfLocalLeft() = when (direction) {
        Direction.UP -> Position.CENTER_LEFT
        Direction.DOWN -> Position.CENTER_RIGHT
        Direction.LEFT -> Position.BOTTOM_CENTER
        Direction.RIGHT -> Position.TOP_CENTER
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        frozen -> "frozen"
                        isBeingFlattened -> FLATTEN_KEYS[flattenStage()]
                        state == SurfaceState.LATCH || latchPending() -> "latch"
                        state == SurfaceState.STARE && stareSettled -> settledStareKey()
                        else -> "walk"
                    }
                }
                .setOnChangeKeyListener { _, oldKey, nextKey ->
                    animKey = nextKey
                    if (oldKey == plantKey) plantKey = null
                    val fromStill = oldKey in STARE_LOOK_KEYS || oldKey in STARE_LEFT_LOOK_KEYS ||
                        oldKey in STARE_BLINK_KEYS || oldKey in PLANT_KEYS
                    if (nextKey == "walk" && fromStill) animations["walk"].setIndex(WALK_LIFT_FRAME)
                }
                .applyToAnimations { map ->
                    animations = map
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = map,
                        regions = regions
                    )
                    map.put("latch", Animation(regions["latch"]))
                    STARE_LOOK_KEYS.forEach { key -> map.put(key, Animation(regions[key])) }
                    STARE_LEFT_LOOK_KEYS.forEach { key -> map.put(key, Animation(regions[key])) }
                    STARE_BLINK_KEYS.forEach { key ->
                        map.put(
                            key,
                            Animation(
                                region = regions[key],
                                rows = 1,
                                columns = 2,
                                durations = gdxArrayOf(STARE_SQUINT_DUR, STARE_SHUT_DUR),
                                loop = false
                            )
                        )
                    }
                    PLANT_KEYS.forEach { key ->
                        val durations = gdxArrayOf(PLANT_DROP_DUR, PLANT_SLAM_DUR, PLANT_REBOUND_DUR)
                        if (key == "plant_cup_top") durations.insert(0, PLANT_SWING_DUR)
                        map.put(
                            key,
                            Animation(
                                region = regions[key],
                                rows = 1,
                                columns = durations.size,
                                durations = durations,
                                loop = false
                            )
                        )
                    }
                }
                .build()
        )
        .build()
}
