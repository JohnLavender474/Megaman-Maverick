package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.StarknerTrailSprite
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.StarExplosion
import com.megaman.maverick.game.entities.invincible
import com.megaman.maverick.game.entities.special.GauntletMaster
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs
import kotlin.reflect.KClass

class Starkner(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL, dmgDuration = DMG_DUR),
    IAnimatedEntity, IFaceable, IDirectional {

    companion object {
        const val TAG = "Starkner"
        private val ALIVE = ObjectSet<Int>()
        private const val CULL_TIME = 2f
        private const val DMG_DUR = 0.25f
        private const val ROTS_PER_SEC = 4
        private const val MAX_TARGET_TIME = 2f
        private const val TRAIL_SPRITE_DELAY = 0.1f
        private val STATE_DURS = objectMapOf(
            StarknerState.SLEEP pairTo 0.5f,
            StarknerState.BLUE pairTo 1.5f,
            StarknerState.YELLOW pairTo 1f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 2f
        )
        private val STATE_SPEEDS = orderedMapOf(
            StarknerState.BLUE pairTo 5f,
            StarknerState.YELLOW pairTo 7.5f,
            StarknerState.RED pairTo 10f,
        )
        internal const val BLUE_TELEGRAPH_DUR = 0.6f
        internal const val YELLOW_TELEGRAPH_DUR = 0.6f
        internal const val RED_TELEGRAPH_DUR = 0.8f
        private val TELEGRAPH_DURS = objectMapOf(
            StarknerState.BLUE pairTo BLUE_TELEGRAPH_DUR,
            StarknerState.YELLOW pairTo YELLOW_TELEGRAPH_DUR,
            StarknerState.RED pairTo RED_TELEGRAPH_DUR
        )
        internal const val RECOVER_DUR = 0.3f

        internal const val BLUE_SQUASH_NEAR_END = 0.09f
        internal const val BLUE_SQUASH_END = 0.27f
        internal const val BLUE_REST_END = 0.36f
        internal const val BLUE_FLASH_START = 0.48f
        internal const val BLUE_FLASH_DUR = 4f / 60f
        internal const val BLUE_SQUASH_NEAR_LEAN = -2
        internal const val BLUE_SQUASH_FAR_LEAN = -4
        internal const val BLUE_REST_LEAN = -1
        internal const val BLUE_STRETCH_LEAN = 3

        internal const val YELLOW_GLINT_SPREAD_TIME = 0.33f
        internal const val YELLOW_GLINT_NEAR = 6
        internal const val YELLOW_GLINT_SPREAD = 16
        internal val YELLOW_GLINT_FRAMES = intArrayOf(0, 1, 2, 2, 1, 1, 0, 0)
        internal val YELLOW_BLINK_STARTS = floatArrayOf(0.15f, 0.36f)
        internal const val YELLOW_BLINK_DUR = 0.072f
        private const val GLINT_CELL = 8f
        private const val GLINT_FRAMES = 3
        private val GLINT_DIAGONALS_X = intArrayOf(1, -1, -1, 1)
        private val GLINT_DIAGONALS_Y = intArrayOf(1, 1, -1, -1)

        internal const val RED_RING_FRAMES = 4
        private const val RED_RING_CELL = 80f
        internal const val RED_VIBRATE = 1
        internal const val RED_VIBRATE_STEP = 2f / 30f
        internal const val RED_FLASH_SLOW_END = 0.32f
        internal const val RED_FLASH_FAST_END = 0.56f
        internal const val RED_FLASH_SLOW_PERIOD = 8f / 30f
        internal const val RED_FLASH_FAST_PERIOD = 4f / 30f
        internal const val RED_FLASH_FASTEST_PERIOD = 2f / 30f

        internal const val SWIM_SPEED = 3f
        internal const val SWIM_STROKE_LENGTH = 2f
        internal const val SWIM_SPEED_DIP = 0.85f
        internal const val SWIM_AMPLITUDE = 1.375f
        internal const val SWIM_END_DISTANCE = 2.5f
        internal const val SWIM_MIN_LENGTH = 0.5f
        internal const val SWIM_MAX_TIME = 4f
        internal const val SWIM_ROCK_THRESHOLD = 0.45f

        internal const val ORBIT_START_RADIUS = 3f
        internal const val ORBIT_END_RADIUS = 1.625f
        internal const val ORBIT_ENTER_TIME = 1f
        internal const val ORBIT_TIGHTEN_TIME = 2f
        internal const val ORBIT_TURNS_PER_SEC = 0.8f
        internal const val ORBIT_TURN_SPEEDUP = 0.9f
        internal const val ORBIT_SPIN_RATIO = 1.5f
        internal const val ORBIT_STOP_TIME = 0.45f
        internal const val ORBIT_FLASH_START = 0.15f
        internal const val ORBIT_FLASH_DUR = 4f / 60f
        internal const val ORBIT_LUNGE_OVERSHOOT = 2.5f
        internal const val ORBIT_LUNGE_TIME = 0.6f
        private val SIZES = objectMapOf(
            StarknerState.SLEEP pairTo 0.75f,
            StarknerState.BLUE pairTo 0.75f,
            StarknerState.YELLOW pairTo 0.75f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 3f
        )
        private const val BLACKHOLE_FADE_DUR = 0.2f
        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(),
            "blue" pairTo AnimationDef(),
            "blue_squash" pairTo AnimationDef(),
            "blue_stretch" pairTo AnimationDef(),
            "blue_flash" pairTo AnimationDef(),
            "yellow_flash" pairTo AnimationDef(),
            "red_flash" pairTo AnimationDef(),
            "yellow" pairTo AnimationDef(2, 1, 0.1f, true),
            "red" pairTo AnimationDef(3, 1, 0.05f, true),
            "blackhole" pairTo AnimationDef(2, 1, 0.1f, true),
            "blackhole_appear" pairTo AnimationDef(2, 1, 0.1f, false),
            "blackhole_disappear" pairTo AnimationDef(2, 1, 0.1f, false)
        )
        private const val TURN_ANGLE_FRAMES = 3
        private val turnDefs = orderedMapOf(
            StarknerState.BLUE pairTo AnimationDef(),
            StarknerState.YELLOW pairTo AnimationDef(2, 1, 0.1f, true),
            StarknerState.RED pairTo AnimationDef(3, 1, 0.05f, true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val glintFrames = Array<TextureRegion>()
        private val ringFrames = Array<TextureRegion>()
        private val STATE_KEYS = StarknerState.entries.map { it.name.lowercase() }.toTypedArray()
        private val TURN_KEYS = StarknerState.entries.map { state ->
            (0 until TURN_ANGLE_FRAMES).map { angle -> "${state.name.lowercase()}_turn_$angle" }.toTypedArray()
        }.toTypedArray()
        private const val GLINT_KEY_PREFIX = "glint_"
        private const val RING_KEY = "ring"
    }

    enum class StarknerState { SLEEP, BLUE, YELLOW, RED, BLACKHOLE }

    enum class StarknerPhase { IDLE, TELEGRAPH, MOVE, RECOVER }

    override val invincible: Boolean
        get() = state == StarknerState.BLACKHOLE || super.invincible
    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override lateinit var facing: Facing

    lateinit var state: StarknerState
        private set
    var phase = StarknerPhase.IDLE
        private set
    var move: StarknerMove? = null
        private set
    private val stateTimer = Timer()
    private val telegraphTimer = Timer()
    private val recoverTimer = Timer(RECOVER_DUR)
    private var telegraphTargetVertical = false
    private var telegraphTargetSign = 1

    private val allowedMoves = ObjectSet<StarknerMove>()
    private val stageMoves = Array<StarknerMove>()
    private var lastMoveIndex = -1

    // TODO: each yellow and red move's own state goes here when its real path comes (078j steps 8 and 9)
    private val targetTimer = Timer(MAX_TARGET_TIME)
    private val target = Vector2()
    private val swim = StarknerSwim()
    private val orbit = StarknerOrbit()

    private val trailSpriteTimer = Timer(TRAIL_SPRITE_DELAY)

    private val turnFrame = StarknerTurnFrame()
    private var turnIndex = 0
    private var spinDegrees = 0f
    private var drawnRotation = 0f
    private var drawnFlipX = false

    private var holdsAliveId = false
    private val stageSpawnProps = Properties()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            turnDefs.keys().forEach { state ->
                val key = "${state.name.lowercase()}_turn"
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
            atlas.findRegion("$TAG/glow_ring").splitAndFlatten(RED_RING_FRAMES, 1, ringFrames)
            services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
                .findRegion("StarknerGlint")
                .splitAndFlatten(GLINT_FRAMES, 1, glintFrames)
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!
        return !ALIVE.contains(id)
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        stageSpawnProps.clear()
        stageSpawnProps.putAll(spawnProps)

        val state = spawnProps.get(ConstKeys.STATE)
        this.state = when (state) {
            is StarknerState -> state
            is String -> StarknerState.valueOf(state.uppercase())
            else -> StarknerState.SLEEP
        }
        if (this.state != StarknerState.SLEEP) damageTimer.reset() else damageTimer.setToEnd()

        val duration = STATE_DURS[this.state]
        if (duration != null) stateTimer.resetDuration(duration) else stateTimer.setToEnd()

        val size = SIZES[this.state]
        body.setSize(size * ConstVals.PPM)

        val center = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(center)
        target.set(center)

        targetTimer.reset()

        val rawMoves = spawnProps.get(ConstKeys.MOVES, String::class)
        when (rawMoves) {
            null -> {
                allowedMoves.clear()
                for (i in 0 until StarknerMove.entries.size) allowedMoves.add(StarknerMove.entries[i])
            }
            else -> parseStarknerMoves(
                raw = rawMoves,
                out = allowedMoves
            )
        }
        enterStageMoves()
        phase = StarknerPhase.IDLE

        trailSpriteTimer.setToEnd()

        FacingUtils.setFacingOf(this)

        resetTurn()
        drawnRotation = 0f
        drawnFlipX = false
        telegraphTargetVertical = false
        telegraphTargetSign = 1
        recoverTimer.reset()

        ALIVE.add(mapObjectId!!)
        holdsAliveId = true
        GameLogger.debug(TAG, "onSpawn(): added mapObjectId=$mapObjectId to ALIVE: $ALIVE")
    }

    override fun onDestroyQueued() {
        releaseAliveId()
        super<AbstractEnemy>.onDestroyQueued()
    }

    override fun onDestroy() {
        releaseAliveId()
        super.onDestroy()
    }

    private fun releaseAliveId() {
        if (!holdsAliveId) return
        ALIVE.remove(mapObjectId!!)
        holdsAliveId = false
        GameLogger.debug(TAG, "releaseAliveId(): removed mapObjectId=$mapObjectId from ALIVE: $ALIVE")
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        val result = when {
            !super.canBeDamagedBy(damager) -> false
            damager is IOwnable<*> -> {
                val owner = damager.owner
                owner !is AbstractEnemy
            }
            else -> true
        }
        GameLogger.debug(TAG, "canBeDamagedBy(): damager=$damager, result=$result")
        return result
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        if (state == StarknerState.BLACKHOLE) super.collectDeathEffects(out)
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): state=$state")
        super.onHealthDepleted()

        when (state) {
            StarknerState.SLEEP, StarknerState.BLUE -> spawnNextStage(
                next = StarknerState.YELLOW,
                explosionType = IceBombExplosion::class
            )
            StarknerState.YELLOW -> spawnNextStage(
                next = StarknerState.RED,
                explosionType = StarExplosion::class
            )
            StarknerState.RED -> spawnNextStage(
                next = StarknerState.BLACKHOLE,
                explosionType = MagmaExplosion::class
            )
            StarknerState.BLACKHOLE -> {}
        }
    }

    /**
     * Call it after [destroy]: the destroy frees the `ALIVE` id for the next star. The hand-off to a [GauntletMaster]
     * runs before this star's destroy runnables, which run only when the engine next destroys its queued entities.
     */
    private fun spawnNextStage(next: StarknerState, explosionType: KClass<out MegaGameEntity>) {
        val nextStageProps = stageSpawnProps.copy()
        nextStageProps.remove(ConstKeys.BOUNDS)
        nextStageProps.remove(ConstKeys.SPAWN_BLINK)
        nextStageProps.put(ConstKeys.STATE, next)
        nextStageProps.put(ConstKeys.POSITION, body.getCenter())

        val nextStar = MegaEntityFactory.fetch(Starkner::class)!!
        if (nextStar.spawn(nextStageProps)) nextStageProps.get(ConstKeys.GAUNTLET, GauntletMaster::class)?.handOff(
            from = this,
            to = nextStar
        )

        val explosion = MegaEntityFactory.fetch(explosionType)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.ACTIVE pairTo false,
                ConstKeys.POSITION pairTo body.getCenter()
            )
        )
    }

    private fun resetTurn() {
        turnIndex = 0
        spinDegrees = 0f
    }

    private fun enterStageMoves() {
        collectStageMoves(
            stage = state,
            allowed = allowedMoves,
            out = stageMoves
        )
        lastMoveIndex = -1
        move = null
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            direction = targetPlayer.direction

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()
                return@update
            }

            when (state) {
                StarknerState.SLEEP -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) {
                        GameLogger.debug(TAG, "update(): state timer finished, go to blue state")
                        state = StarknerState.BLUE
                        enterStageMoves()
                    }
                }
                StarknerState.BLUE, StarknerState.YELLOW, StarknerState.RED -> updateStarStage(delta)
                StarknerState.BLACKHOLE -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) destroy()

                    if (!services.audio.isSoundPlaying(SoundAsset.BLACKHOLE_SOUND))
                        services.audio.playSound(SoundAsset.BLACKHOLE_SOUND, false)
                }
            }
        }
    }

    private fun updateStarStage(delta: Float) {
        val playerLive = targetPlayer.existenceState.liveAfterUpdate
        when (phase) {
            StarknerPhase.IDLE -> {
                holdStill()
                stateTimer.update(delta)
                if (playerLive && stateTimer.isFinished()) startTelegraph()
            }
            StarknerPhase.TELEGRAPH -> {
                holdStill()
                aimTelegraph()
                telegraphTimer.update(delta)
                if (!telegraphTimer.isFinished()) return
                if (playerLive) startMove() else enterIdle()
            }
            StarknerPhase.MOVE -> {
                if (!playerLive) {
                    holdStill()
                    enterRecover()
                } else if (updateMove(delta)) {
                    GameLogger.debug(TAG, "updateStarStage(): move $move done")
                    enterRecover()
                }
            }
            StarknerPhase.RECOVER -> {
                holdStill()
                recoverTimer.update(delta)
                if (recoverTimer.isFinished()) enterIdle()
            }
        }
    }

    private fun holdStill() {
        body.physics.velocity.setZero()
        trailSpriteTimer.setToEnd()
        FacingUtils.setFacingOf(this)
    }

    private fun enterRecover() {
        recoverTimer.reset()
        phase = StarknerPhase.RECOVER
    }

    private fun enterIdle() {
        stateTimer.reset()
        phase = StarknerPhase.IDLE
    }

    private fun startTelegraph() {
        lastMoveIndex = pickNextStarknerMoveIndex(
            random = services.random,
            count = stageMoves.size,
            lastIndex = lastMoveIndex
        )
        move = stageMoves[lastMoveIndex]
        telegraphTimer.resetDuration(TELEGRAPH_DURS[state])
        phase = StarknerPhase.TELEGRAPH
        aimTelegraph()
        GameLogger.debug(TAG, "startTelegraph(): move=$move")
    }

    private fun aimTelegraph() {
        val toTarget = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter()).sub(body.getCenter())
        telegraphTargetVertical = abs(toTarget.y) > abs(toTarget.x)
        val along = if (telegraphTargetVertical) toTarget.y else toTarget.x
        telegraphTargetSign = if (along >= 0f) 1 else -1
    }

    private fun startMove() {
        // TODO: each yellow and red move's own start, when its real path comes (078j steps 8 and 9)
        targetTimer.reset()
        target.set(targetPlayer.body.getCenter())
        resetTurn()
        when (move!!) {
            StarknerMove.SWIM -> swim.begin(
                from = body.getCenter(),
                target = target
            )
            StarknerMove.ORBIT -> orbit.begin(
                from = body.getCenter(),
                center = target
            )
            else -> {}
        }
        phase = StarknerPhase.MOVE
        GameLogger.debug(TAG, "startMove(): move=$move, target=$target")
    }

    /** Runs one frame of the current move and returns true when the move is done. */
    private fun updateMove(delta: Float) = when (move!!) {
        StarknerMove.SWIM -> updateSwim(delta)
        StarknerMove.ORBIT -> updateOrbit(delta)
        // TODO: the ricochet path (078j step 8)
        StarknerMove.RICOCHET -> updateDash(delta)
        // TODO: the twinkle path (078j step 8)
        StarknerMove.TWINKLE -> updateDash(delta)
        // TODO: the homing path (078j step 8)
        StarknerMove.HOMING -> updateDash(delta)
        // TODO: the meteor dive (078j step 9)
        StarknerMove.METEOR -> updateDash(delta)
        // TODO: the supernova (078j step 9)
        StarknerMove.SUPERNOVA -> updateDash(delta)
    }

    private fun updateSwim(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val done = swim.update(delta)
        body.setCenter(swim.position)
        turnIndex = swim.directionIndex
        updateTrail(delta)
        val nearPlayer = body.getCenter().dst(targetPlayer.body.getCenter()) <= SWIM_END_DISTANCE * ConstVals.PPM
        return done || nearPlayer
    }

    private fun updateOrbit(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val done = orbit.update(
            delta = delta,
            center = targetPlayer.body.getCenter()
        )
        body.setCenter(orbit.position)
        turnIndex = orbit.directionIndex
        if (orbit.stage == StarknerOrbit.StarknerOrbitStage.STOP) trailSpriteTimer.setToEnd() else updateTrail(delta)
        return done
    }

    private fun updateDash(delta: Float): Boolean {
        val speed = STATE_SPEEDS[state]
        val trajectory = GameObjectPools.fetch(Vector2::class)
            .set(target)
            .sub(body.getCenter())
            .nor()
            .scl(speed * ConstVals.PPM)
        body.physics.velocity.set(trajectory)
        spinDegrees += ROTS_PER_SEC * 360f * delta * -facing.value
        turnIndex = starknerDirectionIndex(spinDegrees)
        updateTrail(delta)

        targetTimer.update(delta)
        return targetTimer.isFinished() || body.getCenter().epsilonEquals(target, 0.25f * ConstVals.PPM)
    }

    private fun updateTrail(delta: Float) {
        trailSpriteTimer.update(delta)
        if (!trailSpriteTimer.isFinished()) return
        val trailSprite = MegaEntityFactory.fetch(StarknerTrailSprite::class)!!
        trailSprite.spawn(
            props(
                ConstKeys.STATE pairTo state,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.ROTATION pairTo starknerTurnFrame(turnIndex, turnFrame).rotation + direction.rotation
            )
        )
        trailSpriteTimer.reset()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        gdxArrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE).forEach { type ->
            val fixture = Fixture(body, type, GameCircle())
            body.addFixture(fixture)
            debugShapes.add { fixture }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val radius = body.getWidth() / 2f
            body.forEachFixture { fixture -> ((fixture as Fixture).rawShape as GameCircle).setRadius(radius) }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(RING_KEY, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 4)))
            .preProcess { _, sprite -> drawRing(sprite) }
            .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5)))
            .preProcess { _, sprite -> drawStar(sprite) }
        for (i in 0 until GLINT_DIAGONALS_X.size) builder
            .sprite("$GLINT_KEY_PREFIX$i", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
            .preProcess { _, sprite -> drawGlint(i, sprite) }
        return builder.build()
    }

    private fun drawStar(sprite: GameSprite) {
        val size = when (state) {
            StarknerState.BLACKHOLE -> 5f
            else -> 2.5f
        }
        sprite.setSize(size * ConstVals.PPM)
        sprite.setCenter(NesPixelGrid.snap(telegraphDrawCenter()))
        sprite.setOriginCenter()
        if (!services.clock.paused) updateDrawnTurn()
        sprite.rotation = drawnRotation
        sprite.setFlip(drawnFlipX, false)
        sprite.hidden = damageBlink
    }

    private fun updateDrawnTurn() {
        when {
            phase == StarknerPhase.MOVE -> {
                starknerTurnFrame(turnIndex, turnFrame)
                drawnRotation = turnFrame.rotation + direction.rotation
                drawnFlipX = turnFrame.flipX
            }
            phase == StarknerPhase.TELEGRAPH && state == StarknerState.BLUE -> {
                drawnRotation = if (telegraphTargetVertical) 90f else 0f
                drawnFlipX = false
            }
            else -> {
                drawnRotation = direction.rotation
                drawnFlipX = isFacing(Facing.RIGHT)
            }
        }
    }

    /** The body center plus the lean or shake of the wind-up, in whole NES px; a pool scratch. */
    private fun telegraphDrawCenter(): Vector2 {
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        if (phase != StarknerPhase.TELEGRAPH) return center
        val time = telegraphTimer.time
        when (state) {
            StarknerState.BLUE -> {
                val lean = starknerBlueTelegraphLean(time) * telegraphTargetSign * NesPixelGrid.PIXEL
                if (telegraphTargetVertical) center.y += lean else center.x += lean
            }
            StarknerState.RED -> center.x += starknerRedTelegraphVibration(time) * NesPixelGrid.PIXEL
            else -> {}
        }
        return center
    }

    private fun drawRing(sprite: GameSprite) {
        sprite.hidden = phase != StarknerPhase.TELEGRAPH || state != StarknerState.RED
        if (sprite.hidden) return
        sprite.setRegion(ringFrames[starknerRedRingFrame(telegraphTimer.time)])
        sprite.setSize(RED_RING_CELL * NesPixelGrid.PIXEL)
        sprite.setCenter(NesPixelGrid.snap(telegraphDrawCenter()))
    }

    private fun drawGlint(index: Int, sprite: GameSprite) {
        sprite.hidden = phase != StarknerPhase.TELEGRAPH || state != StarknerState.YELLOW
        if (sprite.hidden) return
        val time = telegraphTimer.time
        sprite.setRegion(glintFrames[starknerYellowGlintFrame(time)])
        sprite.setSize(GLINT_CELL * NesPixelGrid.PIXEL)
        val distance = starknerYellowGlintDistance(time) * NesPixelGrid.PIXEL
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        center.x += GLINT_DIAGONALS_X[index] * distance
        center.y += GLINT_DIAGONALS_Y[index] * distance
        sprite.setCenter(NesPixelGrid.snap(center))
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier key@{
                    if (state == StarknerState.BLACKHOLE) {
                        val time = stateTimer.time
                        if (time < BLACKHOLE_FADE_DUR) return@key "blackhole_appear"
                        if (time > STATE_DURS[state] - BLACKHOLE_FADE_DUR) return@key "blackhole_disappear"
                    }
                    return@key when (phase) {
                        StarknerPhase.TELEGRAPH -> telegraphKey()
                        StarknerPhase.MOVE -> when {
                            move == StarknerMove.ORBIT && orbit.flashing -> "blue_flash"
                            else -> TURN_KEYS[state.ordinal][starknerTurnFrame(turnIndex, turnFrame).frame]
                        }
                        else -> STATE_KEYS[state.ordinal]
                    }
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                    turnDefs.forEach { entry ->
                        val stage = entry.key.name.lowercase()
                        val (rows, columns, durations, loop) = entry.value
                        val angles = regions["${stage}_turn"].splitAndFlatten(TURN_ANGLE_FRAMES, 1, Array())
                        for (angle in 0 until TURN_ANGLE_FRAMES) animations.put(
                            "${stage}_turn_$angle",
                            Animation(angles[angle], rows, columns, durations, loop)
                        )
                    }
                }
                .build()
        )
        .build()

    private fun telegraphKey(): String {
        val time = telegraphTimer.time
        return when (state) {
            StarknerState.BLUE -> when (starknerBlueTelegraphPose(time)) {
                StarknerBlueTelegraphPose.SQUASH -> "blue_squash"
                StarknerBlueTelegraphPose.REST -> "blue"
                StarknerBlueTelegraphPose.STRETCH -> "blue_stretch"
                StarknerBlueTelegraphPose.FLASH -> "blue_flash"
            }
            StarknerState.YELLOW -> if (starknerYellowTelegraphFlashing(time)) "yellow_flash" else "yellow"
            StarknerState.RED -> if (starknerRedTelegraphFlashing(time)) "red_flash" else "red"
            else -> STATE_KEYS[state.ordinal]
        }
    }
}
