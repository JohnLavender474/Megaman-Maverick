package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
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
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.SteamRoller
import com.megaman.maverick.game.entities.blocks.SteamRoller.SteamRollerState
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFlattenable
import com.megaman.maverick.game.entities.explosions.AsteroidExplosion
import com.megaman.maverick.game.entities.projectiles.Rock
import com.megaman.maverick.game.entities.projectiles.Rock.RockSize
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.TickFrames
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class SteamRollerMan(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IDrawableShapesEntity,
    IFaceable {

    companion object {
        const val TAG = "SteamRollerMan"

        private const val IDLE_DUR = 0.5f
        private const val SMASH_DUR = 0.4f

        private const val MAX_ROLL_SPEED = 3f
        private const val ROLL_IMPULSE = 5f

        private const val REVERSE_SPEED = 2f

        private const val SMASH_AREA_WIDTH = 2.25f
        private const val SMASH_AREA_HEIGHT = 1f
        private const val SMASH_AREA_OFFSET_X = 1f
        private const val SMASH_AREA_OFFSET_Y = 0.25f
        private const val SMASH_ROCKS = 5
        private const val SMASH_ROCKS_MIN_OFFSET_X = -0.35f
        private const val SMASH_ROCKS_MAX_OFFSET_X = 0.5f
        private const val SMASH_ROCKS_MIN_OFFSET_Y = -0.25f
        private const val SMASH_ROCKS_MAX_OFFSET_Y = -0.1f
        private const val SMASH_ROCKS_MIN_X_IMPULSE = -6f
        private const val SMASH_ROCKS_MAX_X_IMPULSE = 6f
        private const val SMASH_ROCKS_MIN_Y_IMPULSE = 2f
        private const val SMASH_ROCKS_MAX_Y_IMPULSE = 6f

        private const val DRUM_WIDTH = 2.625f
        private const val DRUM_HEIGHT = 1.3125f
        private const val DRUM_OFFSET_X = 0.9375f

        private const val MAX_LIFT_ART_PIXELS = 8
        private const val ROLL_KEY = "roll"
        private const val ROLL_BODY_KEY = "roll_body"
        private const val DRUM_ARM_KEY = "drum_arm"
        private const val DRUM_ARM_SPRITE_PRIORITY_VALUE = 1

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAV = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAV,
            air = GRAVITY
        )

        private val animDefs = orderedMapOf(
            "idle" pairTo AnimationDef(2, 1, gdxArrayOf(0.4f, 0.1f), true),
            "reverse" pairTo AnimationDef(2, 1, 0.1f, true),
            "roll" pairTo AnimationDef(2, 1, 0.1f, true),
            "smash" pairTo AnimationDef(
                rows = 2,
                cols = 2,
                duration = 0.1f,
                loop = false
            ),
            ROLL_BODY_KEY pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            )
        )
        private val DRUM_ARM_BENDS = gdxArrayOf(0, 2, 5, 8)
        private val DRUM_ARM_KEYS = DRUM_ARM_BENDS.map { bend -> "${DRUM_ARM_KEY}_$bend" }.toGdxArray()
        private val drumArmAnimDef = AnimationDef(
            rows = 2,
            cols = 1,
            duration = 0.1f,
            loop = true
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = SteamRollerManState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class SteamRollerManState { IDLE, ROLL, SMASH, REVERSE }

    override lateinit var facing: Facing

    private lateinit var stateMachine: StateMachine<SteamRollerManState>
    private val currentState: SteamRollerManState
        get() = stateMachine.getCurrentElement()
    private val stateTimers = orderedMapOf(
        SteamRollerManState.IDLE pairTo Timer(IDLE_DUR),
        SteamRollerManState.SMASH pairTo Timer(SMASH_DUR).setRunOnJustFinished { smash() }
    )
    private val currentStateTimer: Timer?
        get() = stateTimers[currentState]

    private val smashArea = GameRectangle().setSize(
        SMASH_AREA_WIDTH * ConstVals.PPM,
        SMASH_AREA_HEIGHT * ConstVals.PPM
    ).also { it.drawingColor = Color.GREEN }

    private val drumArea = GameRectangle().setSize(
        width = DRUM_WIDTH * ConstVals.PPM,
        height = DRUM_HEIGHT * ConstVals.PPM
    ).also { it.drawingColor = Color.ORANGE }
    private var drumLift = 0f

    private lateinit var shieldFixture1: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
            for (index in 0 until DRUM_ARM_BENDS.size) {
                val bend = DRUM_ARM_BENDS[index]
                val region = atlas.findRegion("$TAG/$DRUM_ARM_KEY", bend)
                    ?: throw IllegalStateException("Region is null: $DRUM_ARM_KEY index $bend")
                regions.put(DRUM_ARM_KEYS[index], region)
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        stateMachine = buildStateMachine()
        addDebugShapeSupplier { smashArea }
        addDebugShapeSupplier { drumArea }
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!
        return MegaGameEntities.getOfTag(SteamRoller.TAG).none { it.mapObjectId == id }
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        facing = Facing.valueOf(spawnProps.get(ConstKeys.FACING, String::class)!!.uppercase())

        val position = if (isFacing(Facing.LEFT)) Position.BOTTOM_RIGHT else Position.BOTTOM_LEFT
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
        body.positionOnPoint(spawn, position)

        stateMachine.reset()
        stateTimers.values().forEach { it.reset() }
        drumLift = 0f
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")
        super.onHealthDepleted()

        explode()

        smashArea.setBottomCenterToPoint(
            body.getPositionPoint(Position.BOTTOM_CENTER).add(
                SMASH_AREA_OFFSET_X * ConstVals.PPM * facing.value,
                SMASH_AREA_OFFSET_Y * ConstVals.PPM
            )
        )
        val smashAreaBlockBound = GameObjectPools.fetch(GameRectangle::class)
            .setSize(SMASH_AREA_WIDTH * ConstVals.PPM, 0.1f * ConstVals.PPM)
            .setTopCenterToPoint(smashArea.getPositionPoint(Position.TOP_CENTER))

        val shieldShape = shieldFixture1.getShape().getBoundingRectangle()
        val shieldAreaBlockBound = GameObjectPools.fetch(GameRectangle::class)
            .setSize(shieldShape.getWidth(), 0.1f * ConstVals.PPM)
            .setTopCenterToPoint(shieldShape.getPositionPoint(Position.TOP_CENTER))

        val steamRollerState = when (currentState) {
            SteamRollerManState.IDLE,
            SteamRollerManState.ROLL,
            SteamRollerManState.SMASH -> SteamRollerState.SMASH
            SteamRollerManState.REVERSE -> SteamRollerState.REVERSE
        }

        val steamRoller = MegaEntityFactory.fetch(SteamRoller::class)!!
        steamRoller.spawn(
            props(
                ConstKeys.FACING pairTo facing,
                ConstKeys.ID pairTo mapObjectId!!,
                ConstKeys.STATE pairTo steamRollerState,
                ConstKeys.POSITION pairTo body.getPositionPoint(Position.BOTTOM_CENTER),
                ConstKeys.BLOCKS pairTo gdxArrayOf(smashAreaBlockBound, shieldAreaBlockBound)
            )
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            currentStateTimer?.let {
                it.update(delta)
                if (it.isFinished()) {
                    stateMachine.next()
                    it.reset()
                }
            }

            setSmashAreaPosition()
            setDrumAreaPosition()
            // TODO: the SMASH slam does not flatten a SuctionRoller; this may need tuning (ticket #118)
            drumLift = if (currentState == SteamRollerManState.SMASH) 0f else flattenUnderDrum()

            when (currentState) {
                SteamRollerManState.IDLE, SteamRollerManState.SMASH -> body.physics.velocity.setZero()
                SteamRollerManState.ROLL -> {
                    if ((isFacing(Facing.LEFT) && body.physics.velocity.x > -MAX_ROLL_SPEED * ConstVals.PPM) ||
                        (isFacing(Facing.RIGHT) && body.physics.velocity.x < MAX_ROLL_SPEED * ConstVals.PPM)
                    ) body.physics.velocity.x += ROLL_IMPULSE * ConstVals.PPM * facing.value * delta

                    if (shouldStopRolling()) stateMachine.next()
                }
                SteamRollerManState.REVERSE -> {
                    body.physics.velocity.x = -REVERSE_SPEED * ConstVals.PPM * facing.value

                    if (shouldStopReversing()) stateMachine.next()
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(4.75f * ConstVals.PPM, 4f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(4.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.25f * ConstVals.PPM, 1.5f * ConstVals.PPM))
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftFixture.offsetFromBodyAttachment.set(-body.getWidth() / 2f, -0.5f * ConstVals.PPM)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.YELLOW
        debugShapes.add { leftFixture }

        val rightFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.25f * ConstVals.PPM, 1.5f * ConstVals.PPM))
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        rightFixture.offsetFromBodyAttachment.set(body.getWidth() / 2f, -0.5f * ConstVals.PPM)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.YELLOW
        debugShapes.add { rightFixture }

        val damagerFixture1 = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(ConstVals.PPM.toFloat(), 1.25f * ConstVals.PPM)
        )
        body.addFixture(damagerFixture1)
        damagerFixture1.drawingColor = Color.RED
        debugShapes.add { damagerFixture1 }

        val damagerFixture2 = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(2f * ConstVals.PPM, 1.75f * ConstVals.PPM)
        )
        body.addFixture(damagerFixture2)
        damagerFixture2.drawingColor = Color.RED
        debugShapes.add { damagerFixture2 }

        val damagerFixture3 = Fixture(body, FixtureType.DAMAGER, smashArea)
        damagerFixture3.attachedToBody = false
        body.addFixture(damagerFixture3)

        shieldFixture1 = Fixture(
            body,
            FixtureType.SHIELD,
            GameRectangle().setSize(2f * ConstVals.PPM, 1.75f * ConstVals.PPM)
        )
        body.addFixture(shieldFixture1)
        shieldFixture1.drawingColor = Color.BLUE
        debugShapes.add { shieldFixture1 }

        val shieldFixture2 = Fixture(body, FixtureType.SHIELD, smashArea)
        shieldFixture2.attachedToBody = false
        body.addFixture(shieldFixture2)

        val damageableFixture = Fixture(
            body,
            FixtureType.DAMAGEABLE,
            GameRectangle().setSize(ConstVals.PPM.toFloat(), 1.25f * ConstVals.PPM)
        )
        body.addFixture(damageableFixture)
        damageableFixture.drawingColor = Color.PURPLE
        debugShapes.add { damageableFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            damageableFixture.offsetFromBodyAttachment.set(
                1f * ConstVals.PPM * -facing.value,
                0.35f * ConstVals.PPM
            )

            damagerFixture1.offsetFromBodyAttachment.set(
                1f * ConstVals.PPM * -facing.value,
                0.35f * ConstVals.PPM
            )

            damagerFixture2.offsetFromBodyAttachment.set(
                1.25f * ConstVals.PPM * -facing.value,
                -1.25f * ConstVals.PPM
            )

            shieldFixture1.offsetFromBodyAttachment.set(
                1.25f * ConstVals.PPM * -facing.value,
                -1.25f * ConstVals.PPM
            )
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(7f * ConstVals.PPM, 6f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            placeOnBody(sprite)
        }
        .sprite(
            key = DRUM_ARM_KEY,
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = DRUM_ARM_SPRITE_PRIORITY_VALUE
                )
            ).also { sprite -> sprite.setSize(7f * ConstVals.PPM, 6f * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink || !drawsSplitDrum()
            placeOnBody(sprite)
            sprite.translateY(liftArtPixels() * TickFrames.SCALE)
        }
        .build()

    private fun placeOnBody(sprite: GameSprite) {
        sprite.setFlip(isFacing(Facing.LEFT), false)
        val position = Position.BOTTOM_CENTER
        sprite.setPosition(
            p = body.getPositionPoint(position),
            pos = position
        )
        sprite.translateX(0.75f * ConstVals.PPM * -facing.value)
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val bodyAnimator = AnimatorBuilder()
            .setKeySupplier { if (drawsSplitDrum()) ROLL_BODY_KEY else STATE_KEYS[currentState.ordinal] }
            .setOnChangeKeyListener { animator, oldKey, newKey ->
                if (isRollKey(oldKey) && isRollKey(newKey))
                    animator.animations[newKey]!!.setCurrentTime(animator.animations[oldKey]!!.getCurrentTime())
            }
            .applyToAnimations { animations ->
                AnimationUtils.loadAnimationDefs(
                    animDefs = animDefs,
                    animations = animations,
                    regions = regions
                )
            }
            .build()

        val drumArmAnimator = AnimatorBuilder()
            .setKeySupplier { if (drawsSplitDrum()) drumArmKeyFor(liftArtPixels()) else null }
            .setOnChangeKeyListener { animator, _, newKey ->
                if (newKey == null) return@setOnChangeKeyListener
                val bodyAnimation = bodyAnimator.currentAnimation
                val rollTime = if (isRollKey(bodyAnimator.currentKey)) bodyAnimation!!.getCurrentTime() else 0f
                animator.animations[newKey]!!.setCurrentTime(rollTime)
            }
            .applyToAnimations { animations ->
                AnimationUtils.loadAnimationDef(
                    animDef = drumArmAnimDef,
                    animations = animations,
                    regions = regions,
                    keys = DRUM_ARM_KEYS
                )
            }
            .build()

        return AnimationsComponentBuilder(this)
            .key(DRUM_ARM_KEY)
            .animator(drumArmAnimator)
            .key(TAG)
            .animator(bodyAnimator)
            .build()
    }

    private fun isRollKey(key: String?) = key == ROLL_KEY || key == ROLL_BODY_KEY

    private fun liftArtPixels() = (drumLift / TickFrames.SCALE).roundToInt().coerceIn(0, MAX_LIFT_ART_PIXELS)

    private fun drawsSplitDrum() = currentState == SteamRollerManState.ROLL && liftArtPixels() > 0

    private fun drumArmKeyFor(liftArtPixels: Int): String {
        var nearest = 0
        for (index in 1 until DRUM_ARM_BENDS.size) {
            val distance = abs(DRUM_ARM_BENDS[index] - liftArtPixels)
            if (distance < abs(DRUM_ARM_BENDS[nearest] - liftArtPixels)) nearest = index
        }
        return DRUM_ARM_KEYS[nearest]
    }

    private fun buildStateMachine() = EnumStateMachineBuilder.create<SteamRollerManState>()
        .initialState(SteamRollerManState.IDLE)
        .onChangeState(this::onChangeState)
        // idle
        .transition(SteamRollerManState.IDLE, SteamRollerManState.REVERSE) { FacingUtils.isFacingBlock(this) }
        .transition(SteamRollerManState.IDLE, SteamRollerManState.ROLL) { true }
        // reverse
        .transition(SteamRollerManState.REVERSE, SteamRollerManState.IDLE) { true }
        // roll
        .transition(SteamRollerManState.ROLL, SteamRollerManState.IDLE) { FacingUtils.isFacingBlock(this) }
        .transition(SteamRollerManState.ROLL, SteamRollerManState.SMASH) { canSmash() }
        .transition(SteamRollerManState.ROLL, SteamRollerManState.REVERSE) { true }
        // smash
        .transition(SteamRollerManState.SMASH, SteamRollerManState.REVERSE) { FacingUtils.isFacingBlock(this) }
        .transition(SteamRollerManState.SMASH, SteamRollerManState.IDLE) { true }
        // build
        .build()

    private fun onChangeState(current: SteamRollerManState, previous: SteamRollerManState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")
        stateTimers[current]?.reset()
    }

    private fun canSmash() = MegaGameEntities.getOfType(EntityType.BLOCK).none {
        (it as IBodyEntity).body.getBounds().overlaps(smashArea)
    }

    private fun shouldStopRolling() = FacingUtils.isFacingBlock(this) ||
        (canSmash() && players.anyLive { player -> player.body.getBounds().overlaps(smashArea) })

    private fun shouldStopReversing(): Boolean {
        val sense = when (facing) {
            Facing.LEFT -> BodySense.SIDE_TOUCHING_BLOCK_RIGHT
            else -> BodySense.SIDE_TOUCHING_BLOCK_LEFT
        }
        return body.isSensing(sense)
    }

    private fun setSmashAreaPosition() = when {
        currentState == SteamRollerManState.SMASH && currentStateTimer!!.time < 0.1f ->
            smashArea.setCenter(body.getCenter().add(2.75f * ConstVals.PPM * facing.value, -0.25f * ConstVals.PPM))
        currentState == SteamRollerManState.SMASH && currentStateTimer!!.time < 0.3f ->
            smashArea.setCenter(body.getCenter().add(1.75f * ConstVals.PPM * facing.value, ConstVals.PPM.toFloat()))
        else -> smashArea.setBottomCenterToPoint(
            body.getPositionPoint(Position.BOTTOM_CENTER).add(
                SMASH_AREA_OFFSET_X * ConstVals.PPM * facing.value,
                SMASH_AREA_OFFSET_Y * ConstVals.PPM
            )
        )
    }

    private fun setDrumAreaPosition() {
        drumArea.setBottomCenterToPoint(
            body.getPositionPoint(Position.BOTTOM_CENTER).add(DRUM_OFFSET_X * ConstVals.PPM * facing.value, 0f)
        )
    }

    private fun flattenUnderDrum(): Float {
        var lift = 0f
        val enemies = MegaGameEntities.getOfType(EntityType.ENEMY).orderedItems()
        for (index in 0 until enemies.size) {
            val enemy = enemies[index]
            if (enemy !is IFlattenable) continue
            val bounds = (enemy as IBodyEntity).body.getBounds()
            if (!bounds.overlaps(drumArea)) continue
            val restHeight = enemy.flattenUnder(drumArea)
            val liftOverEnemy = drumLiftOver(
                left = bounds.getX(),
                right = bounds.getMaxX(),
                restHeight = restHeight
            )
            lift = max(lift, liftOverEnemy)
        }
        return lift
    }

    private fun drumLiftOver(left: Float, right: Float, restHeight: Float): Float {
        val radius = drumArea.getWidth() / 2f
        val axleX = drumArea.getX() + radius
        val gap = max(0f, max(left - axleX, axleX - right))
        if (gap >= radius) return 0f
        val part = gap / radius
        return restHeight * (1f - part * part)
    }

    private fun smash() {
        GameLogger.debug(TAG, "smash()")

        (0 until SMASH_ROCKS).forEach {
            val spawn = smashArea.getCenter().add(
                services.random.nextFloat(
                    SMASH_ROCKS_MIN_OFFSET_X,
                    SMASH_ROCKS_MAX_OFFSET_X
                ) * ConstVals.PPM * facing.value,
                services.random.nextFloat(SMASH_ROCKS_MIN_OFFSET_Y, SMASH_ROCKS_MAX_OFFSET_Y) * ConstVals.PPM
            )

            val size = if (it % 2 == 0) RockSize.BIG else RockSize.SMALL

            val impulse = GameObjectPools.fetch(Vector2::class)
                .setX(services.random.nextFloat(SMASH_ROCKS_MIN_X_IMPULSE, SMASH_ROCKS_MAX_X_IMPULSE) * ConstVals.PPM)
                .setY(services.random.nextFloat(SMASH_ROCKS_MIN_Y_IMPULSE, SMASH_ROCKS_MAX_Y_IMPULSE) * ConstVals.PPM)

            val rock = MegaEntityFactory.fetch(Rock::class)!!
            rock.spawn(
                props(
                    ConstKeys.SIZE pairTo size,
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.POSITION pairTo spawn,
                    ConstKeys.IMPULSE pairTo impulse
                )
            )

            val explosion = MegaEntityFactory.fetch(AsteroidExplosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.SOUND pairTo false,
                    ConstKeys.POSITION pairTo spawn
                )
            )
        }

        requestToPlaySound(SoundAsset.ASTEROID_EXPLODE_SOUND, false)
    }
}
