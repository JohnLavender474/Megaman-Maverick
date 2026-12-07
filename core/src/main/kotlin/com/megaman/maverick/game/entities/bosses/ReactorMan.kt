package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.events.Event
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
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManMovePool
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManPhase2Move
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManTuning
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.hazards.TubeBeamerV2
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.toProps
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.utils.misc.HeadUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.min

class ReactorMan(services: MegaServices) : AbstractBoss(services), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "ReactorMan"

        const val SPRITE_SIZE = 3f

        private const val STAND_THROW_DELAY_KEY = "stand_throw_delay"
        private const val GIGA_DELAY_BETWEEN_BEAMS_KEY = "giga_delay_between_beams"
        private const val CHANGE_FACING_DELAY_KEY = "change_facing_delay"
        private const val SLAM_ATOMS_KEY = "slam_atoms"
        private const val SLAM_GLOW_KEY = "slam_glow"
        private const val GIGA_AURA_KEY = "giga_aura"
        // giga_aura.png: frames 0..4 are the one-shot start burst (GIGA_STAND), 5..8 the loop (GIGA_RISE).
        private const val GIGA_AURA_START_FRAMES = 5
        private const val GIGA_AURA_LOOP_FRAMES = 4
        private const val GIGA_AURA_FRAME_DUR = 0.05f

        private val animDefs = orderedMapOf(
            "init" pairTo AnimationDef(3, 1, 0.1f, false),
            "stand" pairTo AnimationDef(3, 1, gdxArrayOf(0.5f, 0.15f, 0.15f), true),
            "stand_down" pairTo AnimationDef(3, 1, gdxArrayOf(0.5f, 0.15f, 0.15f), true),
            "charge" pairTo AnimationDef(4, 1, ReactorManTuning.CHARGE_FRAME_DUR, true),
            "wind_up" pairTo AnimationDef(
                2,
                1,
                gdxArrayOf(
                    ReactorManTuning.WIND_UP_RAISE_DUR,
                    ReactorManTuning.WIND_UP_DUR - ReactorManTuning.WIND_UP_RAISE_DUR
                ),
                false
            ),
            "throw" pairTo AnimationDef(3, 1, gdxArrayOf(0.08f, 0.1f, 0.1f), false),
            "stand_throw_two" pairTo AnimationDef(3, 1, 0.1f, false),
            "run" pairTo AnimationDef(2, 2, 0.1f, true),
            "jump" pairTo AnimationDef(),
            "jump_charge" pairTo AnimationDef(),
            "jump_throw_short" pairTo AnimationDef(3, 1, gdxArrayOf(0.08f, 0.06f, 0.12f), false),
            "jump_throw_two" pairTo AnimationDef(3, 1, 0.1f, false),
            "orbit_charge" pairTo AnimationDef(),
            "orbit_fire" pairTo AnimationDef(),
            "slam_crouch" pairTo AnimationDef(2, 1, gdxArrayOf(0.07f, 0.08f), false),
            "slam_charge" pairTo AnimationDef(2, 1, gdxArrayOf(0.5f, 0.3f), false),
            "slam_punch" pairTo AnimationDef(
                5, 1, gdxArrayOf(0.05f, 0.05f, 0.07f, 0.15f, 0.08f), false
            ),
            "phase_flash" pairTo AnimationDef(2, 1, ReactorManTuning.PHASE_FLASH_FRAME_DUR, true),
            "giga_stand" pairTo AnimationDef(2, 1, 0.1f, true),
            "giga_rise" pairTo AnimationDef(2, 1, 0.1f, true),
            "defeated" pairTo AnimationDef(3, 1, 0.1f, true)
        )
        private val slamAtomsDef = AnimationDef(6, 1, ReactorManTuning.SLAM_ATOMS_FRAME_DUR, true)
        private val slamGlowDef = AnimationDef(12, 1, ReactorManTuning.SLAM_GLOW_FRAME_DURS, true)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class ReactorManState {
        INIT, STAND, STAND_THROW, STAND_THROW_TWO, CORE_ORBIT, RUN, JUMP, JUMP_THROW, JUMP_THROW_TWO, SLAM_CROUCH,
        SLAM_CHARGE, SLAM_PUNCH, GIGA_STAND, GIGA_RISE
    }

    override val healthPhases = 2
    override val healthBarRegions = gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS)

    override lateinit var facing: Facing

    private lateinit var stateMachine: StateMachine<ReactorManState>
    private val currentState: ReactorManState
        get() = stateMachine.getCurrentElement()

    private val stateTimers = orderedMapOf(
        ReactorManState.STAND pairTo Timer(),
        ReactorManState.INIT pairTo Timer(ReactorManTuning.INIT_DUR),
        ReactorManState.RUN pairTo Timer(ReactorManTuning.RUN_DUR),
        ReactorManState.STAND_THROW pairTo Timer(ReactorManTuning.STAND_THROW_DUR)
            .setRunOnFirstupdate { spawnProjectile() }
            .addRunnable(TimeMarkedRunnable(ReactorManTuning.STAND_THROW_TIME) { throwOneProjectile() }),
        ReactorManState.STAND_THROW_TWO pairTo Timer(ReactorManTuning.STAND_THROW_TWO_DUR)
            .addRunnable(TimeMarkedRunnable(ReactorManTuning.STAND_THROW_TWO_TIME) { throwTwoProjectiles() }),
        ReactorManState.JUMP_THROW pairTo Timer(ReactorManTuning.JUMP_THROW_DUR)
            .addRunnable(TimeMarkedRunnable(ReactorManTuning.JUMP_THROW_TIME) { throwOneProjectile() }),
        ReactorManState.JUMP_THROW_TWO pairTo Timer(ReactorManTuning.JUMP_THROW_TWO_DUR)
            .setRunOnFirstupdate { (0 until 2).forEach { _ -> spawnProjectile() } }
            .addRunnable(TimeMarkedRunnable(ReactorManTuning.JUMP_THROW_TWO_TIME) { throwTwoProjectiles() }),
        ReactorManState.CORE_ORBIT pairTo Timer(),
        ReactorManState.SLAM_CROUCH pairTo Timer(ReactorManTuning.SLAM_CROUCH_DUR),
        ReactorManState.SLAM_CHARGE pairTo Timer(ReactorManTuning.SLAM_CHARGE_DUR),
        ReactorManState.SLAM_PUNCH pairTo Timer(ReactorManTuning.SLAM_PUNCH_DUR)
            .addRunnable(TimeMarkedRunnable(ReactorManTuning.SLAM_PUNCH_IMPACT_TIME) { slamPunchImpact() }),
        ReactorManState.GIGA_STAND pairTo Timer(ReactorManTuning.GIGA_STAND_DUR),
        ReactorManState.GIGA_RISE pairTo Timer(ReactorManTuning.GIGA_RISE_DUR)
    )
    private val currentStateTimer: Timer?
        get() = stateTimers[currentState]

    private val otherTimers = orderedMapOf(
        GIGA_DELAY_BETWEEN_BEAMS_KEY pairTo Timer(),
        STAND_THROW_DELAY_KEY pairTo Timer(ReactorManTuning.STAND_THROW_DELAY),
        CHANGE_FACING_DELAY_KEY pairTo Timer(ReactorManTuning.CHANGE_FACING_DELAY)
    )

    private val phaseFlashTimer = Timer(ReactorManTuning.PHASE_FLASH_DUR)
    private var phaseFlashPending = false

    private var jumpCycles = -1
    private var phase2Move: ReactorManPhase2Move? = null
    private var lastPhase2Move: ReactorManPhase2Move? = null
    private var standCycles = -1
    private var cyclesSinceRun = -1

    private val projectiles = Array<ReactorShot>()
    private val orbitBalls = Array<ReactorShot>()
    private val orbitFireTimer = Timer()
    private var orbitAngle = 0f
    private var gigaFloorY = 0f
    private var gigaFlightTime = 0f
    private var gigaRiseStopped = false
    // Fired balls leave orbitBalls, so a ball's ring slot is its list index plus this count.
    private var orbitFiredCount = 0

    private val beamerSpawnProps = Array<Properties>()
    private val activeBeamers = ObjectMap<Int, TubeBeamerV2>()
    private val queuedBeamerIndices = Queue<Int>()
    private val endBeamCallbacks = Array<() -> Unit>().apply {
        for (i in 0 until ReactorManTuning.GIGA_LASER_BEAMER_COUNT) add { onBeamerEndBeam(i) }
    }

    private val reusableIndexArray = Array<Int>()
    private val reusableFloatArray = Array<Float>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_1.source)
            val failedKeys = Array<String>()
            animDefs.keys().forEach { key ->
                val region = atlas.findRegion("$TAG/$key")
                if (region == null) {
                    failedKeys.add(key)
                    return@forEach
                }
                regions.put(key, region)
            }
            gdxArrayOf(SLAM_ATOMS_KEY, SLAM_GLOW_KEY, GIGA_AURA_KEY).forEach { key ->
                val region = atlas.findRegion("$TAG/$key")
                if (region == null) failedKeys.add(key) else regions.put(key, region)
            }
            if (!failedKeys.isEmpty) throw IllegalStateException("Failed to fetch regions for keys: $failedKeys")
        }
        super.init()

        addComponent(defineAnimationsComponent())

        stateMachine = buildStateMachine()

        damageOverrides.put(Axe::class, dmgNeg(3))
        damageOverrides.put(SlashWave::class, dmgNeg(3))
        damageOverrides.put(ReactorShot::class, dmgNeg(3))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        stateMachine.reset()
        stateTimers.values().forEach { it.reset() }
        otherTimers.values().forEach { it.reset() }

        FacingUtils.setFacingOf(this, this::onChangeFacing)

        standCycles = -1
        jumpCycles = -1
        cyclesSinceRun = -1
        phaseFlashTimer.setToEnd()
        phaseFlashPending = false
        phase2Move = null
        lastPhase2Move = null

        (1..ReactorManTuning.GIGA_LASER_BEAMER_COUNT).forEach { index ->
            val obj = spawnProps.get("${ConstKeys.BEAMER}_$index", RectangleMapObject::class)!!
            beamerSpawnProps.add(obj.toProps())
        }
    }

    override fun onHealthPhaseStart(phase: Int) {
        GameLogger.debug(TAG, "onHealthPhaseStart(): phase=$phase")
        shakeCamera(ReactorManTuning.PHASE_SHAKE_DUR)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
        phaseFlashPending = true
    }

    override fun isReady(delta: Float) = stateTimers[ReactorManState.INIT].isFinished()

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        projectiles.forEach { it.destroy() }
        projectiles.clear()
        destroyOrbitBalls()

        activeBeamers.values().forEach { it.stopBeaming() }
        activeBeamers.clear()
        beamerSpawnProps.clear()

        reusableIndexArray.clear()
        reusableFloatArray.clear()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        if (!super.canBeDamagedBy(damager)) return false
        if (damager is ReactorShot && damager.owner.asPlayer == null) return false
        if (damager.isAny(SlashWave::class, Axe::class)) return true
        return !isShielded()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            if (bossComponent.phase == BossPhase.INTRO) return@update

            if (defeated) {
                body.physics.velocity.setZero()
                body.physics.gravityOn = false
                destroyOrbitBalls()
                explodeOnDefeat(delta)
                return@update
            }

            if (phaseFlashPending && currentState == ReactorManState.STAND) startPhaseFlash()
            if (currentState == ReactorManState.STAND && !phaseFlashTimer.isFinished()) phaseFlashTimer.update(delta)

            currentStateTimer?.let {
                if (shouldUpdateTimer()) {
                    it.update(delta)
                    if (it.isFinished() && shouldTriggerNextStateOnTimerEnd()) stateMachine.next()
                }
            }

            if (canChangeFacing()) {
                val changeFacingDelay = otherTimers[CHANGE_FACING_DELAY_KEY]
                changeFacingDelay.update(delta)
                if (changeFacingDelay.isFinished()) FacingUtils.setFacingOf(this, this::onChangeFacing)
            }

            when (currentState) {
                ReactorManState.STAND ->
                    if (body.isSensing(BodySense.FEET_ON_GROUND)) body.physics.velocity.x = 0f

                ReactorManState.STAND_THROW, ReactorManState.STAND_THROW_TWO -> {
                    if (body.isSensing(BodySense.FEET_ON_GROUND)) body.physics.velocity.x = 0f
                    otherTimers[STAND_THROW_DELAY_KEY].update(delta)
                }

                ReactorManState.JUMP -> if (shouldEndJump() || body.physics.velocity.y < 0f) stateMachine.next()
                ReactorManState.JUMP_THROW, ReactorManState.JUMP_THROW_TWO -> when {
                    !stateTimers[currentState].isFinished() -> body.physics.velocity.setZero()
                    shouldEndJump() -> stateMachine.next()
                }

                ReactorManState.RUN -> {
                    val speed = UtilMethods.interpolate(
                        ReactorManTuning.RUN_MIN_SPEED, ReactorManTuning.RUN_MAX_SPEED, getHealthRatio()
                    )
                    body.physics.velocity.set(speed * ConstVals.PPM * facing.value, 0f)
                    if (shouldStopRunning()) stateMachine.next()
                }

                ReactorManState.CORE_ORBIT -> {
                    if (body.isSensing(BodySense.FEET_ON_GROUND)) body.physics.velocity.x = 0f
                    updateCoreOrbit(delta)
                }

                ReactorManState.SLAM_CROUCH, ReactorManState.SLAM_CHARGE, ReactorManState.SLAM_PUNCH ->
                    if (body.isSensing(BodySense.FEET_ON_GROUND)) body.physics.velocity.x = 0f

                ReactorManState.GIGA_STAND -> body.physics.velocity.setZero()
                ReactorManState.GIGA_RISE -> {
                    when {
                        !stateTimers[currentState].isFinished() -> {
                            val velY = min(
                                ReactorManTuning.GIGA_RISE_MAX_VEL * ConstVals.PPM,
                                body.physics.velocity.y + (ReactorManTuning.GIGA_RISE_IMPULSE * ConstVals.PPM * delta)
                            )
                            body.physics.velocity.set(0f, velY)
                        }

                        else -> {
                            // The rise slows to a stop once; after it, the phase 2 flight moves him up and down
                            // and must not stop the beams.
                            if (!gigaRiseStopped) {
                                if (body.physics.velocity.y > 0.1f * ConstVals.PPM) {
                                    body.physics.velocity.y -=
                                        ReactorManTuning.GIGA_STOP_RISING_IMPULSE * ConstVals.PPM * delta
                                    return@update
                                }
                                gigaRiseStopped = true
                            }

                            if (usesPhase2Moves()) updateGigaFlight(delta) else body.physics.velocity.setZero()

                            val delay = otherTimers[GIGA_DELAY_BETWEEN_BEAMS_KEY]
                            delay.update(delta)

                            if (delay.isFinished()) {
                                var index = queuedBeamerIndices.removeFirst()

                                if (index == -1 || index >= ReactorManTuning.GIGA_LASER_BEAMER_COUNT) {
                                    GameLogger.debug(TAG, "update(): queued beamer index out of bounds: $index")
                                    index = findBeamerOverMegaman()
                                    GameLogger.debug(TAG, "update(): found beamer index over Megaman: $index")
                                }

                                if (index == -1 || activeBeamers.containsKey(index)) {
                                    GameLogger.debug(TAG, "update(): cannot beam at index: $index")

                                    val indexArray = reloadIndexArray()
                                    for (i in 0 until indexArray.size)
                                        if (!activeBeamers.containsKey(i)) {
                                            GameLogger.debug(TAG, "update(): found suitable index to beam: $i")
                                            index = i
                                            break
                                        }
                                }

                                when {
                                    index != -1 -> {
                                        GameLogger.debug(TAG, "update(): start beaming at index: $index")
                                        startBeamer(index)
                                    }

                                    else -> GameLogger.error(TAG, "update(): failed to find beamer to beam")
                                }

                                val tuning = ReactorManTuning.of(services.gameState.hardMode)
                                val duration = UtilMethods.interpolate(
                                    tuning.gigaBeamDelayMin, tuning.gigaBeamDelayMax, getHealthRatio()
                                )
                                delay.resetDuration(duration)
                            }

                            if (queuedBeamerIndices.isEmpty) {
                                GameLogger.debug(TAG, "update(): queued beams empty, go to next state")
                                stateMachine.next()
                            }
                        }
                    }
                }

                else -> {}
            }

            if (projectiles.size >= 1 && projectiles[0].existenceState.liveNow)
                projectiles[0].body.setCenter(getProjectilePosition1())

            if (projectiles.size >= 2 && projectiles[1].existenceState.liveNow)
                projectiles[1].body.setCenter(getProjectilePosition2())
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(1.5f * ConstVals.PPM, 2f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val headFixture = Fixture(
            body, FixtureType.HEAD, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM)
        )
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.ORANGE
        debugShapes.add { headFixture }

        val feetFixture = Fixture(
            body, FixtureType.FEET, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM)
        )
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture = Fixture(
            body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.25f * ConstVals.PPM)
        )
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.YELLOW
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(
            body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.25f * ConstVals.PPM)
        )
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.YELLOW
        debugShapes.add { rightFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            HeadUtils.stopJumpingIfHitHead(body)

            body.physics.gravityOn = shouldApplyGravity()

            if (body.physics.gravityOn) {
                val gravity = if (body.isSensing(BodySense.FEET_ON_GROUND)) ReactorManTuning.GROUND_GRAVITY
                else ReactorManTuning.GRAVITY
                body.physics.gravity.y = gravity * ConstVals.PPM
            }

            body.physics.applyFrictionX = shouldApplyFrictionX()
            body.physics.frictionOnSelf.x = getFrictionX()

            body.physics.applyFrictionY = shouldApplyFrictionY()
            body.physics.frictionOnSelf.y = getFrictionY()

            body.fixtures[FixtureType.SHIELD].first().setActive(isShielded())
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        val component = BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE, FixtureType.SHIELD)
        )

        // The body and the shield fixtures have the same shape, and a projectile's body hit runs before its shield
        // hit: a bullet that hits a body which it cannot damage explodes. So while shielded, a projectile skips the
        // body and bounces off the shield. Only the shield piercers (see canBeDamagedBy) still hit the body.
        val bodyFixture = body.fixtures[FixtureType.BODY].first()
        bodyFixture.addFixtureLabel(FixtureLabel.NO_PROJECTILE_COLLISION)
        bodyFixture.setReceiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION) { projectile, _ ->
            !isShielded() || projectile.isAny(SlashWave::class, Axe::class)
        }

        return component
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(SPRITE_SIZE * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink || services.levelState.roomTransition
        }
        .sprite(SLAM_ATOMS_KEY, slamFistOverlaySprite())
        .preProcess { _, sprite -> updateSlamFistOverlay(sprite) }
        .sprite(SLAM_GLOW_KEY, slamFistOverlaySprite())
        .preProcess { _, sprite -> updateSlamFistOverlay(sprite) }
        .sprite(
            GIGA_AURA_KEY,
            GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1)).also { sprite ->
                sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
            }
        )
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = defeated || damageBlink || services.levelState.roomTransition ||
                !currentState.equalsAny(ReactorManState.GIGA_STAND, ReactorManState.GIGA_RISE)
        }
        .build()

    private fun slamFistOverlaySprite() = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1)).also { sprite ->
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
    }

    // The atoms and glow overlays have their cell centre on the charge fist, in the boss's facing.
    private fun updateSlamFistOverlay(sprite: GameSprite) {
        sprite.setCenter(getArtPoint(ReactorManTuning.SLAM_FIST_X, ReactorManTuning.SLAM_FIST_Y))
        sprite.setFlip(isFacing(Facing.RIGHT), false)
        sprite.hidden = defeated || currentState != ReactorManState.SLAM_CHARGE ||
            services.levelState.roomTransition
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier key@{
                    if (defeated) return@key "defeated"

                    if (!body.isSensing(BodySense.FEET_ON_GROUND) &&
                        currentState.equalsAny(
                            ReactorManState.INIT,
                            ReactorManState.STAND,
                            ReactorManState.STAND_THROW,
                            ReactorManState.STAND_THROW_TWO
                        )
                    ) return@key "jump"

                    if (currentState == ReactorManState.STAND_THROW_TWO &&
                        !otherTimers[STAND_THROW_DELAY_KEY].isFinished()
                    ) return@key "stand_down"

                    if (currentState == ReactorManState.STAND_THROW &&
                        stateTimers[ReactorManState.STAND_THROW].isAtBeginning()
                    ) return@key "stand_down"

                    if (currentState.equalsAny(ReactorManState.JUMP_THROW, ReactorManState.JUMP_THROW_TWO) &&
                        stateTimers[currentState].isFinished()
                    ) return@key "jump"

                    return@key when (currentState) {
                        ReactorManState.STAND -> when {
                            !phaseFlashTimer.isFinished() -> "phase_flash"
                            projectiles.size == 1 -> "stand"
                            else -> "stand_down"
                        }
                        ReactorManState.STAND_THROW -> standThrowAnimKey()
                        ReactorManState.JUMP -> if (projectiles.size == 1) "jump_charge" else "jump"
                        ReactorManState.JUMP_THROW -> "jump_throw_short"
                        ReactorManState.CORE_ORBIT -> if (isCoreOrbitFiring()) "orbit_fire" else "orbit_charge"
                        else -> currentState.name.lowercase()
                    }
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        try {
                            val animation = Animation(regions[key], rows, columns, durations, loop)
                            animations.put(key, animation)
                        } catch (e: Exception) {
                            throw IllegalStateException("Failed to build animation for key: $key", e)
                        }
                    }
                }
                .build()
        )
        .key(SLAM_ATOMS_KEY)
        .animator(overlayAnimator(SLAM_ATOMS_KEY, slamAtomsDef))
        .key(SLAM_GLOW_KEY)
        .animator(overlayAnimator(SLAM_GLOW_KEY, slamGlowDef))
        .key(GIGA_AURA_KEY)
        .animator(gigaAuraAnimator())
        .build()

    private fun gigaAuraAnimator(): Animator {
        val region = regions[GIGA_AURA_KEY]
        val cell = region.regionWidth
        val start = TextureRegion(region, 0, 0, cell, cell * GIGA_AURA_START_FRAMES)
        val loop = TextureRegion(region, 0, cell * GIGA_AURA_START_FRAMES, cell, cell * GIGA_AURA_LOOP_FRAMES)
        return AnimatorBuilder()
            .setKeySupplier { if (currentState == ReactorManState.GIGA_STAND) "start" else "loop" }
            .addAnimations(
                "start" pairTo Animation(start, GIGA_AURA_START_FRAMES, 1, GIGA_AURA_FRAME_DUR, false),
                "loop" pairTo Animation(loop, GIGA_AURA_LOOP_FRAMES, 1, GIGA_AURA_FRAME_DUR, true)
            )
            .build()
    }

    private fun overlayAnimator(key: String, def: AnimationDef) =
        Animator(Animation(regions[key], def.rows, def.cols, def.durations, def.loop))

    private fun buildStateMachine() = EnumStateMachineBuilder.create<ReactorManState>()
        .initialState(ReactorManState.INIT)
        .onChangeState(this::onChangeState)
        // init
        .transition(ReactorManState.INIT, ReactorManState.STAND) { true }
        // stand
        .transition(ReactorManState.STAND, ReactorManState.RUN) { shouldStartRunning() }
        .transition(ReactorManState.STAND, ReactorManState.GIGA_STAND) { shouldPerformGigaAttack() }
        .transition(ReactorManState.STAND, ReactorManState.CORE_ORBIT) {
            isPhase2Move(ReactorManPhase2Move.CORE_ORBIT)
        }
        .transition(ReactorManState.STAND, ReactorManState.SLAM_CROUCH) {
            isPhase2Move(ReactorManPhase2Move.MELTDOWN_SLAM)
        }
        .transition(ReactorManState.STAND, ReactorManState.STAND_THROW_TWO) {
            !usesPhase2Moves() && shouldPerformStandTwoThrow()
        }
        .transition(ReactorManState.STAND, ReactorManState.STAND_THROW) { true }
        // run
        .transition(ReactorManState.RUN, ReactorManState.STAND) { true }
        // stand throw
        .transition(ReactorManState.STAND_THROW, ReactorManState.JUMP) { true }
        // core orbit
        .transition(ReactorManState.CORE_ORBIT, ReactorManState.JUMP) { true }
        // stand throw two
        .transition(ReactorManState.STAND_THROW_TWO, ReactorManState.JUMP) { true }
        // jump
        .transition(ReactorManState.JUMP, ReactorManState.JUMP_THROW) { projectiles.size == 1 }
        .transition(ReactorManState.JUMP, ReactorManState.STAND) { shouldEndJump() }
        .transition(ReactorManState.JUMP, ReactorManState.JUMP_THROW_TWO) { true }
        // jump throw
        .transition(ReactorManState.JUMP_THROW, ReactorManState.STAND) { true }
        // jump throw two
        .transition(ReactorManState.JUMP_THROW_TWO, ReactorManState.STAND) { true }
        // slam
        .transition(ReactorManState.SLAM_CROUCH, ReactorManState.SLAM_CHARGE) { true }
        .transition(ReactorManState.SLAM_CHARGE, ReactorManState.SLAM_PUNCH) { true }
        .transition(ReactorManState.SLAM_PUNCH, ReactorManState.STAND) { true }
        // giga stand
        .transition(ReactorManState.GIGA_STAND, ReactorManState.GIGA_RISE) { true }
        // giga rise
        .transition(ReactorManState.GIGA_RISE, ReactorManState.STAND) { true }
        // build
        .build()

    private fun onChangeState(current: ReactorManState, previous: ReactorManState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")

        when (previous) {
            ReactorManState.GIGA_STAND, ReactorManState.GIGA_RISE -> standCycles = -1
            ReactorManState.RUN -> cyclesSinceRun = -1
            else -> {}
        }

        if (previous == ReactorManState.STAND && usesPhase2Moves()) when (current) {
            ReactorManState.STAND_THROW -> lastPhase2Move = ReactorManPhase2Move.CHAIN_THROW
            ReactorManState.CORE_ORBIT -> lastPhase2Move = ReactorManPhase2Move.CORE_ORBIT
            ReactorManState.SLAM_CROUCH -> lastPhase2Move = ReactorManPhase2Move.MELTDOWN_SLAM
            else -> {}
        }

        val timer = stateTimers[current]

        when (current) {
            ReactorManState.JUMP -> {
                jump()
                jumpCycles++
                if (jumpCycles % 2 == 0) spawnProjectile()
            }

            ReactorManState.SLAM_CHARGE -> requestToPlaySound(SoundAsset.REACTOR_CHARGE_SOUND, false, false)

            ReactorManState.STAND -> {
                phase2Move = null
                if (phaseFlashPending) startPhaseFlash()
                val duration = UtilMethods.interpolate(
                    ReactorManTuning.STAND_MIN_DUR, ReactorManTuning.STAND_MAX_DUR, getHealthRatio()
                )
                timer?.resetDuration(duration)

                standCycles++
                cyclesSinceRun++
            }

            ReactorManState.RUN -> FacingUtils.setFacingOf(this)
            ReactorManState.STAND_THROW -> otherTimers[STAND_THROW_DELAY_KEY].reset()

            ReactorManState.CORE_ORBIT -> startCoreOrbit()

            ReactorManState.STAND_THROW_TWO -> {
                (0 until 2).forEach { _ -> spawnProjectile() }
                otherTimers[STAND_THROW_DELAY_KEY].reset()
            }

            ReactorManState.GIGA_STAND -> {
                gigaFloorY = body.getY()
                gigaFlightTime = 0f
                gigaRiseStopped = false
                requestToPlaySound(SoundAsset.REACTOR_GIGA_START_SOUND, false)
            }

            ReactorManState.GIGA_RISE -> {
                queueBeams()

                val delay = otherTimers[GIGA_DELAY_BETWEEN_BEAMS_KEY]
                delay.setToEnd()
            }

            else -> {}
        }

        if (!current.equalsAny(ReactorManState.INIT, ReactorManState.STAND)) timer?.reset()
    }

    private fun reloadIndexArray(): Array<Int> {
        val index = services.random.nextInt(0, ReactorManTuning.GIGA_LASER_BEAMS_ARRAYS.size - 1)
        val array = ReactorManTuning.GIGA_LASER_BEAMS_ARRAYS[index]

        GameLogger.debug(TAG, "reloadIndexArray(): index=$index, array=$array")

        reusableIndexArray.clear()
        reusableIndexArray.addAll(array)

        return reusableIndexArray
    }

    private fun queueBeams() {
        val indexArray = reloadIndexArray()
        while (!indexArray.isEmpty) {
            val index = indexArray.pop()
            queuedBeamerIndices.addLast(index)
        }
        GameLogger.debug(TAG, "queueBeams(): $queuedBeamerIndices")
    }

    private fun findBeamerOverMegaman(): Int {
        val megamanBounds = targetPlayer.body.getBounds()

        reusableFloatArray.clear()
        reusableFloatArray.addAll(megamanBounds.getX(), megamanBounds.getCenter().x, megamanBounds.getMaxX())

        GameLogger.debug(TAG, "findBeamerOverMegaman(): points to test: $reusableFloatArray")

        for (i in 0 until beamerSpawnProps.size) {
            if (activeBeamers.containsKey(i)) continue

            val bounds = beamerSpawnProps[i].get(ConstKeys.BOUNDS, GameRectangle::class)!!
            val beamerX = bounds.getX()
            val beamerMaxX = bounds.getMaxX()

            GameLogger.debug(
                TAG,
                "findBeamerOverMegaman(): testing: beamerX=$beamerX, beamerMaxX=$beamerMaxX, index=$i"
            )

            val inBounds = reusableFloatArray.any { it in beamerX..beamerMaxX }
            if (inBounds) {
                GameLogger.debug(TAG, "findBeamerOverMegaman(): success: found beamer at index: $i")
                return i
            }
        }

        GameLogger.error(TAG, "findBeamerOverMegaman(): failure: failed to find beamer")
        return -1
    }

    private fun startBeamer(index: Int) {
        val beamer = getBeamer(index)
        beamer.onEndBeam = endBeamCallbacks[index]
        beamer.startBeamDelay(ReactorManTuning.BEAM_DELAY)
        activeBeamers.put(index, beamer)
        GameLogger.debug(TAG, "startBeamer(): index=$index, beamer=$beamer")
    }

    private fun onBeamerEndBeam(index: Int) {
        val beamer = activeBeamers.remove(index)
            ?: throw IllegalStateException("Beamer index $index ended a beam but is not in the active beamers")
        beamer.canBeam = false
        beamer.onEndBeam = null
    }

    private fun getBeamer(index: Int): TubeBeamerV2 {
        val id = beamerSpawnProps[index].get(ConstKeys.ID, Int::class)!!
        val entities = MegaGameEntities.getOfId(id).orderedItems()
        for (i in 0 until entities.size) {
            val entity = entities[i]
            if (entity is TubeBeamerV2) return entity
        }
        throw IllegalStateException(
            "No live TubeBeamerV2 for map object $id (beamer index $index): the boss room needs a TubeBeamerV2 " +
                "spawn in the hazards layer for each beamer_N property of ReactorMan"
        )
    }

    private fun jump() {
        GameLogger.debug(TAG, "jump()")
        val impulse = MegaUtilMethods.calculateJumpImpulse(
            body.getPosition(), targetPlayer.body.getPosition(), ReactorManTuning.JUMP_IMPULSE * ConstVals.PPM
        )
        body.physics.velocity.set(impulse)
    }

    private fun shouldApplyGravity(): Boolean {
        if (defeated || currentState == ReactorManState.GIGA_RISE) return false

        if (currentState.equalsAny(ReactorManState.JUMP_THROW, ReactorManState.JUMP_THROW_TWO))
            return stateTimers[currentState].isFinished()

        return true
    }

    private fun shouldApplyFrictionX() = true

    private fun getFrictionX() = 1f

    private fun shouldApplyFrictionY() = currentState != ReactorManState.INIT

    private fun getFrictionY() = 1f

    private fun shouldUpdateTimer() = when (currentState) {
        ReactorManState.INIT, ReactorManState.RUN -> body.isSensing(BodySense.FEET_ON_GROUND)
        ReactorManState.STAND -> body.isSensing(BodySense.FEET_ON_GROUND) && phaseFlashTimer.isFinished()

        ReactorManState.STAND_THROW, ReactorManState.STAND_THROW_TWO ->
            body.isSensing(BodySense.FEET_ON_GROUND) && otherTimers[STAND_THROW_DELAY_KEY].isFinished()

        else -> true
    }

    private fun shouldTriggerNextStateOnTimerEnd() = when (currentState) {
        ReactorManState.JUMP_THROW, ReactorManState.JUMP_THROW_TWO -> shouldEndJump()
        else -> currentState != ReactorManState.GIGA_RISE
    }

    private fun isPhase2Move(move: ReactorManPhase2Move): Boolean {
        if (!usesPhase2Moves()) return false
        val picked = phase2Move ?: ReactorManMovePool.pick(services.random, lastPhase2Move)
        phase2Move = picked
        return picked == move
    }

    // healthPhase turns 2 on the hit that ends phase 1, which can land in the middle of a phase 1 move; the phase flash
    // waits for the next STAND. Phase 2 behavior starts with the flash, so a phase 1 move never ends as a phase 2 one.
    private fun usesPhase2Moves() = healthPhase == 2 && !phaseFlashPending

    private fun shouldPerformStandTwoThrow() = standCycles > 0 && standCycles % 2 == 0

    private fun shouldPerformGigaAttack(): Boolean {
        if (standCycles < ReactorManTuning.MIN_CYCLES_BEFORE_GIGA) return false

        val chance = services.random.nextFloat(0f, 100f)
        return chance < standCycles * ReactorManTuning.GIGA_CHANCE_DELTA
    }

    private fun standThrowAnimKey(): String {
        val time = stateTimers[ReactorManState.STAND_THROW].time
        return when {
            time < ReactorManTuning.CHARGE_DUR -> "charge"
            time < ReactorManTuning.STAND_THROW_TIME -> "wind_up"
            else -> "throw"
        }
    }

    private fun getArtPoint(cellX: Int, cellY: Int): Vector2 {
        val artPixel = SPRITE_SIZE * ConstVals.PPM / ReactorManTuning.ART_CELL_SIZE
        return body.getPositionPoint(Position.BOTTOM_CENTER).add(
            (cellX - ReactorManTuning.ART_CELL_SIZE / 2f) * artPixel * -facing.value,
            (ReactorManTuning.ART_CELL_SIZE - cellY) * artPixel
        )
    }

    private fun getProjectilePosition1() = when (currentState) {
        ReactorManState.STAND_THROW -> {
            val time = stateTimers[ReactorManState.STAND_THROW].time
            when {
                time < ReactorManTuning.CHARGE_DUR ->
                    getArtPoint(ReactorManTuning.CHARGE_HOLD_X, ReactorManTuning.CHARGE_HOLD_Y)
                time < ReactorManTuning.CHARGE_DUR + ReactorManTuning.WIND_UP_RAISE_DUR ->
                    getArtPoint(ReactorManTuning.WIND_UP_RAISE_HOLD_X, ReactorManTuning.WIND_UP_RAISE_HOLD_Y)
                else -> getArtPoint(ReactorManTuning.THROW_RELEASE_X, ReactorManTuning.THROW_RELEASE_Y)
            }
        }

        ReactorManState.JUMP -> getArtPoint(ReactorManTuning.JUMP_CHARGE_HOLD_X, ReactorManTuning.JUMP_CHARGE_HOLD_Y)
        ReactorManState.JUMP_THROW -> body.getPositionPoint(Position.TOP_CENTER).add(
            0.25f * ConstVals.PPM * -facing.value,
            (if (body.isSensing(BodySense.FEET_ON_GROUND)) 0.1f else 0.25f) * ConstVals.PPM
        )

        else -> body.getCenter().add(ConstVals.PPM.toFloat() * -facing.value, 0f)
    }

    private fun getProjectilePosition2() = when (currentState) {
        ReactorManState.STAND_THROW, ReactorManState.JUMP_THROW -> body.getPositionPoint(Position.TOP_CENTER).add(
            0.25f * ConstVals.PPM * facing.value,
            (if (body.isSensing(BodySense.FEET_ON_GROUND)) 0.1f else 0.25f) * ConstVals.PPM
        )

        else -> body.getCenter().add(ConstVals.PPM.toFloat() * facing.value, 0f)
    }

    private fun spawnProjectile() {
        val sizeBefore = projectiles.size

        val spawn = if (projectiles.isEmpty) getProjectilePosition1() else getProjectilePosition2()

        val projectile = MegaEntityFactory.fetch(ReactorShot::class)!!
        projectile.spawn(
            props(
                ConstKeys.BIG pairTo true,
                ConstKeys.GROW pairTo true,
                ConstKeys.OWNER pairTo this,
                ConstKeys.ACTIVE pairTo false,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.GRAVITY_ON pairTo false
            )
        )

        projectiles.add(projectile)
        requestToPlaySound(SoundAsset.REACTOR_CHARGE_SOUND, false, false)

        GameLogger.debug(
            TAG,
            "spawnProjectile(): projectiles.sizeBeforeSpawn=$sizeBefore, spawn=$spawn, projectiles=$projectiles"
        )
    }

    private fun throwOneProjectile() {
        if (projectiles.size != 1) throw IllegalStateException(
            "Should not call throwOneProjectile() if projectiles size = ${projectiles.size}"
        )

        val trajectory = targetPlayer.body.getPositionPoint(Position.TOP_CENTER)
            .add(0f, 0.2f * ConstVals.PPM)
            .sub(body.getCenter())
            .nor()
            .scl(ReactorManTuning.PROJ_SPEED * ConstVals.PPM)

        val projectile = projectiles.pop()
        projectile.body.setCenter(getProjectilePosition1())
        projectile.body.physics.velocity.set(trajectory)
        projectile.body.physics.gravityOn = true
        projectile.active = true
        requestToPlaySound(SoundAsset.REACTOR_THROW_SOUND, false)

        if (usesPhase2Moves() && currentState == ReactorManState.STAND_THROW) {
            val tuning = ReactorManTuning.of(services.gameState.hardMode)
            projectile.armChainSplit(
                ReactorManTuning.CHAIN_SPLIT_DELAY,
                tuning.chainSplitCount,
                tuning.chainSplitSpreadDeg,
                ReactorManTuning.CHAIN_SPLIT_SPEED
            )
        }

        GameLogger.debug(TAG, "throwOneProjectile(): trajectory=$trajectory, projectile=$projectile")
    }

    private fun throwTwoProjectiles() {
        if (projectiles.size != 2) throw IllegalStateException(
            "Should not call throwTwoProjectiles() if projectiles size = ${projectiles.size}"
        )

        for (i in 0 until 2) {
            val trajectory = GameObjectPools.fetch(Vector2::class)
                .set((if (i == 0) -facing.value else facing.value).toFloat(), 0.25f)
                .nor().scl(ReactorManTuning.PROJ_SPEED * ConstVals.PPM)

            val projectile = projectiles[i]
            projectile.body.physics.velocity.set(trajectory)
            projectile.body.physics.gravityOn = true
            projectile.active = true
        }

        projectiles.clear()
        requestToPlaySound(SoundAsset.REACTOR_THROW_SOUND, false)
    }

    private fun shouldStartRunning() = cyclesSinceRun >= ReactorManTuning.CYCLES_BEFORE_RUN &&
        abs(targetPlayer.body.getX() - body.getX()) >= ReactorManTuning.MIN_DIST_TO_TRIGGER_RUN * ConstVals.PPM &&
        services.random.nextFloat(0f, 100f) <= ReactorManTuning.RUN_CHANCE

    private fun shouldStopRunning() = FacingUtils.isFacingBlock(this)

    private fun shouldEndJump() = body.physics.velocity.y <= 0f && body.isSensing(BodySense.FEET_ON_GROUND)

    private fun canChangeFacing() = !currentState.equalsAny(
        ReactorManState.GIGA_STAND,
        ReactorManState.GIGA_RISE,
        ReactorManState.RUN,
        ReactorManState.SLAM_CROUCH,
        ReactorManState.SLAM_CHARGE,
        ReactorManState.SLAM_PUNCH
    )

    private fun onChangeFacing(current: Facing, previous: Facing?) {
        GameLogger.debug(TAG, "onChangeFacing(): current=$current, previous=$previous, state=$currentState")
        otherTimers[CHANGE_FACING_DELAY_KEY].reset()
    }

    private fun startPhaseFlash() {
        phaseFlashPending = false
        phaseFlashTimer.reset()
    }

    private fun startCoreOrbit() {
        val tuning = ReactorManTuning.of(services.gameState.hardMode)
        orbitAngle = 0f
        orbitFiredCount = 0
        orbitFireTimer.resetDuration(tuning.orbitFireInterval)
        stateTimers[ReactorManState.CORE_ORBIT].resetDuration(
            ReactorManTuning.ORBIT_DUR + tuning.orbitBallCount * tuning.orbitFireInterval + ReactorManTuning.ORBIT_END_DUR
        )
        for (i in 0 until tuning.orbitBallCount) {
            val ball = MegaEntityFactory.fetch(ReactorShot::class)!!
            ball.spawn(
                props(
                    ConstKeys.BIG pairTo false,
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.ACTIVE pairTo false,
                    ConstKeys.POSITION pairTo getOrbitPoint(i, tuning.orbitBallCount),
                    ConstKeys.GRAVITY_ON pairTo false
                )
            )
            orbitBalls.add(ball)
        }
        requestToPlaySound(SoundAsset.REACTOR_ORBIT_HUM_SOUND, false)
    }

    // Phase 2: flies across the room on a sine wave whose lowest point stays above the head of a player on the floor.
    private fun updateGigaFlight(delta: Float) {
        gigaFlightTime += delta

        val room = services.levelState.currentRoom?.rectangle
        val margin = ReactorManTuning.GIGA_FLIGHT_EDGE_MARGIN * ConstVals.PPM
        if (isFacing(Facing.LEFT) &&
            (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT) || (room != null && body.getX() <= room.x + margin))
        ) facing = Facing.RIGHT
        else if (isFacing(Facing.RIGHT) &&
            (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT) ||
                (room != null && body.getMaxX() >= room.x + room.width - margin))
        ) facing = Facing.LEFT

        // The wave's own vertical speed plus a pull back onto it: the pull alone lags a fast wave and cuts its height.
        val angularSpeed = MathUtils.PI2 / ReactorManTuning.GIGA_FLIGHT_PERIOD
        val amplitude = ReactorManTuning.GIGA_FLIGHT_AMPLITUDE * ConstVals.PPM
        val targetY = gigaFloorY + ReactorManTuning.GIGA_FLIGHT_BASE_HEIGHT * ConstVals.PPM +
            amplitude * MathUtils.sin(angularSpeed * gigaFlightTime)
        val waveSpeedY = amplitude * angularSpeed * MathUtils.cos(angularSpeed * gigaFlightTime)
        body.physics.velocity.set(
            ReactorManTuning.GIGA_FLIGHT_SPEED_X * ConstVals.PPM * facing.value,
            waveSpeedY + (targetY - body.getY()) * ReactorManTuning.GIGA_FLIGHT_CATCH_UP
        )
    }

    private fun isCoreOrbitFiring() = stateTimers[ReactorManState.CORE_ORBIT].time >= ReactorManTuning.ORBIT_DUR

    private fun getOrbitPoint(index: Int, count: Int): Vector2 {
        val angle = orbitAngle + index * 360f / count
        return body.getCenter().add(
            GameObjectPools.fetch(Vector2::class).set(ReactorManTuning.ORBIT_RADIUS * ConstVals.PPM, 0f)
                .setAngleDeg(angle)
        )
    }

    private fun updateCoreOrbit(delta: Float) {
        orbitAngle = (orbitAngle + ReactorManTuning.ORBIT_SPEED_DEG * delta) % 360f
        val tuning = ReactorManTuning.of(services.gameState.hardMode)
        if (isCoreOrbitFiring() && !orbitBalls.isEmpty) {
            orbitFireTimer.update(delta)
            if (orbitFireTimer.isFinished()) {
                fireOrbitBall()
                orbitFireTimer.reset()
            }
        }
        for (i in 0 until orbitBalls.size) {
            val ball = orbitBalls[i]
            if (ball.existenceState.liveNow) {
                ball.body.setCenter(getOrbitPoint(i + orbitFiredCount, tuning.orbitBallCount))
            }
        }
    }

    private fun fireOrbitBall() {
        val ball = orbitBalls.removeIndex(0)
        orbitFiredCount++
        if (!ball.existenceState.liveNow) return
        val trajectory = GameObjectPools.fetch(Vector2::class)
            .set(targetPlayer.body.getCenter())
            .sub(ball.body.getCenter())
            .nor()
            .scl(ReactorManTuning.ORBIT_FIRE_SPEED * ConstVals.PPM)
        ball.body.physics.velocity.set(trajectory)
        ball.active = true
        requestToPlaySound(SoundAsset.REACTOR_ORBIT_FIRE_SOUND, false)
    }

    private fun slamPunchImpact() {
        requestToPlaySound(SoundAsset.REACTOR_SLAM_SOUND, false)
        requestToPlaySound(SoundAsset.REACTOR_SHOCKWAVE_SOUND, false)
        val speed = ReactorManTuning.of(services.gameState.hardMode).shockwaveSpeed * ConstVals.PPM
        for (side in 0 until 2) {
            val forward = side == 0
            val direction = if (forward) facing.value.toFloat() else -facing.value.toFloat()
            val position = if (forward) GameObjectPools.fetch(Vector2::class).set(
                getArtPoint(ReactorManTuning.SLAM_IMPACT_X, ReactorManTuning.ART_CELL_SIZE).x, body.getY()
            ) else body.getPositionPoint(Position.BOTTOM_CENTER).add(direction * body.getWidth() / 2f, 0f)
            MegaEntityFactory.fetch(ReactorShockwave::class)!!.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo GameObjectPools.fetch(Vector2::class).set(direction * speed, 0f)
                )
            )
        }
        shakeCamera(ReactorManTuning.SLAM_SHAKE_DUR)
    }

    private fun shakeCamera(duration: Float) = services.events.submitEvent(
        Event(
            EventType.SHAKE_CAM, props(
                ConstKeys.DURATION pairTo duration,
                ConstKeys.INTERVAL pairTo ReactorManTuning.SHAKE_INTERVAL,
                ConstKeys.X pairTo ReactorManTuning.SHAKE_X * ConstVals.PPM,
                ConstKeys.Y pairTo ReactorManTuning.SHAKE_Y * ConstVals.PPM
            )
        )
    )

    private fun destroyOrbitBalls() {
        for (i in 0 until orbitBalls.size) orbitBalls[i].destroy()
        orbitBalls.clear()
    }

    private fun isShielded() = currentState.equalsAny(ReactorManState.GIGA_STAND, ReactorManState.GIGA_RISE)
}
