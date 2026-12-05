package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.SmoothOscillationTimer
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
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
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.OrbAim
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.IFreezerEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.MechaDragonDebris
import com.megaman.maverick.game.entities.decorations.MechaDragonDebrisSpec
import com.megaman.maverick.game.entities.decorations.MechaDragonFx
import com.megaman.maverick.game.entities.decorations.MechaDragonFxKind
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceShard
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.entities.projectiles.SpitFireball
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint
import kotlin.math.abs
import kotlin.math.roundToInt

class MechaDragon(services: MegaServices) : AbstractBoss(services, defeatDur = DEFEAT_DUR), IFreezableEntity, IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "MechaDragon"

        private const val LEFT_HOVER_TARGET = "${ConstKeys.LEFT}_${ConstKeys.HOVER}_${ConstKeys.TARGET}"
        private const val RIGHT_HOVER_TARGET = "${ConstKeys.RIGHT}_${ConstKeys.HOVER}_${ConstKeys.TARGET}"

        private const val LEFT_CHARGE_TARGET = "${ConstKeys.LEFT}_${ConstKeys.CHARGE}_${ConstKeys.TARGET}"
        private const val RIGHT_CHARGE_TARGET = "${ConstKeys.RIGHT}_${ConstKeys.CHARGE}_${ConstKeys.TARGET}"

        private const val BLOCK_ON_SPAWN = "${ConstKeys.BLOCK}_${ConstKeys.ON}_${ConstKeys.SPAWN}"

        private const val INIT_DUR = 0.5f

        private const val HOVER_IN_PLACE_DUR = 2f
        private const val HOVER_SWAY_DUR = 2f
        private const val HOVER_SWAY_X = 1f

        private const val FLY_TO_TARGET_SPEED = 6f

        private const val TURNING_AROUND_DUR = 0.5f

        private const val CHARGE_SPEED = 8f
        private const val CHARGE_BEGIN_MAX_DELAY = 2f
        private const val CHARGE_BEGIN_MIN_DELAY = 1f
        private const val CHARGE_END_DELAY = 0.1f
        private const val CHARGE_CHANCE_DELTA = 35
        private const val CHARGE_TELL_DRIFT_SPEED = 0.5f

        private const val PANIC_TELL_SCALE = 0.8f

        private const val CHARGE_FIRE_GAP = 0.35f
        private const val CHARGE_FIRE_GAP_HARD = 0.25f
        private const val CHARGE_FIRE_MOUTH_X = 2.75f
        private const val CHARGE_FIRE_MOUTH_Y = -0.125f

        private const val FIRE_DUR = 2f
        private const val FIRE_DUR_HARD = 1.5f
        private const val FIRE_TIME = 1f
        private const val FIRE_TIME_HARD = 0.75f
        private const val FIRE_MIN_DELAY = 0.5f
        private const val FIRE_MIN_DELAY_HARD = 0.25f
        private const val FIRE_MAX_DELAY = 1f
        private const val FIRE_MAX_DELAY_HARD = 0.5f
        private const val FIRE_SPEED = 10f
        private const val FIRE_ANGLE_DELTA = 75f
        private const val VOLLEY_MIN_ANGLE_GAP = 3 * SpitFireball.ANGLE_STEP

        private const val AIM_LEAD_TIME = 1f

        private const val CHARGE_FRAME_DUR = 0.07f

        private const val PANIC_DIP_DEPTH = 0.25f
        private const val PANIC_DIP_PERIOD = 1f

        private const val SNORT_SPRITE = "snort"
        private const val SNORT_CELLS = 5
        private const val SNORT_CELL_SIZE = 16
        private const val SNORT_CELL_DUR = 0.08f
        private const val SNORT_RELEASE_CELL = 2
        private const val SNORT_SPRITE_SIZE = 1f
        private const val SNORT_SPRITE_CENTER_X = 3.5f
        private const val SNORT_SPRITE_CENTER_Y = 0.75f

        private class Snort(val near: Vector2, val far: Vector2, val headOffsetY: Float)

        private val snortBursts = gdxArrayOf(Vector2(9f, 1f))
        private val snortBackBursts = gdxArrayOf(Vector2(5.5f, 4.5f))
        private val levelHeadSnort = Snort(near = Vector2(3.25f, 0.5f), far = Vector2(3.4375f, 0.75f), headOffsetY = 0f)
        private val lowHeadSnort =
            Snort(near = Vector2(3.25f, 0.375f), far = Vector2(3.4375f, 0.625f), headOffsetY = -0.125f)
        private val snorts = objectMapOf(
            "fly" pairTo levelHeadSnort,
            "pant" pairTo lowHeadSnort,
            "fire1" pairTo levelHeadSnort,
            "fire2" pairTo levelHeadSnort,
            "charging" pairTo levelHeadSnort,
            "charge_fire" pairTo levelHeadSnort,
            "charge_roar" pairTo levelHeadSnort
        )
        private val snortPeriods = objectMapOf(
            MechaDragonDamageStage.NONE pairTo 2.4f,
            MechaDragonDamageStage.HURT pairTo 1.8f,
            MechaDragonDamageStage.PANIC pairTo 1.2f
        )
        private val snortCells = Array<TextureRegion>()

        private const val DYING_DUR = 1.2f
        private const val BLOW_APART_DUR = 1.3f
        private const val DEFEAT_END_HOLD_DUR = 0.5f
        private const val DEFEAT_DUR = DYING_DUR + BLOW_APART_DUR + DEFEAT_END_HOLD_DUR
        private const val DYING_SHAKE_X = 0.0625f
        private const val DYING_SHAKE_INTERVAL = 0.05f
        private const val FIRE_BURST_INTERVAL = 0.15f
        private const val BLAST_SHAKE_DUR = 0.5f
        private const val BLAST_FIRE_BURSTS = 6
        private const val BLAST_FIRE_BURST_SPEED = 9f
        private const val BLAST_SHAKE_INTERVAL = 0.1f
        private const val BLAST_SHAKE_X = 0.001f
        private const val BLAST_SHAKE_Y = 0.005f

        private const val ART_FRAME_WIDTH = 128f
        private const val ART_FRAME_HEIGHT = 144f
        private const val GAME_PX_PER_ART_PX = 2f

        private val defeatedWoundArtPoints = gdxArrayOf(
            Vector2(85f, 101f), Vector2(30f, 50f), Vector2(76f, 68f), Vector2(63f, 105f), Vector2(86f, 86f),
            Vector2(60f, 28f)
        )
        private val defeatedCoreArtPoint = Vector2(84f, 84f)

        // TODO: take the aim mix from a shared lead-aim helper when one exists (item 158)
        private val volleyAims = gdxArrayOf(OrbAim.CURRENT, OrbAim.LEAD, OrbAim.NEAR)

        private const val SPRITE_WIDTH = 8f
        private const val SPRITE_HEIGHT = 9f
        private const val SPRITE_BOTTOM_BELOW_CENTER = 5f

        private const val BODY_FIXTURE_SCALE = 0.9f

        private val baseWingUpFrames = objectMapOf(
            "init" pairTo gdxArrayOf(0),
            "fly" pairTo gdxArrayOf(0, 3),
            "pant" pairTo gdxArrayOf(0, 3),
            "fire1" pairTo gdxArrayOf(2, 5, 8),
            "fire2" pairTo gdxArrayOf(0, 3),
            "charging" pairTo gdxArrayOf(0, 3),
            "charge_fire" pairTo gdxArrayOf(0, 3),
            "charge_roar" pairTo gdxArrayOf(0, 3),
            "frozen" pairTo gdxArrayOf(0)
        )
        private val wingUpFrames = ObjectMap<String, Array<Int>>().also { map ->
            baseWingUpFrames.forEach { entry ->
                MechaDragonDamageStage.entries.forEach { stage -> map.put(entry.key + stage.keySuffix, entry.value) }
            }
        }

        private val animDefs = orderedMapOf(
            "init" pairTo AnimationDef(),
            "fly" pairTo AnimationDef(3, 2, 0.1f, true),
            "pant" pairTo AnimationDef(3, 2, 0.1f, true),
            "fire1" pairTo AnimationDef(2, 5, 0.1f, false),
            "fire2" pairTo AnimationDef(3, 2, 0.1f, true),
            "turning" pairTo AnimationDef(5, 1, 0.1f, false),
            "charging" pairTo AnimationDef(3, 2, CHARGE_FRAME_DUR, true),
            "charge_fire" pairTo AnimationDef(3, 2, CHARGE_FRAME_DUR, true),
            "charge_roar" pairTo AnimationDef(3, 2, 0.05f, true),
            "defeated" pairTo AnimationDef(2, 2, 0.1f, true),
            "frozen" pairTo AnimationDef(),
        )
        private val untintedKeys = objectSetOf("frozen")
        private val stagedKeys = ObjectMap<String, Array<String>>().also { map ->
            animDefs.keys().forEach { baseKey ->
                val keys = Array<String>()
                MechaDragonDamageStage.entries.forEach { stage ->
                    keys.add(if (untintedKeys.contains(baseKey)) baseKey else baseKey + stage.keySuffix)
                }
                map.put(baseKey, keys)
            }
        }
        private val regions = ObjectMap<String, TextureRegion>()

        private fun extractVector2(value: Any?) = (value as RectangleMapObject).rectangle.getCenter(Vector2())

        private inline fun forEachAnimationKey(
            action: (baseKey: String, key: String, stage: MechaDragonDamageStage) -> Unit
        ) {
            animDefs.keys().forEach { baseKey ->
                MechaDragonDamageStage.entries.forEach { stage ->
                    if (stage == MechaDragonDamageStage.NONE || !untintedKeys.contains(baseKey))
                        action(baseKey, baseKey + stage.keySuffix, stage)
                }
            }
        }
    }

    private enum class MechaDragonState { INIT, HOVER_IN_PLACE, FLY_TO_TARGET, CHARGE_TO_OTHER_SIDE, TURNING_AROUND }

    private enum class RoomSide { LEFT, RIGHT }

    private enum class HitPartActivity { ALWAYS, NOT_TURNING, TURNING, WING_UP }

    private class HitPart(val offsetX: Float, val activity: HitPartActivity) {
        val fixtures = Array<Fixture>()
        val shieldFixtures = Array<Fixture>()
    }

    override lateinit var facing: Facing
    override var frozen: Boolean
        get() = !frozenTimer.isFinished()
        set(value) {
            GameLogger.debug(TAG, "frozen: set=$value")
            if (value) {
                frozenTimer.reset()
                fireDelay.reset()
                fireTimer.setToEnd()
            } else frozenTimer.setToEnd()
        }

    private lateinit var stateMachine: StateMachine<MechaDragonState>
    private val currentState: MechaDragonState
        get() = stateMachine.getCurrentElement()
    private val stateTimers = OrderedMap<MechaDragonState, Timer>()

    private val frozenTimer = Timer(1f)

    private val hoverScalar = SmoothOscillationTimer(duration = HOVER_SWAY_DUR, start = -1f, end = 1f)

    private val leftSideHoverTargets = Array<Vector2>()
    private val rightSideHoverTargets = Array<Vector2>()
    private val reusableHoverTargetsSet = OrderedSet<Vector2>()

    private val leftSideChargeTargets = Array<Vector2>()
    private val rightSideChargeTargets = Array<Vector2>()

    private val min = Vector2()
    private val max = Vector2()
    private val arena = GameRectangle()
    private val volleyAngles = FloatArray(3)
    private val randomRange: (Float, Float) -> Float = { from, to -> services.random.nextFloat(from, to) }

    private val roomCenter = Vector2()

    private val currentTarget = Vector2()

    private lateinit var chargeState: ProcessState
    private var chargeChance = 0
    private val beginChargeDelay = Timer()
    private val endChargeDelay = Timer(CHARGE_END_DELAY)

    private var panic = false
    private val chargeFireDelay = Timer()

    private val fireDelay = Timer()
    private lateinit var fireTimer: Timer
    private val firing: Boolean
        get() = !fireTimer.isFinished()

    private val damageStage: MechaDragonDamageStage
        get() = MechaDragonDamageStage.of(getHealthRatio())

    private var snortDelay = 0f
    private var snorting = false
    private var snortElapsed = 0f
    private var snortReleased = false
    private var snortHeadOffsetY = 0f
    private var panicDipTime = 0f

    private var blastDone = false
    private val fireBurstDelay = Timer(FIRE_BURST_INTERVAL)
    private var fireBurstIndex = 0

    private val blockIds = OrderedSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON.source)
            val panicAtlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON_2.source)
            forEachAnimationKey { _, key, stage ->
                val stageAtlas = if (stage == MechaDragonDamageStage.PANIC) panicAtlas else atlas
                regions.put(key, stageAtlas.findRegion("$TAG/$key"))
            }
            val snortRegion = atlas.findRegion("$TAG/$SNORT_SPRITE")
                ?: throw IllegalStateException("$TAG: missing region $TAG/$SNORT_SPRITE")
            for (i in 0 until SNORT_CELLS) snortCells.add(
                TextureRegion(snortRegion, i * SNORT_CELL_SIZE, 0, SNORT_CELL_SIZE, SNORT_CELL_SIZE)
            )
        }
        if (stateTimers.isEmpty) stateTimers.putAll(
            MechaDragonState.INIT pairTo Timer(INIT_DUR),
            MechaDragonState.HOVER_IN_PLACE pairTo Timer(HOVER_IN_PLACE_DUR),
            MechaDragonState.TURNING_AROUND pairTo Timer(TURNING_AROUND_DUR)
        )
        super.init()
        addComponent(defineAnimationsComponent())
        stateMachine = buildStateMachine()
        damageOverrides.put(ChargedShotExplosion::class, dmgNeg(1))
        damageOverrides.put(SmallIceCube::class, dmgNeg(4))
        damageOverrides.put(SlashWave::class, dmgNeg(3))
        damageOverrides.put(Axe::class, dmgNeg(3))
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.ORB, false)
        super.onSpawn(spawnProps)

        putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setBottomCenterToPoint(spawn)

        val firstTarget = extractVector2(spawnProps.get("${ConstKeys.FIRST}_${ConstKeys.TARGET}"))
        currentTarget.set(firstTarget)

        facing = if (firstTarget.x < spawn.x) Facing.LEFT else Facing.RIGHT

        val roomCenter = extractVector2(spawnProps.get("${ConstKeys.ROOM}_${ConstKeys.CENTER}"))
        this.roomCenter.set(roomCenter)

        val min = extractVector2(spawnProps.get(ConstKeys.MIN))
        this.min.set(min)

        val max = extractVector2(spawnProps.get(ConstKeys.MAX))
        this.max.set(max)

        arena.set(this.min.x, this.min.y, this.max.x - this.min.x, this.max.y - this.min.y)

        spawnProps.forEach { key, value ->
            key.toString().let {
                when {
                    it.contains(LEFT_HOVER_TARGET) -> leftSideHoverTargets.add(extractVector2(value))
                    it.contains(RIGHT_HOVER_TARGET) -> rightSideHoverTargets.add(extractVector2(value))
                    it.contains(LEFT_CHARGE_TARGET) -> leftSideChargeTargets.add(extractVector2(value))
                    it.contains(RIGHT_CHARGE_TARGET) -> rightSideChargeTargets.add(extractVector2((value)))
                    it.contains(ConstKeys.BLOCK) -> {
                        val id = (value as RectangleMapObject).properties.get(ConstKeys.ID, Int::class.java)
                        blockIds.add(id)
                    }
                }
            }
        }

        stateMachine.reset()
        stateTimers.values().forEach { it.reset() }

        chargeState = ProcessState.BEGIN
        chargeChance = 0
        endChargeDelay.reset()
        panic = false
        snortDelay = 0f
        snorting = false
        snortElapsed = 0f
        snortReleased = false
        snortHeadOffsetY = 0f
        panicDipTime = 0f
        blastDone = false
        fireBurstDelay.reset()
        fireBurstIndex = 0

        val fireDur: Float
        val fireTime: Float
        val fireDelayDur: Float

        if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) {
            fireDur = FIRE_DUR_HARD
            fireTime = FIRE_TIME_HARD
            fireDelayDur = FIRE_MAX_DELAY_HARD
        } else {
            fireDur = FIRE_DUR
            fireTime = FIRE_TIME
            fireDelayDur = FIRE_MAX_DELAY
        }

        fireDelay.resetDuration(fireDelayDur)

        fireTimer = Timer(fireDur)
            .addRunnable(TimeMarkedRunnable(fireTime) { spitFireballs() }.setToRunOnlyWhenJustPassedTime(true))
        fireTimer.setToEnd()

        hoverScalar.reset()

        val blockOnSpawn = spawnProps.get(BLOCK_ON_SPAWN, RectangleMapObject::class)!!.rectangle.toGameRectangle()
        val block = MegaEntityFactory.fetch(Block::class)!!
        block.spawn(props(ConstKeys.BOUNDS pairTo blockOnSpawn))

        frozen = false

        GameLogger.debug(
            TAG, "onSpawn():\n" +
                "spawnProps=$spawnProps,\n" +
                "leftSideHoverTargets=$leftSideHoverTargets,\n" +
                "rightSideHoverTargets=$rightSideHoverTargets,\n" +
                "leftSideChargeSpots=$leftSideChargeTargets,\n" +
                "rightSideChargeSpots=$rightSideChargeTargets,\n" +
                "blockIds=$blockIds"
        )
    }

    override fun isReady(delta: Float) = stateTimers[MechaDragonState.INIT].isFinished()

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val oldHealth = getCurrentHealth()
        val damageTaken = super.takeDamageFrom(damager)

        GameLogger.debug(TAG, "takeDamageFrom(): health=${getCurrentHealth()}, oldHealth=$oldHealth, damager=$damager")

        if (damageTaken && damager is IFreezerEntity && !frozen) {
            GameLogger.debug(TAG, "takeDamageFrom(): hit by freezer entity")
            frozen = true
        }

        return damageTaken
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        leftSideHoverTargets.clear()
        rightSideHoverTargets.clear()

        leftSideChargeTargets.clear()
        rightSideChargeTargets.clear()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (defeated) {
                body.physics.velocity.setZero()
                snorting = false
                updateDefeat(delta)
                return@add
            }

            if (frozen) {
                body.physics.velocity.setZero()
                snorting = false

                frozenTimer.update(delta)
                if (frozenTimer.isJustFinished()) {
                    damageTimer.reset()

                    IceShard.spawn5(body.getCenter())
                    IceShard.spawn5(body.getPositionPoint(Position.TOP_CENTER))
                }

                return@add
            }

            if (!panic && currentState != MechaDragonState.INIT && damageStage == MechaDragonDamageStage.PANIC) {
                GameLogger.debug(TAG, "update(): panic")
                panic = true
                requestToPlaySound(SoundAsset.MM2_MECHA_DRAGON_SOUND, false)
            }

            updateSnort(delta)

            when (currentState) {
                MechaDragonState.INIT -> {
                    if (!isTargetReached(currentTarget)) {
                        flyToTarget(currentTarget, FLY_TO_TARGET_SPEED * ConstVals.PPM)
                        return@add
                    }

                    body.physics.velocity.setZero()

                    val stateTimer = stateTimers[MechaDragonState.INIT]
                    if (stateTimer.isAtBeginning()) requestToPlaySound(SoundAsset.MM2_MECHA_DRAGON_SOUND, false)
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) stateMachine.next()
                }

                MechaDragonState.HOVER_IN_PLACE -> {
                    hoverScalar.update(delta)

                    val velX = HOVER_SWAY_X * ConstVals.PPM * hoverScalar.getValue()
                    body.physics.velocity.set(velX, panicDipVelocityY(delta))

                    val stateTimer = stateTimers[MechaDragonState.HOVER_IN_PLACE]
                    stateTimer.update(delta)

                    fireTimer.update(delta)
                    if (fireTimer.isFinished()) fireDelay.update(delta)
                    if (!stateTimer.isFinished() && fireDelay.isFinished()) {
                        fireTimer.reset()

                        val fireMinDelay: Float
                        val fireMaxDelay: Float
                        if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) {
                            fireMinDelay = FIRE_MIN_DELAY_HARD
                            fireMaxDelay = FIRE_MAX_DELAY_HARD
                        } else {
                            fireMinDelay = FIRE_MIN_DELAY
                            fireMaxDelay = FIRE_MAX_DELAY
                        }

                        val fireDelayDur = UtilMethods.interpolate(
                            fireMinDelay, fireMaxDelay, getHealthRatio()
                        )
                        fireDelay.resetDuration(fireDelayDur)
                    }

                    if (stateTimer.isFinished() && fireTimer.isFinished()) {
                        stateMachine.next()
                        stateTimer.reset()
                    }
                }

                MechaDragonState.FLY_TO_TARGET -> {
                    val roomSide = getRoomSideOf(body.getCenter())
                    updateFacingByRoomSide(roomSide)

                    if (!isTargetReached(currentTarget)) {
                        flyToTarget(currentTarget, FLY_TO_TARGET_SPEED * ConstVals.PPM)
                        return@add
                    }

                    stateMachine.next()
                }

                MechaDragonState.CHARGE_TO_OTHER_SIDE -> when (chargeState) {
                    ProcessState.BEGIN -> {
                        val target = body.getCenter().setY(currentTarget.y)
                        flyToTarget(target, FLY_TO_TARGET_SPEED * ConstVals.PPM)

                        if (isTargetReached(target)) {
                            chargeState = ProcessState.CONTINUE

                            body.physics.velocity.setZero()

                            val delay = UtilMethods.interpolate(
                                CHARGE_BEGIN_MIN_DELAY,
                                CHARGE_BEGIN_MAX_DELAY,
                                1f - getHealthRatio()
                            )
                            beginChargeDelay.resetDuration(if (panic) delay * PANIC_TELL_SCALE else delay)
                            chargeFireDelay.resetDuration(
                                if (services.gameState.hardMode) CHARGE_FIRE_GAP_HARD else CHARGE_FIRE_GAP
                            )
                            requestToPlaySound(SoundAsset.MM2_MECHA_DRAGON_SOUND, false)
                        }
                    }

                    ProcessState.CONTINUE -> {
                        beginChargeDelay.update(delta)
                        if (!beginChargeDelay.isFinished()) {
                            body.physics.velocity.set(-CHARGE_TELL_DRIFT_SPEED * ConstVals.PPM * facing.value, 0f)
                            return@add
                        }

                        flyToTarget(currentTarget, CHARGE_SPEED * ConstVals.PPM)

                        if (panic) {
                            chargeFireDelay.update(delta)
                            if (chargeFireDelay.isFinished()) {
                                if (!isInLastChargeFireGap()) spitChargeFireball()
                                chargeFireDelay.reset()
                            }
                        }

                        if (isTargetReached(currentTarget)) {
                            chargeState = ProcessState.END
                            body.physics.velocity.setZero()
                        }
                    }

                    ProcessState.END -> {
                        endChargeDelay.update(delta)
                        if (endChargeDelay.isFinished()) {
                            stateMachine.next()
                            endChargeDelay.reset()
                        }
                    }
                }

                MechaDragonState.TURNING_AROUND -> {
                    body.physics.velocity.setZero()

                    val stateTimer = stateTimers[MechaDragonState.TURNING_AROUND]
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) {
                        stateMachine.next()
                        stateTimer.reset()
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * ConstVals.PPM, 5f * ConstVals.PPM)
        body.drawingColor = Color.DARK_GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val hitParts = Array<HitPart>()

        fun addHitPart(
            offsetX: Float,
            offsetY: Float,
            activity: HitPartActivity,
            damagerShape: IGameShape2D,
            damageableShape: GameRectangle?
        ) {
            val part = HitPart(offsetX * ConstVals.PPM, activity)

            val damagerFixture = Fixture(body, FixtureType.DAMAGER, damagerShape)
            damagerFixture.offsetFromBodyAttachment.y = offsetY * ConstVals.PPM
            body.addFixture(damagerFixture)
            part.fixtures.add(damagerFixture)
            debugShapes.add { damagerFixture }

            if (damageableShape != null) {
                val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, damageableShape)
                damageableFixture.offsetFromBodyAttachment.y = offsetY * ConstVals.PPM
                body.addFixture(damageableFixture)
                part.fixtures.add(damageableFixture)

                val bodyShape = GameRectangle().setSize(
                    damageableShape.getWidth() * BODY_FIXTURE_SCALE,
                    damageableShape.getHeight() * BODY_FIXTURE_SCALE
                )
                val bodyFixture = Fixture(body, FixtureType.BODY, bodyShape)
                bodyFixture.offsetFromBodyAttachment.y = offsetY * ConstVals.PPM
                body.addFixture(bodyFixture)
                part.fixtures.add(bodyFixture)

                val shieldFixture = Fixture(body, FixtureType.SHIELD, damageableShape.copy())
                shieldFixture.offsetFromBodyAttachment.y = offsetY * ConstVals.PPM
                body.addFixture(shieldFixture)
                part.shieldFixtures.add(shieldFixture)
            }

            hitParts.add(part)
        }

        fun rect(width: Float, height: Float) = GameRectangle().setSize(width * ConstVals.PPM, height * ConstVals.PPM)

        addHitPart(2.625f, 1f, HitPartActivity.NOT_TURNING, rect(1.75f, 3f), rect(1.75f, 3f))
        addHitPart(2f, 2.875f, HitPartActivity.NOT_TURNING, rect(1.5f, 0.75f), rect(1.5f, 0.75f))
        addHitPart(
            1f,
            1.25f,
            HitPartActivity.NOT_TURNING,
            GameCircle().setRadius(ConstVals.PPM.toFloat()),
            rect(1f, 1f)
        )
        addHitPart(0f, 0f, HitPartActivity.ALWAYS, rect(2.5f, 6f), rect(2.5f, 6f))
        addHitPart(0.6875f, -2.125f, HitPartActivity.NOT_TURNING, rect(2.125f, 4.5f), rect(2.125f, 4.5f))
        addHitPart(-1.875f, -1.5f, HitPartActivity.NOT_TURNING, rect(1.25f, 2f), rect(1.25f, 2f))
        addHitPart(-2.875f, -0.4375f, HitPartActivity.NOT_TURNING, rect(1.25f, 0.875f), rect(1.25f, 0.875f))
        addHitPart(-1.1875f, -2.875f, HitPartActivity.NOT_TURNING, rect(1.375f, 0.75f), rect(1.375f, 0.75f))
        addHitPart(-2.375f, 2.25f, HitPartActivity.WING_UP, rect(2.25f, 2.5f), damageableShape = null)
        addHitPart(0f, -0.75f, HitPartActivity.TURNING, rect(3.5f, 7.5f), rect(3.5f, 7.5f))

        body.preProcess.put(ConstKeys.DEFAULT) {
            val turning = currentState == MechaDragonState.TURNING_AROUND
            val wingUp = isWingUp()
            for (i in 0 until hitParts.size) {
                val part = hitParts[i]
                val active = !defeated && when (part.activity) {
                    HitPartActivity.ALWAYS -> true
                    HitPartActivity.NOT_TURNING -> !turning
                    HitPartActivity.TURNING -> turning
                    HitPartActivity.WING_UP -> wingUp && !turning
                }
                val offsetX = part.offsetX * facing.value
                for (j in 0 until part.fixtures.size) {
                    val fixture = part.fixtures[j]
                    fixture.offsetFromBodyAttachment.x = offsetX
                    fixture.setActive(active)
                }
                for (j in 0 until part.shieldFixtures.size) {
                    val fixture = part.shieldFixtures[j]
                    fixture.offsetFromBodyAttachment.x = offsetX
                    fixture.setActive(active && frozen)
                }
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun isWingUp(): Boolean {
        val animator = animators[TAG] as Animator? ?: return false
        val key = animator.currentKey ?: return false
        val animation = animator.currentAnimation ?: return false
        val frames = wingUpFrames[key] ?: return false
        return frames.contains(animation.getIndex(), false)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
                .also { sprite -> sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            val center = body.getCenter()
            sprite.setPosition(
                center.x - SPRITE_WIDTH * ConstVals.PPM / 2f,
                center.y - SPRITE_BOTTOM_BELOW_CENTER * ConstVals.PPM
            )
            if (defeated) sprite.translateX(dyingShakeX())
            sprite.hidden = if (defeated) blastDone || damageBlink else damageBlink && !frozen
            sprite.setFlip(isFacing(Facing.LEFT), false)
        }
        .sprite(
            SNORT_SPRITE, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2))
                .also { sprite -> sprite.setSize(SNORT_SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = !snorting || damageBlink
            if (sprite.hidden) return@preProcess
            sprite.setRegion(snortCells[minOf(snortCell(), SNORT_CELLS - 1)])
            val center = body.getCenter()
            sprite.setCenter(
                center.x + SNORT_SPRITE_CENTER_X * ConstVals.PPM * facing.value,
                center.y + (SNORT_SPRITE_CENTER_Y + snortHeadOffsetY) * ConstVals.PPM
            )
            sprite.setFlip(isFacing(Facing.LEFT), false)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    val baseKey = if (defeated) "defeated" else if (frozen) "frozen" else when (currentState) {
                        MechaDragonState.INIT -> if (isTargetReached(currentTarget)) "init" else "fly"
                        MechaDragonState.CHARGE_TO_OTHER_SIDE -> when {
                            chargeState == ProcessState.BEGIN -> "fly"
                            chargeState == ProcessState.CONTINUE && !beginChargeDelay.isFinished() -> "charge_roar"
                            panic && chargeState == ProcessState.CONTINUE -> "charge_fire"
                            else -> "charging"
                        }
                        MechaDragonState.TURNING_AROUND -> "turning"
                        else -> when {
                            firing -> if (fireTimer.time <= FIRE_TIME) "fire1" else "fire2"
                            currentState == MechaDragonState.HOVER_IN_PLACE &&
                                damageStage != MechaDragonDamageStage.NONE -> "pant"
                            else -> "fly"
                        }
                    }
                    stagedKeys[baseKey][damageStage.ordinal]
                }
                .setOnChangeKeyListener { animator, previous, next ->
                    if (previous != null && next != null && baseKeyOf(previous) == baseKeyOf(next)) {
                        val time = animator.animations[previous].getCurrentTime()
                        animator.animations[next].setCurrentTime(time)
                    }
                }
                .applyToAnimations { animations ->
                    forEachAnimationKey { baseKey, key, _ ->
                        val (rows, cols, durations, loop) = animDefs[baseKey]
                        try {
                            animations.put(key, Animation(regions[key], rows, cols, durations, loop))
                        } catch (e: Exception) {
                            throw IllegalStateException("Failed to create animation for key=$key", e)
                        }
                    }
                }
                .build()
        )
        .build()

    private fun baseKeyOf(key: String): String {
        val stage = MechaDragonDamageStage.entries.firstOrNull { it.keySuffix.isNotEmpty() && key.endsWith(it.keySuffix) }
        return if (stage == null) key else key.removeSuffix(stage.keySuffix)
    }

    private fun buildStateMachine() = EnumStateMachineBuilder
        .create<MechaDragonState>()
        .initialState(MechaDragonState.INIT)
        .onChangeState(this::onChangeState)
        // init
        .transition(MechaDragonState.INIT, MechaDragonState.TURNING_AROUND) { shouldTurnAround() }
        .transition(MechaDragonState.INIT, MechaDragonState.HOVER_IN_PLACE) { true }
        // hover in place
        .transition(MechaDragonState.HOVER_IN_PLACE, MechaDragonState.CHARGE_TO_OTHER_SIDE) {
            shouldChargeToOtherSide()
        }
        .transition(MechaDragonState.HOVER_IN_PLACE, MechaDragonState.FLY_TO_TARGET) { true }
        // charge to other side
        .transition(MechaDragonState.CHARGE_TO_OTHER_SIDE, MechaDragonState.TURNING_AROUND) { true }
        // turning around
        .transition(MechaDragonState.TURNING_AROUND, MechaDragonState.HOVER_IN_PLACE) { true }
        // fly to target
        .transition(MechaDragonState.FLY_TO_TARGET, MechaDragonState.HOVER_IN_PLACE) { true }
        // build
        .build()

    private fun onChangeState(current: MechaDragonState, previous: MechaDragonState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")

        if (previous == MechaDragonState.HOVER_IN_PLACE && current != MechaDragonState.CHARGE_TO_OTHER_SIDE) {
            val oldChance = chargeChance
            chargeChance += CHARGE_CHANCE_DELTA
            if (chargeChance > 100) chargeChance = 100

            GameLogger.debug(TAG, "onChangeState(): chargeChance=$chargeChance, oldChargeChange=$oldChance")
        }

        when (current) {
            MechaDragonState.CHARGE_TO_OTHER_SIDE -> {
                val roomSide = getRoomSideOf(body.getCenter())
                val targets = when (roomSide) {
                    RoomSide.LEFT -> rightSideChargeTargets
                    RoomSide.RIGHT -> leftSideChargeTargets
                }
                var target = targets[0]
                for (i in 1 until targets.size) if (targets[i].y > target.y) target = targets[i]
                currentTarget.set(target)

                chargeState = ProcessState.BEGIN
                chargeChance = 0

                GameLogger.debug(
                    TAG,
                    "onChangeState(): target=$target, roomSide=$roomSide, body.getCenter()=${body.getCenter()}"
                )
            }
            MechaDragonState.FLY_TO_TARGET -> {
                val roomSide = getRoomSideOf(body.getCenter())
                val candidateTargets = when (roomSide) {
                    RoomSide.LEFT -> leftSideHoverTargets
                    RoomSide.RIGHT -> rightSideHoverTargets
                }
                reusableHoverTargetsSet.addAll(candidateTargets)
                reusableHoverTargetsSet.remove(currentTarget)

                val target = services.random.pick(reusableHoverTargetsSet.orderedItems())
                currentTarget.set(target)

                reusableHoverTargetsSet.clear()

                GameLogger.debug(
                    TAG,
                    "onChangeState(): target=$target, roomSide=$roomSide, body.getCenter()=${body.getCenter()}"
                )
            }
            MechaDragonState.HOVER_IN_PLACE -> {
                val roomSide = getRoomSideOf(body.getCenter())
                updateFacingByRoomSide(roomSide)

                fireDelay.reset()
                fireTimer.setToEnd(false)
                panicDipTime = 0f
            }
            else -> {}
        }
    }

    private fun updateSnort(delta: Float) {
        snortDelay += delta
        val snort = currentSnort()
        if (snort == null) {
            snorting = false
            return
        }
        snortHeadOffsetY = snort.headOffsetY
        if (!snorting && snortDelay >= snortPeriods[damageStage]) {
            snorting = true
            snortReleased = false
            snortElapsed = 0f
            snortDelay = 0f
        }
        if (!snorting) return

        snortElapsed += delta
        if (!snortReleased && snortCell() >= SNORT_RELEASE_CELL) {
            snortReleased = true
            val firstStrip = services.random.nextInt(0, MechaDragonFxKind.SMOKE.strips.size - 1)
            spawnSnort(MechaDragonFxKind.SMOKE_BACK, snort.far, snortBackBursts, firstStrip)
            spawnSnort(MechaDragonFxKind.SMOKE, snort.near, snortBursts, firstStrip + snortBackBursts.size)
        }
        if (snortCell() >= SNORT_CELLS) snorting = false
    }

    private fun snortCell() = (snortElapsed / SNORT_CELL_DUR).toInt()

    private fun spawnSnort(kind: MechaDragonFxKind, offset: Vector2, bursts: Array<Vector2>, firstStrip: Int) {
        for (i in 0 until bursts.size) {
            val burst = bursts[i]
            val trajectory = GameObjectPools.fetch(Vector2::class).set(
                burst.x * ConstVals.PPM * facing.value,
                burst.y * ConstVals.PPM
            )
            MechaDragonFx.spawn(
                kind = kind,
                position = fxPoint(offset),
                trajectory = trajectory,
                follow = this,
                strip = (firstStrip + i) % kind.strips.size,
                flipX = isFacing(Facing.LEFT)
            )
        }
    }

    private fun currentSnort(): Snort? {
        val animator = animators[TAG] as Animator? ?: return null
        val key = animator.currentKey ?: return null
        return snorts[baseKeyOf(key)]
    }

    override fun triggerDefeat() {
        super.triggerDefeat()
        blastDone = false
        fireBurstDelay.reset()
        fireBurstIndex = 0
    }

    private fun updateDefeat(delta: Float) {
        if (blastDone) return
        if (defeatTimer.time >= DYING_DUR) {
            startBlast()
            return
        }
        fireBurstDelay.update(delta)
        if (fireBurstDelay.isFinished()) {
            fireBurstDelay.reset()
            val point = defeatedWoundArtPoints[fireBurstIndex % defeatedWoundArtPoints.size]
            fireBurstIndex++
            MechaDragonFx.spawn(
                kind = MechaDragonFxKind.FIRE_BURST,
                position = artPoint(point),
                trajectory = Vector2.Zero,
                follow = this
            )
            requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
        }
    }

    private fun startBlast() {
        blastDone = true
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo BLAST_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo BLAST_SHAKE_INTERVAL,
                    ConstKeys.X pairTo BLAST_SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo BLAST_SHAKE_Y * ConstVals.PPM
                )
            )
        )
        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
        MechaDragonFx.spawn(
            kind = MechaDragonFxKind.CORE_BLAST,
            position = artPoint(defeatedCoreArtPoint),
            trajectory = Vector2.Zero
        )
        for (i in 0 until BLAST_FIRE_BURSTS) {
            val trajectory = GameObjectPools.fetch(Vector2::class)
                .set(BLAST_FIRE_BURST_SPEED * ConstVals.PPM, 0f)
                .rotateDeg((i + 0.5f) * 360f / BLAST_FIRE_BURSTS)
            MechaDragonFx.spawn(
                kind = MechaDragonFxKind.FIRE_BURST,
                position = artPoint(defeatedCoreArtPoint),
                trajectory = trajectory
            )
        }
        val flip = isFacing(Facing.LEFT)
        for (index in 0 until MechaDragonDebrisSpec.ALL.size) {
            val spec = MechaDragonDebrisSpec.ALL[index]
            val position = artPoint(GameObjectPools.fetch(Vector2::class).set(spec.artX, spec.artY))
            val trajectory = GameObjectPools.fetch(Vector2::class)
                .set(spec.velocityX * facing.value * ConstVals.PPM, spec.velocityY * ConstVals.PPM)
            MegaEntityFactory.fetch(MechaDragonDebris::class)!!.spawn(
                props(
                    ConstKeys.INDEX pairTo index,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.FLIP pairTo flip
                )
            )
        }
    }

    private fun artPoint(artPoint: Vector2) = body.getCenter().add(
        (artPoint.x - ART_FRAME_WIDTH / 2f) * GAME_PX_PER_ART_PX * facing.value,
        (ART_FRAME_HEIGHT - artPoint.y) * GAME_PX_PER_ART_PX - SPRITE_BOTTOM_BELOW_CENTER * ConstVals.PPM
    )

    private fun dyingShakeX(): Float {
        val step = (defeatTimer.time / DYING_SHAKE_INTERVAL).toInt()
        return (if (step % 2 == 0) DYING_SHAKE_X else -DYING_SHAKE_X) * ConstVals.PPM
    }

    private fun fxPoint(offset: Vector2) = body.getCenter().add(
        offset.x * ConstVals.PPM * facing.value,
        offset.y * ConstVals.PPM
    )

    private fun panicDipVelocityY(delta: Float): Float {
        if (damageStage != MechaDragonDamageStage.PANIC) return 0f
        panicDipTime += delta
        val angle = MathUtils.PI2 * panicDipTime / PANIC_DIP_PERIOD
        return -PANIC_DIP_DEPTH * ConstVals.PPM * MathUtils.PI / PANIC_DIP_PERIOD * MathUtils.sin(angle)
    }

    private fun shouldChargeToOtherSide() = services.random.nextInt(0, 100) <= chargeChance

    private fun shouldTurnAround() = getRoomSideOf(body.getCenter()).name == facing.name

    private fun flyToTarget(target: Vector2, speed: Float) {
        val velocity = target.cpy().sub(body.getCenter()).nor().scl(speed)
        body.physics.velocity.set(velocity)
    }

    private fun isTargetReached(target: Vector2) = body.getCenter().epsilonEquals(target, 0.1f * ConstVals.PPM)

    private fun getRoomSideOf(target: Vector2) = if (target.x < roomCenter.x) RoomSide.LEFT else RoomSide.RIGHT

    private fun spitFireballs() {
        val fireballsToLaunch = when (damageStage) {
            MechaDragonDamageStage.NONE -> 1
            MechaDragonDamageStage.HURT -> 2
            MechaDragonDamageStage.PANIC -> 3
        }

        val spawn = body.getCenter().add(3f * ConstVals.PPM * facing.value, 0f)
        for (i in 0 until fireballsToLaunch) {
            val aim = volleyAims[i]
            val target = OrbAim.point(
                aim,
                targetPlayer.body.getCenter(),
                targetPlayer.body.physics.velocity,
                AIM_LEAD_TIME,
                arena,
                randomRange,
                GameObjectPools.fetch(Vector2::class)
            )
            GameLogger.debug(TAG, "spitFireballs(): aim=$aim, target=$target")
            volleyAngles[i] = aimAngle(spawn, target)
        }
        spreadVolleyAngles(fireballsToLaunch)
        for (i in 0 until fireballsToLaunch) spitFireballAtAngle(spawn, volleyAngles[i])
    }

    private fun spreadVolleyAngles(count: Int) {
        if (count < 2) return
        for (i in 0 until count) volleyAngles[i] = volleyAngles[i].roundAngleToStep(SpitFireball.ANGLE_STEP)
        volleyAngles.sort(0, count)
        val mean = volleyMeanAngle(count)
        for (i in 1 until count) {
            val min = volleyAngles[i - 1] + VOLLEY_MIN_ANGLE_GAP
            if (volleyAngles[i] < min) volleyAngles[i] = min
        }
        val sideAngle = sideAngle()
        val shift = MathUtils.clamp(
            (mean - volleyMeanAngle(count)).roundAngleToStepSigned(),
            sideAngle - FIRE_ANGLE_DELTA - volleyAngles[0],
            sideAngle + FIRE_ANGLE_DELTA - volleyAngles[count - 1]
        )
        for (i in 0 until count) volleyAngles[i] += shift
    }

    private fun Float.roundAngleToStepSigned() =
        (this / SpitFireball.ANGLE_STEP).roundToInt() * SpitFireball.ANGLE_STEP

    private fun volleyMeanAngle(count: Int): Float {
        var sum = 0f
        for (i in 0 until count) sum += volleyAngles[i]
        return sum / count
    }

    private fun isInLastChargeFireGap(): Boolean {
        val remaining = abs(currentTarget.x - body.getCenter().x)
        return remaining < CHARGE_SPEED * ConstVals.PPM * chargeFireDelay.duration
    }

    private fun spitChargeFireball() {
        val spawn = body.getCenter().add(
            CHARGE_FIRE_MOUTH_X * ConstVals.PPM * facing.value,
            CHARGE_FIRE_MOUTH_Y * ConstVals.PPM
        )
        spitFireballAt(spawn, targetPlayer.body.getCenter())
    }

    private fun sideAngle() = if (facing == Facing.LEFT) 90f else 270f

    private fun aimAngle(spawn: Vector2, target: Vector2): Float {
        val sideAngle = sideAngle()
        var targetAngle = GameObjectPools.fetch(Vector2::class).set(target).sub(spawn).nor().angleDeg() - 90f
        if (targetAngle < 0f) targetAngle += 360f
        return MathUtils.clamp(targetAngle, sideAngle - FIRE_ANGLE_DELTA, sideAngle + FIRE_ANGLE_DELTA)
    }

    private fun spitFireballAt(spawn: Vector2, target: Vector2) = spitFireballAtAngle(spawn, aimAngle(spawn, target))

    private fun spitFireballAtAngle(spawn: Vector2, angle: Float) {
        val trajectory = GameObjectPools.fetch(Vector2::class)
            .set(0f, FIRE_SPEED * ConstVals.PPM)
            .rotateDeg(angle)

        GameLogger.debug(
            TAG,
            "spitFireballAtAngle(): spawn=$spawn, angle=$angle, trajectory=$trajectory"
        )

        val fireball = MegaEntityFactory.fetch(SpitFireball::class)!!
        fireball.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.BLOCKS pairTo blockIds,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )

        requestToPlaySound(SoundAsset.MM2_MECHA_DRAGON_SOUND, false)
    }

    private fun updateFacingByRoomSide(roomSide: RoomSide) {
        val oldFacing = facing
        facing = if (roomSide == RoomSide.LEFT) Facing.RIGHT else Facing.LEFT

        if (oldFacing != facing) GameLogger.debug(
            TAG,
            "updateFacingByRoomSide(): roomSide=$roomSide, facing=$facing, oldFacing=$oldFacing"
        )
    }
}
